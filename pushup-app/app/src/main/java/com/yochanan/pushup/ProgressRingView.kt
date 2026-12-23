package com.yochanan.pushup

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** טבעת התקדמות עם טקסט באמצע. */
class ProgressRingView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    var fraction: Float = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    var centerText: String = "0"
        set(v) { field = v; invalidate() }
    var subText: String = ""
        set(v) { field = v; invalidate() }
    var accent: Int = Color.parseColor("#00E5A0")
        set(v) { field = v; invalidate() }

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22303E"); style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9AA7B4"); textAlign = Paint.Align.CENTER }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        val stroke = size * 0.085f
        track.strokeWidth = stroke; arc.strokeWidth = stroke; arc.color = accent
        val pad = stroke / 2 + 6f
        val rect = RectF((width - size) / 2 + pad, (height - size) / 2 + pad,
            (width + size) / 2 - pad, (height + size) / 2 - pad)
        canvas.drawArc(rect, 0f, 360f, false, track)
        if (fraction > 0f) canvas.drawArc(rect, -90f, 360f * fraction, false, arc)
        big.textSize = size * 0.32f; small.textSize = size * 0.12f
        canvas.drawText(centerText, width / 2f, height / 2f + size * 0.07f, big)
        if (subText.isNotEmpty()) canvas.drawText(subText, width / 2f, height / 2f + size * 0.25f, small)
    }
}
