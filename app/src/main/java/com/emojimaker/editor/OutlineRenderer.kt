package com.emojimaker.editor

import kotlin.math.min

/**
 * Uniform white sticker outline.
 *
 * Iterative 3x3 dilation is Chebyshev distance: corners turn square, the width
 * wobbles and spikes appear. Here the mask is upsampled 4x, a chamfer distance
 * transform gives the distance to the subject, and the ring is the band
 * `0 < dist <= radius`. Downsampling with majority voting restores smooth edges
 * at 128 px.
 */
object OutlineRenderer {

    private const val SUPERSAMPLE = 4
    private const val DIAGONAL = 1.4142135f
    private const val INF = 1e9f

    fun composite(
        frame: IntArray,
        foreground: BooleanArray,
        size: Int,
        outlinePx: Int,
    ): IntArray {
        val opaque = IntArray(size * size)
        for (i in opaque.indices) {
            opaque[i] = if (foreground[i]) frame[i] or (0xFF shl 24) else 0
        }
        if (outlinePx <= 0) return opaque

        val big = size * SUPERSAMPLE
        val mask = BooleanArray(big * big)
        for (y in 0 until big) {
            val srcY = (y / SUPERSAMPLE).coerceAtMost(size - 1)
            for (x in 0 until big) {
                val srcX = (x / SUPERSAMPLE).coerceAtMost(size - 1)
                mask[y * big + x] = foreground[srcY * size + srcX]
            }
        }

        val dist = FloatArray(big * big) { if (mask[it]) 0f else INF }

        // Forward pass.
        for (y in 0 until big) {
            for (x in 0 until big) {
                val i = y * big + x
                var d = dist[i]
                if (x > 0) d = min(d, dist[i - 1] + 1f)
                if (y > 0) {
                    d = min(d, dist[i - big] + 1f)
                    if (x > 0) d = min(d, dist[i - big - 1] + DIAGONAL)
                    if (x < big - 1) d = min(d, dist[i - big + 1] + DIAGONAL)
                }
                dist[i] = d
            }
        }
        // Backward pass.
        for (y in big - 1 downTo 0) {
            for (x in big - 1 downTo 0) {
                val i = y * big + x
                var d = dist[i]
                if (x < big - 1) d = min(d, dist[i + 1] + 1f)
                if (y < big - 1) {
                    d = min(d, dist[i + big] + 1f)
                    if (x < big - 1) d = min(d, dist[i + big + 1] + DIAGONAL)
                    if (x > 0) d = min(d, dist[i + big - 1] + DIAGONAL)
                }
                dist[i] = d
            }
        }

        val radius = outlinePx * SUPERSAMPLE.toFloat()
        val out = IntArray(size * size)
        val total = SUPERSAMPLE * SUPERSAMPLE
        for (y in 0 until size) {
            for (x in 0 until size) {
                var inside = 0
                var ring = 0
                for (sy in 0 until SUPERSAMPLE) {
                    val row = (y * SUPERSAMPLE + sy) * big
                    for (sx in 0 until SUPERSAMPLE) {
                        val index = row + x * SUPERSAMPLE + sx
                        if (mask[index]) {
                            inside++
                        } else if (dist[index] <= radius) {
                            ring++
                        }
                    }
                }
                out[y * size + x] = when {
                    inside * 2 >= total -> frame[y * size + x] or (0xFF shl 24)
                    (inside + ring) * 2 >= total -> 0xFFFFFFFF.toInt()
                    else -> 0
                }
            }
        }
        return out
    }
}
