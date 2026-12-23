package com.yochanan.pushup

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/** שמירה מקומית: רישומי ימים + הגדרות התאמה אישית. */
object Store {
    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences("challenge", Context.MODE_PRIVATE)

    fun countFor(ctx: Context, date: LocalDate): Int = prefs(ctx).getInt("count_$date", 0)
    fun setCount(ctx: Context, date: LocalDate, count: Int) =
        prefs(ctx).edit().putInt("count_$date", count.coerceAtLeast(0)).apply()
    fun addToday(ctx: Context, delta: Int): Int {
        val today = LocalDate.now()
        val v = (countFor(ctx, today) + delta).coerceAtLeast(0)
        setCount(ctx, today, v); return v
    }
    fun noteFor(ctx: Context, date: LocalDate): String = prefs(ctx).getString("note_$date", "") ?: ""
    fun setNote(ctx: Context, date: LocalDate, note: String) =
        prefs(ctx).edit().putString("note_$date", note).apply()

    // הגדרות
    fun name(ctx: Context): String = prefs(ctx).getString("name", "יוחנן") ?: "יוחנן"
    fun setName(ctx: Context, v: String) = prefs(ctx).edit().putString("name", v).apply()
    fun frontCamera(ctx: Context): Boolean = prefs(ctx).getBoolean("front_camera", true)
    fun setFrontCamera(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean("front_camera", v).apply()
    fun showSkeleton(ctx: Context): Boolean = prefs(ctx).getBoolean("skeleton", true)
    fun setShowSkeleton(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean("skeleton", v).apply()
    fun vibrate(ctx: Context): Boolean = prefs(ctx).getBoolean("vibrate", true)
    fun setVibrate(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean("vibrate", v).apply()
    fun accent(ctx: Context): Int = prefs(ctx).getInt("accent", 0xFF00E5A0.toInt())
    fun setAccent(ctx: Context, v: Int) = prefs(ctx).edit().putInt("accent", v).apply()

    // כיול זוויות ספירה
    fun downAngle(ctx: Context): Double = prefs(ctx).getFloat("down_angle", 90f).toDouble()
    fun upAngle(ctx: Context): Double = prefs(ctx).getFloat("up_angle", 160f).toDouble()
    fun bodyAngle(ctx: Context): Double = prefs(ctx).getFloat("body_angle", 150f).toDouble()
    fun setAngles(ctx: Context, down: Float, up: Float, body: Float) =
        prefs(ctx).edit().putFloat("down_angle", down).putFloat("up_angle", up)
            .putFloat("body_angle", body).apply()

    // עדכונים: טוקן GitHub קריאה־בלבד נשמר רק במכשיר, לא בקוד
    fun githubToken(ctx: Context): String = prefs(ctx).getString("github_token", "") ?: ""
    fun setGithubToken(ctx: Context, v: String) =
        prefs(ctx).edit().putString("github_token", v.trim()).apply()
    fun autoUpdateCheck(ctx: Context): Boolean = prefs(ctx).getBoolean("auto_update", true)
    fun setAutoUpdateCheck(ctx: Context, v: Boolean) =
        prefs(ctx).edit().putBoolean("auto_update", v).apply()
    fun lastUpdateCheck(ctx: Context): Long = prefs(ctx).getLong("last_update_check", 0L)
    fun setLastUpdateCheck(ctx: Context, v: Long) =
        prefs(ctx).edit().putLong("last_update_check", v).apply()
    fun latestKnownVersion(ctx: Context): String =
        prefs(ctx).getString("latest_known_version", "") ?: ""
    fun setLatestKnownVersion(ctx: Context, v: String) =
        prefs(ctx).edit().putString("latest_known_version", v).apply()
}
