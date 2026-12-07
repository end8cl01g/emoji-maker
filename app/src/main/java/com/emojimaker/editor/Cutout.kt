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

    /**
     * Median of a band around the frame border, ignoring near-black pixels.
     * Videos are often letterboxed: sampling the very corners would pick the
     * black bars instead of the real background.
     */
    fun detectKey(frame: IntArray, size: Int): Int {
        // Side bands only: top/bottom often contain letterbox bars, and even a
        // median over a mixed border lands on a meaningless grey.
        val band = (size / 16).coerceIn(3, 10)
        val yStart = size / 8
        val yEnd = size - size / 8
        val buckets = HashMap<Int, Int>() // quantised colour -> count
        val sums = HashMap<Int, LongArray>()

        fun sample(x: Int, y: Int) {
            val c = frame[y * size + x] and 0xFFFFFF
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val luma = (299 * r + 587 * g + 114 * b) / 1000
            if (luma < 24) return
            val q = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            buckets[q] = (buckets[q] ?: 0) + 1
            val acc = sums.getOrPut(q) { LongArray(3) }
            acc[0] += r.toLong()
            acc[1] += g.toLong()
            acc[2] += b.toLong()
        }

        for (y in yStart until yEnd) {
            for (x in 0 until band) {
                sample(x, y)
                sample(size - 1 - x, y)
            }
        }
        if (buckets.isEmpty()) return 0
        val best = buckets.maxByOrNull { it.value }!!
        val acc = sums[best.key] ?: return best.key
        val n = best.value.coerceAtLeast(1)
        return ((acc[0] / n).toInt() shl 16) or ((acc[1] / n).toInt() shl 8) or (acc[2] / n).toInt()
    }

    fun apply(frame: IntArray, size: Int, config: Config): IntArray {
        val kr = (config.keyColor shr 16) and 0xFF
        val kg = (config.keyColor shr 8) and 0xFF
        val kb = (config.keyColor and 0xFF)
        val keySq = config.tolerance * config.tolerance * 3
        val localSq = (config.tolerance / 2).coerceIn(3, 24).let { it * it * 3 }
        val globalSq = 150 * 150 * 3

        fun closeToKey(c: Int): Boolean {
            val dr = ((c shr 16) and 0xFF) - kr
            val dg = ((c shr 8) and 0xFF) - kg
            val db = (c and 0xFF) - kb
            return dr * dr + dg * dg + db * db <= keySq
        }

        fun distanceSq(a: Int, b: Int): Int {
            val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
            val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
            val db = (a and 0xFF) - (b and 0xFF)
            return dr * dr + dg * dg + db * db
        }

        fun isLetterbox(c: Int): Boolean {
            val luma = (299 * ((c shr 16) and 0xFF) + 587 * ((c shr 8) and 0xFF) +
                114 * (c and 0xFF)) / 1000
            return luma < 20
        }

        // Region growing from the border: a pixel joins if it matches the key,
        // is letterbox black, or is very close to an already accepted neighbour.
        // The neighbour rule lets the mask follow gradients (cream -> peach)
        // while the character outline stops it.
        val background = BooleanArray(size * size)
        val queue = IntArray(size * size)
        var head = 0
        var tail = 0

        fun seed(index: Int) {
            if (background[index]) return
            val c = frame[index]
            if (closeToKey(c) || isLetterbox(c)) {
                background[index] = true
                queue[tail++] = index
            }
        }

        fun grow(index: Int, from: Int) {
            if (background[index]) return
            val c = frame[index]
            val dr = ((c shr 16) and 0xFF) - kr
            val dg = ((c shr 8) and 0xFF) - kg
            val db = (c and 0xFF) - kb
            val fromKey = dr * dr + dg * dg + db * db
            if (fromKey > globalSq) return
            if (closeToKey(c) || isLetterbox(c) || distanceSq(c, frame[from]) <= localSq) {
                background[index] = true
                queue[tail++] = index
            }
        }

        for (x in 0 until size) {
            seed(x)
            seed((size - 1) * size + x)
        }
        for (y in 0 until size) {
            seed(y * size)
            seed(y * size + size - 1)
        }
        while (head < tail) {
            val index = queue[head++]
            val x = index % size
            val y = index / size
            if (x > 0) grow(index - 1, index)
            if (x < size - 1) grow(index + 1, index)
            if (y > 0) grow(index - size, index)
            if (y < size - 1) grow(index + size, index)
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
