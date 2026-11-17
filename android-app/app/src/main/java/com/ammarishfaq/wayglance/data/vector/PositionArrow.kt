package com.ammarishfaq.wayglance.data.vector

import kotlin.math.cos
import kotlin.math.sin

/**
 * The "you are here" arrow on the OLED: a notched arrowhead pointing along the heading. A dot
 * reads as just another blob on a 1-bit map; an arrow says both where you are and which way
 * you're going.
 */
object PositionArrow {

    // Outline in panel pixels, pointing up (north): tip, right wing, notch, left wing.
    // About 12 px long, so it stays readable on a 64 px tall panel.
    private val LOCAL_X = floatArrayOf(0f, 5f, 0f, -5f)
    private val LOCAL_Y = floatArrayOf(-7f, 5f, 2f, 5f)

    /** How much bigger the cleared halo is than the arrow, so it stands off roads and the route. */
    const val HALO_SCALE = 1.6f

    /**
     * Polygon for an arrow centred at ([cx], [cy]) turned to [headingDeg] (clockwise from north,
     * like a compass bearing; screen y grows downwards), scaled by [scale].
     */
    fun polygon(cx: Float, cy: Float, headingDeg: Float, scale: Float = 1f): Pair<FloatArray, FloatArray> {
        val rad = Math.toRadians(headingDeg.toDouble())
        val s = sin(rad).toFloat()
        val c = cos(rad).toFloat()
        val xs = FloatArray(LOCAL_X.size) { cx + (LOCAL_X[it] * c - LOCAL_Y[it] * s) * scale }
        val ys = FloatArray(LOCAL_X.size) { cy + (LOCAL_X[it] * s + LOCAL_Y[it] * c) * scale }
        return xs to ys
    }
}
