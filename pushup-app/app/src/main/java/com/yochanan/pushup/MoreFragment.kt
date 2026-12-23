package com.yochanan.pushup

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.content.Intent
import android.net.Uri
import android.view.View as AndroidView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import com.yochanan.pushup.databinding.FragmentMoreBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MoreFragment : Fragment() {
    private var _b: FragmentMoreBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentMoreBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        val today = LocalDate.now()
        b.targetInfo.text = "היום: יום ${Challenge.dayNumber(today).coerceIn(0, 365)} · יעד ${Challenge.todayTarget()} שכיבות"

        fun showDay(day: Int) {
            val date = Challenge.START.plusDays((day - 1).toLong())
            b.daySeekInfo.text = "יום $day · ${date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))} · יעד $day שכיבות"
        }
        val startDay = Challenge.dayNumber(today).coerceIn(1, 365)
        b.daySeek.progress = startDay - 1
        showDay(startDay)
        b.daySeek.setOnSeekBarChangeListener(simple { showDay(it + 1) })

        b.nameInput.setText(Store.name(ctx))
        b.nameInput.addTextChangedListener { Store.setName(ctx, it.toString().ifBlank { "יוחנן" }) }
        b.frontCameraSwitch.isChecked = Store.frontCamera(ctx)
        b.frontCameraSwitch.setOnCheckedChangeListener { _, v -> Store.setFrontCamera(ctx, v) }
        b.skeletonSwitch.isChecked = Store.showSkeleton(ctx)
        b.skeletonSwitch.setOnCheckedChangeListener { _, v -> Store.setShowSkeleton(ctx, v) }
        b.vibrateSwitch.isChecked = Store.vibrate(ctx)
        b.vibrateSwitch.setOnCheckedChangeListener { _, v -> Store.setVibrate(ctx, v) }

        val accents = listOf(
            "ירוק" to 0xFF00E5A0.toInt(), "כחול" to 0xFF38BDF8.toInt(),
            "סגול" to 0xFFA78BFA.toInt(), "כתום" to 0xFFFB923C.toInt(),
            "ורוד" to 0xFFF472B6.toInt(), "צהוב" to 0xFFFACC15.toInt())
        for ((label, color) in accents) {
            b.accentRow.addView(Button(ctx).apply {
                text = label; setTextColor(Color.BLACK); setBackgroundColor(color)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
                setOnClickListener { Store.setAccent(ctx, color) }
            })
        }

        fun showAngles() {
            b.downInfo.text = "זווית למטה: ${Store.downAngle(ctx).toInt()}°"
            b.upInfo.text = "זווית למעלה: ${Store.upAngle(ctx).toInt()}°"
            b.bodyInfo.text = "גוף ישר: ${Store.bodyAngle(ctx).toInt()}°"
        }
        fun syncSeeks() {
            b.downSeek.progress = (Store.downAngle(ctx) - 60).toInt().coerceIn(0, 60)
            b.upSeek.progress = (Store.upAngle(ctx) - 130).toInt().coerceIn(0, 45)
            b.bodySeek.progress = (Store.bodyAngle(ctx) - 120).toInt().coerceIn(0, 50)
        }
        syncSeeks(); showAngles()
        val angleListener = simple {
            Store.setAngles(ctx, (60 + b.downSeek.progress).toFloat(),
                (130 + b.upSeek.progress).toFloat(), (120 + b.bodySeek.progress).toFloat())
            showAngles()
        }
        b.downSeek.setOnSeekBarChangeListener(angleListener)
        b.upSeek.setOnSeekBarChangeListener(angleListener)
        b.bodySeek.setOnSeekBarChangeListener(angleListener)
        b.resetAnglesBtn.setOnClickListener {
            Store.setAngles(ctx, 90f, 160f, 150f); syncSeeks(); showAngles()
        }

        setupUpdates(ctx)
    }

    private var pendingUpdate: Updater.ReleaseInfo? = null

    private fun setupUpdates(ctx: android.content.Context) {
        fun status(extra: String? = null) {
            val last = Store.lastUpdateCheck(ctx)
            val lastText = if (last == 0L) "עוד לא נבדק" else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(last))
            val latest = Store.latestKnownVersion(ctx)
            b.updateStatus.text = "גרסה מותקנת: ${Updater.installedVersion(ctx)}\nגרסה אחרונה: $latest\nבדיקה אחרונה: $lastText${if (extra != null) "\n$extra" else ""}"
        }
        status()

        b.autoUpdateSwitch.isChecked = Store.autoUpdateCheck(ctx)
        b.autoUpdateSwitch.setOnCheckedChangeListener { _, v -> Store.setAutoUpdateCheck(ctx, v) }
        if (Store.githubToken(ctx).isNotBlank()) b.tokenInput.setText(Store.githubToken(ctx))
        b.saveTokenBtn.setOnClickListener {
            Store.setGithubToken(ctx, b.tokenInput.text.toString())
            Toast.makeText(ctx, "הטוקן נשמר", Toast.LENGTH_SHORT).show()
        }
        b.createTokenBtn.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/settings/personal-access-tokens/new"))) }

        b.checkUpdateBtn.setOnClickListener {
            b.checkUpdateBtn.isEnabled = false
            status("בודק עדכונים…")
            Updater.check(ctx) { info, error ->
                if (_b == null) return@check
                b.checkUpdateBtn.isEnabled = true
                when {
                    error != null -> status("שגיאה: $error")
                    info == null -> status("לא נמצאה גרסה")
                    Updater.isNewer(info.version, Updater.installedVersion(ctx)) -> {
                        pendingUpdate = info
                        status("יש גרסה חדשה: ${info.version} (${String.format(Locale.US, "%.1f", info.sizeBytes / 1024.0 / 1024.0)}MB)")
                        b.downloadUpdateBtn.text = "הורד והתקן גרסה ${info.version}"
                        b.downloadUpdateBtn.visibility = AndroidView.VISIBLE
                    }
                    else -> { pendingUpdate = null; b.downloadUpdateBtn.visibility = AndroidView.GONE; status("מעודכן ✓") }
                }
            }
        }
        b.downloadUpdateBtn.setOnClickListener {
            val info = pendingUpdate ?: return@setOnClickListener
            if (!Updater.canInstall(ctx)) {
                Toast.makeText(ctx, "צריך לאשר התקנה מהאפליקציה הזו, ואז ללחוץ שוב על ההורדה", Toast.LENGTH_LONG).show()
                Updater.openInstallPermissionSettings(ctx)
                return@setOnClickListener
            }
            b.downloadUpdateBtn.isEnabled = false
            b.updateProgress.visibility = AndroidView.VISIBLE
            b.updateProgressText.visibility = AndroidView.VISIBLE
            b.updateProgress.progress = 0
            b.updateProgressText.text = "מוריד גרסה ${info.version}… 0%"
            Updater.downloadAndInstall(ctx, info,
                onProgress = { pct ->
                    if (_b != null) {
                        b.updateProgress.progress = pct
                        b.updateProgressText.text = "מוריד גרסה ${info.version}… $pct%"
                    }
                },
                onDone = { error ->
                    if (_b == null) return@downloadAndInstall
                    b.downloadUpdateBtn.isEnabled = true
                    b.updateProgress.visibility = AndroidView.GONE
                    b.updateProgressText.visibility = AndroidView.GONE
                    if (error != null) status("ההורדה נכשלה: $error")
                    else status("ההורדה הסתיימה, אשר את ההתקנה במסך שנפתח")
                })
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
    private fun simple(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) = onChange(p)
        override fun onStartTrackingTouch(s: SeekBar?) {}
        override fun onStopTrackingTouch(s: SeekBar?) {}
    }
}
