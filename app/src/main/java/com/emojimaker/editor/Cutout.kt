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
        val extraKeys: List<Int> = emptyList(),
        val minPiecePercent: Int = 0, // drop detached pieces smaller than this %
        val edgeShrinkPx: Int = 1, // erode the matte to kill the background fringe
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
        val keySq = config.tolerance * config.tolerance * 3
        val extraTolerance = min(config.tolerance, 18)
        val extraSq = extraTolerance * extraTolerance * 3
        val globalSq = 150 * 150 * 3

        fun distanceSq(a: Int, b: Int): Int {
            val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
            val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
            val db = (a and 0xFF) - (b and 0xFF)
            return dr * dr + dg * dg + db * db
        }

        fun fitsKey(c: Int): Boolean {
            if (distanceSq(c, config.keyColor) <= keySq) return true
            for (extra in config.extraKeys) {
                if (distanceSq(c, extra) <= extraSq) return true
            }
            return false
        }

        fun nearAnyKey(c: Int): Boolean {
            if (distanceSq(c, config.keyColor) <= globalSq) return true
            for (extra in config.extraKeys) {
                if (distanceSq(c, extra) <= globalSq) return true
            }
            return false
        }

        fun isLetterbox(c: Int): Boolean {
            val luma = (299 * ((c shr 16) and 0xFF) + 587 * ((c shr 8) and 0xFF) +
                114 * (c and 0xFF)) / 1000
            return luma < 20
        }

        val background = BooleanArray(size * size)
        val queue = IntArray(size * size)
        var head = 0
        var tail = 0

        fun seed(index: Int) {
            if (background[index]) return
            val c = frame[index]
            if (fitsKey(c) || isLetterbox(c)) {
                background[index] = true
                queue[tail++] = index
            }
        }

        fun grow(index: Int, from: Int) {
            if (background[index]) return
            val c = frame[index]
            if (!nearAnyKey(c)) return
            val localSq = (config.tolerance / 2).coerceIn(3, 24).let { it * it * 3 }
            if (fitsKey(c) || isLetterbox(c) || distanceSq(c, frame[from]) <= localSq) {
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
        if (config.minPiecePercent > 0) {
            dropSmallPieces(foreground, size, config.minPiecePercent)
        }
        // Chroma keying always leaves a one-pixel fringe of background colour on
        // the matte edge. Shrinking the matte by a pixel removes it; the white
        // outline is then drawn from the shrunk mask, so the edge stays clean.
        repeat(config.edgeShrinkPx.coerceIn(0, 3)) {
            erodeInPlace(foreground, size)
        }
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

    private fun erodeInPlace(mask: BooleanArray, size: Int) {
        val snapshot = mask.copyOf()
        for (y in 0 until size) {
            for (x in 0 until size) {
                val index = y * size + x
                if (!snapshot[index]) continue
                val keep = (x > 0 && snapshot[index - 1]) &&
                    (x < size - 1 && snapshot[index + 1]) &&
                    (y > 0 && snapshot[index - size]) &&
                    (y < size - 1 && snapshot[index + size])
                if (!keep) mask[index] = false
            }
        }
    }

    private fun dropSmallPieces(foreground: BooleanArray, size: Int, percent: Int) {
        val minArea = (size * size * percent / 100).coerceAtLeast(1)
        val visited = BooleanArray(size * size)
        val queue = IntArray(size * size)
        for (start in foreground.indices) {
            if (!foreground[start] || visited[start]) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = true
            val component = ArrayList<Int>(256)
            while (head < tail) {
                val index = queue[head++]
                component.add(index)
                val x = index % size
                val y = index / size
                if (x > 0) enqueue(index - 1, foreground, visited, queue, tail).let { tail = it }
                if (x < size - 1) enqueue(index + 1, foreground, visited, queue, tail).let { tail = it }
                if (y > 0) enqueue(index - size, foreground, visited, queue, tail).let { tail = it }
                if (y < size - 1) enqueue(index + size, foreground, visited, queue, tail).let { tail = it }
            }
            if (component.size < minArea) {
                for (index in component) foreground[index] = false
            }
        }
    }

    private fun enqueue(
        index: Int,
        foreground: BooleanArray,
        visited: BooleanArray,
        queue: IntArray,
        tail: Int,
    ): Int {
        if (!foreground[index] || visited[index]) return tail
        visited[index] = true
        queue[tail] = index
        return tail + 1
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
