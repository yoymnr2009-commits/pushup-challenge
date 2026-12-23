package com.yochanan.pushup

import kotlin.math.acos
import kotlin.math.sqrt

/** סופר שכיבות סמיכה לפי זווית מרפק. הזוויות ניתנות לכיול מההגדרות באפליקציה. */
class PushUpCounter(
    var downAngle: Double = 90.0,   // מתחת לזה = למטה
    var upAngle: Double = 160.0,    // מעל לזה = למעלה (יד ישרה)
    var bodyMinAngle: Double = 150.0 // כתף-ירך-קרסול: גוף ישר
) {
    var count = 0; private set
    private var isDown = false

    /** מחזיר true אם נספרה שכיבה חדשה. */
    fun onFrame(elbowAngle: Double, bodyAngle: Double): Boolean {
        if (bodyAngle < bodyMinAngle) return false
        if (!isDown && elbowAngle < downAngle) { isDown = true; return false }
        if (isDown && elbowAngle > upAngle) { isDown = false; count++; return true }
        return false
    }
    fun reset() { count = 0; isDown = false }
    fun restore(saved: Int) { count = saved; isDown = false }

    object Geometry {
        fun angle(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
            val abx = (ax - bx).toDouble(); val aby = (ay - by).toDouble()
            val cbx = (cx - bx).toDouble(); val cby = (cy - by).toDouble()
            val dot = abx * cbx + aby * cby
            val mag = sqrt(abx * abx + aby * aby) * sqrt(cbx * cbx + cby * cby)
            if (mag == 0.0) return 180.0
            return Math.toDegrees(acos((dot / mag).coerceIn(-1.0, 1.0)))
        }
    }
}
