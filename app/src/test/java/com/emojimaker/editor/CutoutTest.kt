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
            Cutout.Config(green, tolerance = 10, outlinePx = 0),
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
            Cutout.Config(green, tolerance = 10, outlinePx = 2),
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
            Cutout.Config(green, tolerance = 10, outlinePx = 0),
        )
        assertEquals(0, out[0] ushr 24) // border background still removed
        assertEquals(0xFF, out[16 * size + 16] ushr 24) // interior patch stays
    }

    @Test
    fun keepsEverythingWhenToleranceIsZeroAndColoursDiffer() {
        val out = Cutout.apply(
            frameWithSquare(),
            size,
            Cutout.Config(0x123456, tolerance = 0, outlinePx = 0),
        )
        assertTrue(out.all { (it ushr 24) == 0xFF })
    }
}
