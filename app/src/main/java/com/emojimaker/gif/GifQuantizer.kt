package com.emojimaker.gif

import kotlin.math.max
import kotlin.math.min

/**
 * Median-cut palette builder + nearest-colour mapper.
 *
 * Frames are ARGB int arrays (alpha is ignored: Discord emoji GIFs use a single
 * transparent index, which the caller can reserve).
 */
object GifQuantizer {

    fun medianCut(frames: List<IntArray>, maxColors: Int): IntArray {
        // Sampling every 3rd pixel is plenty for a 64-colour palette and keeps
        // the box-splitting fast on device.
        val pixels = ArrayList<Int>(frames.size * frames[0].size / 3 + 16)
        for (frame in frames) {
            var i = 0
            while (i < frame.size) {
                pixels.add(frame[i] and 0xFFFFFF)
                i += 3
            }
        }
        return medianCutPixels(pixels, maxColors)
    }

    private class Box(val colors: MutableList<Int>) {
        var rMin = 255; var rMax = 0
        var gMin = 255; var gMax = 0
        var bMin = 255; var bMax = 0

        init { refresh() }

        fun refresh() {
            rMin = 255; rMax = 0; gMin = 255; gMax = 0; bMin = 255; bMax = 0
            for (c in colors) {
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r < rMin) rMin = r
                if (r > rMax) rMax = r
                if (g < gMin) gMin = g
                if (g > gMax) gMax = g
                if (b < bMin) bMin = b
                if (b > bMax) bMax = b
            }
        }

        val volume: Int get() = (rMax - rMin + 1) * (gMax - gMin + 1) * (bMax - bMin + 1)

        fun average(): Int {
            var r = 0L
            var g = 0L
            var b = 0L
            for (c in colors) {
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
            }
            val n = max(1, colors.size)
            return ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (b / n).toInt()
        }
    }

    private fun medianCutPixels(pixels: List<Int>, maxColors: Int): IntArray {
        val boxes = ArrayList<Box>()
        boxes.add(Box(pixels.toMutableList()))

        while (boxes.size < maxColors) {
            var splitIndex = -1
            var bestScore = -1L
            for ((i, box) in boxes.withIndex()) {
                if (box.colors.size < 2) continue
                val score = box.volume.toLong() * box.colors.size
                if (score > bestScore) {
                    bestScore = score
                    splitIndex = i
                }
            }
            if (splitIndex < 0) break
            val box = boxes[splitIndex]
            val channel = when {
                box.rMax - box.rMin >= box.gMax - box.gMin && box.rMax - box.rMin >= box.bMax - box.bMin -> 16
                box.gMax - box.gMin >= box.bMax - box.bMin -> 8
                else -> 0
            }
            box.colors.sortBy { (it shr channel) and 0xFF }
            val mid = box.colors.size / 2
            val left = box.colors.subList(0, mid).toMutableList()
            val right = box.colors.subList(mid, box.colors.size).toMutableList()
            boxes[splitIndex] = Box(left)
            boxes.add(Box(right))
        }

        val palette = IntArray(256)
        for (i in boxes.indices) {
            val c = boxes[i].average()
            palette[i] = c
        }
        // duplicate the last colour into unused slots
        for (i in boxes.size until 256) palette[i] = palette[max(0, boxes.size - 1)]
        return palette
    }

    fun mapFrames(frames: List<IntArray>, palette: IntArray): List<ByteArray> {
        val lut = buildLookupTable(palette)
        return frames.map { frame -> mapFrame(frame, lut) }
    }

    fun mapFrame(frame: IntArray, palette: IntArray): ByteArray =
        mapFrame(frame, buildLookupTable(palette))

    /** RGB555 -> palette index. 32k lookups instead of 256 comparisons/pixel. */
    private fun buildLookupTable(palette: IntArray): ByteArray {
        val lut = ByteArray(32768)
        for (r in 0 until 32) {
            val rr = (r shl 3) or (r shr 2)
            for (g in 0 until 32) {
                val gg = (g shl 3) or (g shr 2)
                for (b in 0 until 32) {
                    val bb = (b shl 3) or (b shr 2)
                    lut[(r shl 10) or (g shl 5) or b] = nearest((rr shl 16) or (gg shl 8) or bb, palette)
                }
            }
        }
        return lut
    }

    private fun mapFrame(frame: IntArray, lut: ByteArray): ByteArray {
        val out = ByteArray(frame.size)
        for (i in frame.indices) {
            val p = frame[i]
            val index = (((p shr 19) and 0x1F) shl 10) or
                (((p shr 11) and 0x1F) shl 5) or
                ((p shr 3) and 0x1F)
            out[i] = lut[index]
        }
        return out
    }

    private fun nearest(color: Int, palette: IntArray): Byte {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        var best = 0
        var bestDistance = Int.MAX_VALUE
        for (i in 0 until 256) {
            val p = palette[i]
            val dr = r - ((p shr 16) and 0xFF)
            val dg = g - ((p shr 8) and 0xFF)
            val db = b - (p and 0xFF)
            val d = dr * dr + dg * dg + db * db
            if (d < bestDistance) {
                bestDistance = d
                best = i
                if (d == 0) break
            }
        }
        return best.toByte()
    }
}
