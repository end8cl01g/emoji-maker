package com.emojimaker.editor

import kotlin.math.abs
import kotlin.math.min

/**
 * Chroma-key cutout with a white sticker outline, operating on 128x128 ARGB
 * frames. Everything here is pure Kotlin so it can be unit tested on the JVM.
 */
object Cutout {

    data class Config(
        val keyColor: Int,
        val tolerance: Int, // 0..120 RGB distance
        val outlinePx: Int, // 0..12 white border thickness
    )

    /** Median of the four 6x6 corner patches — the usual background colour. */
    fun detectKey(frame: IntArray, size: Int): Int {
        val patch = 6
        val samples = ArrayList<Int>(patch * patch * 4)
        fun add(x0: Int, y0: Int) {
            for (y in y0 until y0 + patch) {
                for (x in x0 until x0 + patch) {
                    samples.add(frame[y * size + x] and 0xFFFFFF)
                }
            }
        }
        add(0, 0)
        add(size - patch, 0)
        add(0, size - patch)
        add(size - patch, size - patch)
        samples.sort()
        return samples[samples.size / 2]
    }

    /**
     * Returns ARGB pixels: background becomes alpha 0, the sticker gets a white
     * outline of [Config.outlinePx] pixels. Kept pixels keep their colour.
     */
    fun apply(frame: IntArray, size: Int, config: Config): IntArray {
        val kr = (config.keyColor shr 16) and 0xFF
        val kg = (config.keyColor shr 8) and 0xFF
        val kb = config.keyColor and 0xFF
        val toleranceSq = config.tolerance * config.tolerance * 3

        val matches = BooleanArray(size * size)
        for (i in frame.indices) {
            val c = frame[i]
            val dr = ((c shr 16) and 0xFF) - kr
            val dg = ((c shr 8) and 0xFF) - kg
            val db = (c and 0xFF) - kb
            matches[i] = dr * dr + dg * dg + db * db <= toleranceSq
        }

        // Only the background connected to the image border is removed. A
        // same-coloured patch inside the subject (hair, shirt, eyes) stays
        // opaque instead of leaving a hole.
        val background = BooleanArray(size * size)
        val queue = IntArray(size * size)
        var head = 0
        var tail = 0

        fun push(index: Int) {
            if (!background[index] && matches[index]) {
                background[index] = true
                queue[tail++] = index
            }
        }

        for (x in 0 until size) {
            push(x)
            push((size - 1) * size + x)
        }
        for (y in 0 until size) {
            push(y * size)
            push(y * size + size - 1)
        }
        while (head < tail) {
            val index = queue[head++]
            val x = index % size
            val y = index / size
            if (x > 0) push(index - 1)
            if (x < size - 1) push(index + 1)
            if (y > 0) push(index - size)
            if (y < size - 1) push(index + size)
        }

        val foreground = BooleanArray(size * size) { !background[it] }
        var outline = foreground
        repeat(config.outlinePx.coerceIn(0, 12)) {
            outline = dilate(outline, size)
        }

        val out = IntArray(size * size)
        for (i in out.indices) {
            out[i] = when {
                foreground[i] -> frame[i] or (0xFF shl 24)
                outline[i] -> 0xFFFFFFFF.toInt()
                else -> 0
            }
        }
        return out
    }

    private fun dilate(mask: BooleanArray, size: Int): BooleanArray {
        val out = BooleanArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (mask[y * size + x]) {
                    out[y * size + x] = true
                    continue
                }
                var hit = false
                for (dy in -1..1) {
                    if (hit) break
                    val ny = y + dy
                    if (ny < 0 || ny >= size) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx < 0 || nx >= size) continue
                        if (mask[ny * size + nx]) {
                            hit = true
                            break
                        }
                    }
                }
                out[y * size + x] = hit
            }
        }
        return out
    }

    /** Small helper used by the UI to show the detected key colour. */
    fun contrastTextColor(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val luma = (0.299 * r + 0.587 * g + 0.114 * b)
        return if (luma > 150) 0xFF1E1F22.toInt() else 0xFFFFFFFF.toInt()
    }

    fun colorDistance(a: Int, b: Int): Int {
        val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val db = (a and 0xFF) - (b and 0xFF)
        return min(255, (abs(dr) + abs(dg) + abs(db)) / 3)
    }
}
