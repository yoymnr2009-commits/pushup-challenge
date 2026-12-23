package com.yochanan.pushup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * מערכת עדכונים בתוך האפליקציה מול GitHub Releases של הריפו.
 * הריפו פרטי, לכן צריך טוקן קריאה־בלבד שנשמר במכשיר (בעמוד "עוד").
 * אם הריפו יהפוך לציבורי, זה עובד גם בלי טוקן. שום סוד לא מוטמע בקוד.
 */
object Updater {
    private const val REPO = "yoymnr2009-commits/pushup-challenge"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private val main = Handler(Looper.getMainLooper())

    data class ReleaseInfo(
        val tag: String,          // למשל v0.3.7
        val version: String,      // למשל 0.3.7
        val assetApiUrl: String,  // להורדה עם טוקן (ריפו פרטי)
        val browserUrl: String,   // להורדה בלי טוקן (ריפו ציבורי)
        val sizeBytes: Long,
        val notes: String,
        val publishedAt: String
    )

    fun installedVersion(ctx: Context): String =
        try {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"
        } catch (e: Exception) { "0" }

    /** השוואת גרסאות מספרית: 0.3.10 גדול מ־0.3.9. */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split(".")
            .map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(candidate); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun open(url: String, token: String, accept: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 30000
        c.setRequestProperty("Accept", accept)
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        c.setRequestProperty("User-Agent", "PushUpChallenge-Android")
        if (token.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $token")
        return c
    }

    /** בדיקת הגרסה האחרונה. הקריאה חוזרת ב־main thread. */
    fun check(ctx: Context, callback: (ReleaseInfo?, String?) -> Unit) {
        val token = Store.githubToken(ctx)
        Thread {
            var info: ReleaseInfo? = null
            var error: String? = null
            try {
                val c = open(LATEST_URL, token, "application/vnd.github+json")
                when (c.responseCode) {
                    200 -> {
                        val json = JSONObject(c.inputStream.bufferedReader().readText())
                        val tag = json.optString("tag_name")
                        val assets = json.optJSONArray("assets")
                        var chosen: JSONObject? = null
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val a = assets.getJSONObject(i)
                                if (a.optString("name").endsWith(".apk")) {
                                    if (a.optString("name") == "pushup.apk" || chosen == null) chosen = a
                                }
                            }
                        }
                        if (tag.isBlank() || chosen == null) {
                            error = "נמצא Release אבל בלי קובץ APK"
                        } else {
                            info = ReleaseInfo(
                                tag = tag,
                                version = tag.removePrefix("v"),
                                assetApiUrl = chosen.optString("url"),
                                browserUrl = chosen.optString("browser_download_url"),
                                sizeBytes = chosen.optLong("size"),
                                notes = json.optString("body"),
                                publishedAt = json.optString("published_at")
                            )
                        }
                    }
                    404 -> error = if (token.isBlank())
                        "הריפו פרטי ואין טוקן. הדבק טוקן קריאה־בלבד למטה, או הפוך את הריפו לציבורי"
                    else "לא נמצא Release. בדוק שהטוקן תקף ויש לו גישה לריפו הזה"
                    401, 403 -> error = "הטוקן נדחה או שפג תוקפו. צור טוקן חדש והדבק אותו למטה"
                    else -> error = "GitHub החזיר שגיאה ${c.responseCode}"
                }
                c.disconnect()
            } catch (e: Exception) {
                error = "אין חיבור ל־GitHub: ${e.message}"
            }
            Store.setLastUpdateCheck(ctx, System.currentTimeMillis())
            if (info != null) Store.setLatestKnownVersion(ctx, info.version)
            main.post { callback(info, error) }
        }.start()
    }

    /**
     * הורדת ה־APK עם התקדמות (0–100), ואז פתיחת מתקין המערכת.
     * onDone נקרא ב־main thread עם null בהצלחה או הודעת שגיאה.
     */
    fun downloadAndInstall(
        ctx: Context, info: ReleaseInfo,
        onProgress: (Int) -> Unit, onDone: (String?) -> Unit
    ) {
        val token = Store.githubToken(ctx)
        Thread {
            var error: String? = null
            try {
                var url = if (token.isNotBlank()) info.assetApiUrl else info.browserUrl
                var withAuth = token.isNotBlank()
                var conn: HttpURLConnection? = null
                // מעקב ידני אחרי הפניות: ההפניה מ־GitHub הולכת לכתובת חתומה,
                // ואסור לשלוח אליה את הטוקן
                for (hop in 0..5) {
                    val c = open(url, if (withAuth) token else "", "application/octet-stream")
                    c.instanceFollowRedirects = false
                    val code = c.responseCode
                    if (code in intArrayOf(301, 302, 303, 307, 308)) {
                        url = c.getHeaderField("Location") ?: throw Exception("הפניה בלי כתובת")
                        withAuth = url.startsWith("https://api.github.com/")
                        c.disconnect()
                    } else if (code == 200) {
                        conn = c; break
                    } else {
                        c.disconnect()
                        throw Exception("הורדה נכשלה (שגיאה $code)")
                    }
                }
                val c = conn ?: throw Exception("יותר מדי הפניות בהורדה")
                val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val file = File(dir, "pushup-${info.tag}.apk")
                val total = if (c.contentLengthLong > 0) c.contentLengthLong else info.sizeBytes
                var done = 0L; var lastPct = -1
                c.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n); done += n
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) { lastPct = pct; main.post { onProgress(pct) } }
                            }
                        }
                    }
                }
                c.disconnect()
                if (file.length() < 100_000) throw Exception("הקובץ שירד קטן מדי, כנראה ההורדה נכשלה")
                main.post {
                    try { install(ctx, file); onDone(null) }
                    catch (e: Exception) { onDone("לא הצלחתי לפתוח את המתקין: ${e.message}") }
                }
                return@Thread
            } catch (e: Exception) {
                error = e.message ?: "שגיאה בהורדה"
            }
            main.post { onDone(error) }
        }.start()
    }

    fun canInstall(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    /** פתיחת מסך ההרשאה "התקנה ממקור לא ידוע" עבור האפליקציה הזו. */
    fun openInstallPermissionSettings(ctx: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${ctx.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    }

    private fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "com.yochanan.pushup.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }
}
