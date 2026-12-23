package com.yochanan.pushup

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mlkit.vision.pose.PoseLandmark

class PoseOverlayView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    private var points: List<Pair<Float, Float>> = emptyList()
    private var imgW = 1; private var imgH = 1
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00E5A0"); style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND; alpha = 220 }
    private val links = listOf(
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
        PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
        PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
        PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
        PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
        PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
        PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
        PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
        PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE)
    private var byType: Map<Int, Pair<Float, Float>> = emptyMap()

    fun setPose(landmarks: List<PoseLandmark>, imageWidth: Int, imageHeight: Int) {
        imgW = imageWidth; imgH = imageHeight
        byType = landmarks.associate { it.landmarkType to (it.position.x to it.position.y) }
        points = byType.values.toList(); invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width.toFloat() / imgW; val sy = height.toFloat() / imgH
        for ((a, b) in links) {
            val pa = byType[a]; val pb = byType[b]
            if (pa != null && pb != null)
                canvas.drawLine(pa.first * sx, pa.second * sy, pb.first * sx, pb.second * sy, line)
        }
        for (p in points) canvas.drawCircle(p.first * sx, p.second * sy, 12f, dot)
    }
}
