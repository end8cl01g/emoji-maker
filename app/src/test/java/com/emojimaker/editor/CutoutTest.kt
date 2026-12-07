package com.emojimaker.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CutoutTest {

    private val size = 32
    private val green = 0x00FF00
    private val red = 0xFF0000

    private fun frameWithSquare(): IntArray {
        val frame = IntArray(size * size) { green }
        for (y in 10 until 22) {
            for (x in 10 until 22) frame[y * size + x] = red
        }
        return frame
    }

    @Test
    fun detectsCornerKey() {
        val key = Cutout.detectKey(frameWithSquare(), size)
        assertEquals(0x00FF00, key)
    }

    @Test
    fun removesBackgroundAndKeepsSubject() {
        val out = Cutout.apply(
            frameWithSquare(),
            size,
            Cutout.Config(green, tolerance = 10, outlinePx = 0, edgeShrinkPx = 0),
        )
        assertEquals(0, out[0] ushr 24) // corner transparent
        assertEquals(0xFF, out[16 * size + 16] ushr 24) // subject opaque
        assertEquals(red, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun drawsWhiteOutlineOutsideSubject() {
        val out = Cutout.apply(
            frameWithSquare(),
            size,
            Cutout.Config(green, tolerance = 10, outlinePx = 2, edgeShrinkPx = 0),
        )
        // one pixel outside the square becomes white
        assertEquals(0xFFFFFFFF.toInt(), out[9 * size + 9])
        // two pixels outside is transparent again
        assertEquals(0, out[7 * size + 7])
        // subject itself is untouched
        assertEquals(red, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun keepsInteriorPixelsThatMatchTheBackground() {
        val frame = frameWithSquare()
        // a green patch inside the red square must not become a hole
        for (y in 14 until 18) {
            for (x in 14 until 18) frame[y * size + x] = green
        }
        val out = Cutout.apply(
            frame,
            size,
            Cutout.Config(green, tolerance = 10, outlinePx = 0, edgeShrinkPx = 0),
        )
        assertEquals(0, out[0] ushr 24) // border background still removed
        assertEquals(0xFF, out[16 * size + 16] ushr 24) // interior patch stays
    }

    @Test
    fun ignoresLetterboxBarsWhenDetectingTheKey() {
        val cream = 0xFFF8E7C9.toInt()
        val frame = IntArray(size * size) { cream }
        for (y in 0 until 4) {
            for (x in 0 until size) {
                frame[y * size + x] = 0xFF000000.toInt()
                frame[(size - 1 - y) * size + x] = 0xFF000000.toInt()
            }
        }
        for (y in 12 until 20) {
            for (x in 12 until 20) frame[y * size + x] = red
        }

        assertEquals(cream and 0xFFFFFF, Cutout.detectKey(frame, size))

        val out = Cutout.apply(frame, size, Cutout.Config(cream and 0xFFFFFF, 12, 0, edgeShrinkPx = 0))
        assertEquals(0, out[0] ushr 24) // black bar removed
        assertEquals(0, out[16 * size + 2] ushr 24) // cream background removed
        assertEquals(red, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun followsAGradientBackground() {
        // vertical cream -> peach gradient with a subject in the middle
        val frame = IntArray(size * size)
        for (y in 0 until size) {
            val t = y.toFloat() / (size - 1)
            val r = (248 - 10 * t).toInt()
            val g = (231 - 20 * t).toInt()
            val b = (201 - 30 * t).toInt()
            for (x in 0 until size) {
                frame[y * size + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        for (y in 12 until 20) {
            for (x in 12 until 20) frame[y * size + x] = red
        }
        val key = Cutout.detectKey(frame, size)
        val out = Cutout.apply(frame, size, Cutout.Config(key, tolerance = 24, outlinePx = 0, edgeShrinkPx = 0))

        assertEquals(0, out[0] ushr 24) // top edge removed
        assertEquals(0, out[(size - 1) * size + 0] ushr 24) // bottom edge removed
        assertEquals(red, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun removesWhiteBackgroundAndBlackBarsTogether() {
        val white = 0xFFFFFF
        val frame = IntArray(size * size) { white }
        for (y in 0 until 4) {
            for (x in 0 until size) {
                frame[y * size + x] = 0xFF000000.toInt()
                frame[(size - 1 - y) * size + x] = 0xFF000000.toInt()
            }
        }
        for (y in 12 until 20) {
            for (x in 12 until 20) frame[y * size + x] = 0xFFC08040.toInt()
        }
        val out = Cutout.apply(
            frame,
            size,
            Cutout.Config(
                white,
                tolerance = 24,
                outlinePx = 0,
                extraKeys = listOf(0x000000),
                edgeShrinkPx = 0,
            ),
        )
        assertEquals(0, out[0] ushr 24) // black bar gone
        assertEquals(0, out[10 * size + 2] ushr 24) // white background gone
        assertEquals(0xFFC08040.toInt() and 0xFFFFFF, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun dropsDetachedSmallPieces() {
        val frame = frameWithSquare()
        // a 2x2 detached blob at the far corner
        for (y in 1 until 3) {
            for (x in 1 until 3) frame[y * size + x] = 0xFF00FFFF.toInt()
        }
        val without = Cutout.apply(frame, size, Cutout.Config(green, 10, 0, edgeShrinkPx = 0))
        assertEquals(0xFF, without[1 * size + 1] ushr 24)

        val cleaned = Cutout.apply(
            frame,
            size,
            Cutout.Config(green, 10, 0, minPiecePercent = 2, edgeShrinkPx = 0),
        )
        assertEquals(0, cleaned[1 * size + 1] ushr 24) // small piece dropped
        assertEquals(0xFF, cleaned[16 * size + 16] ushr 24) // subject kept
    }

    @Test
    fun erodesTheEdgeFringe() {
        val out = Cutout.apply(
            frameWithSquare(),
            size,
            Cutout.Config(green, tolerance = 10, outlinePx = 2, edgeShrinkPx = 1),
        )
        // the square was 10..21; with a 1px shrink its outermost ring is gone
        assertEquals(0xFF, out[16 * size + 16] ushr 24) // centre kept
        assertEquals(0xFFFFFFFF.toInt(), out[10 * size + 10]) // ring replaced by outline
    }

    @Test
    fun keysOutGreenScreenShadowsAtTheSameTolerance() {
        // same chroma as #00B140, luma down to 45% (shadow)
        val frame = IntArray(size * size)
        for (y in 0 until size) {
            val factor = 1.0 - 0.55 * (y.toDouble() / (size - 1))
            val r = (0 * factor).toInt()
            val g = (177 * factor).toInt()
            val b = (64 * factor).toInt()
            for (x in 0 until size) {
                frame[y * size + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        for (y in 10 until 22) {
            for (x in 10 until 22) frame[y * size + x] = 0xFFC08040.toInt()
        }
        val out = Cutout.apply(
            frame,
            size,
            Cutout.Config(0x00B140, tolerance = 40, outlinePx = 0, edgeShrinkPx = 0),
        )
        assertEquals(0, out[0] ushr 24) // bright green
        assertEquals(0, out[(size - 1) * size + 5] ushr 24) // shadowed green
        assertEquals(0xFFC08040.toInt() and 0xFFFFFF, out[16 * size + 16] and 0xFFFFFF)
    }

    @Test
    fun doesNotLeakIntoTheSubjectThroughASoftEdge() {
        val brown = 0xFFA07050.toInt()
        val frame = IntArray(size * size) { 0xFF00B140.toInt() }
        for (y in 10 until 22) {
            for (x in 10 until 22) frame[y * size + x] = brown
        }
        // one-pixel blend between green and brown (anti-aliased edge)
        for (y in 9..22) {
            for (x in 9..22) {
                if (frame[y * size + x] == 0xFF00B140.toInt()) {
                    frame[y * size + x] = 0xFF507060.toInt()
                }
            }
        }
        val out = Cutout.apply(
            frame,
            size,
            Cutout.Config(0x00B140, tolerance = 40, outlinePx = 0, edgeShrinkPx = 0),
        )
        assertEquals(0, out[0] ushr 24)
        assertEquals(brown and 0xFFFFFF, out[16 * size + 16] and 0xFFFFFF)
        assertEquals(0xFF, out[10 * size + 10] ushr 24) // subject corner survives
    }

    @Test
    fun outlineHasUniformWidthOnEverySide() {
        val square = IntArray(size * size) { 0xFF00B140.toInt() }
        for (y in 10 until 22) {
            for (x in 10 until 22) square[y * size + x] = 0xFFC08040.toInt()
        }
        val out = Cutout.apply(
            square,
            size,
            Cutout.Config(0x00B140, tolerance = 20, outlinePx = 4, edgeShrinkPx = 0),
        )

        fun ringWidth(from: Int, to: Int, point: (Int) -> Int): Int {
            var count = 0
            var i = from
            while (i != to && point(i) == 0xFFFFFFFF.toInt()) {
                count++
                i += if (to > from) 1 else -1
            }
            return count
        }

        val left = ringWidth(6, 10) { x -> out[16 * size + x] }
        val right = ringWidth(22, 26) { x -> out[16 * size + x] }
        val top = ringWidth(6, 10) { y -> out[y * size + 16] }
        val bottom = ringWidth(22, 26) { y -> out[y * size + 16] }

        assertEquals(4, left)
        assertEquals(4, right)
        assertEquals(4, top)
        assertEquals(4, bottom)
        // one pixel further out is transparent, not a stray ring pixel
        assertEquals(0, out[16 * size + 5] ushr 24)
    }

    @Test
    fun keepsEverythingWhenToleranceIsZeroAndColoursDiffer() {
        val out = Cutout.apply(
            frameWithSquare(),
            size,
            Cutout.Config(0x123456, tolerance = 0, outlinePx = 0, edgeShrinkPx = 0),
        )
        assertTrue(out.all { (it ushr 24) == 0xFF })
    }
}
