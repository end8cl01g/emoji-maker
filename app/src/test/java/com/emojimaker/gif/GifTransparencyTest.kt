package com.emojimaker.gif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GifTransparencyTest {

    private val size = 16

    private fun frame(): IntArray {
        val frame = IntArray(size * size) { 0 } // transparent
        for (y in 4 until 12) {
            for (x in 4 until 12) frame[y * size + x] = 0xFFFF0000.toInt()
        }
        return frame
    }

    @Test
    fun reservesIndexZeroAndMapsTransparentPixels() {
        val frames = listOf(frame(), frame())
        val palette = GifQuantizer.buildPalette(frames, 64)
        assertEquals(0, palette.transparentIndex)

        val indices = GifQuantizer.mapFrames(frames, palette)
        assertEquals(0, indices[0][0].toInt()) // corner stays transparent
        assertNotEquals(0, indices[0][8 * size + 8].toInt()) // subject uses a real colour

        val writer = GifWriter(size, size, palette.colors, palette.transparentIndex)
        indices.forEach { writer.addFrame(it, delayCentis = 8) }
        val bytes = writer.finish()

        // Graphic Control Extension with the transparency flag set.
        val gce = indexOf(bytes, byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x05))
        assertTrue("GCE with transparency flag not found", gce >= 0)
        assertEquals(0, bytes[gce + 6].toInt()) // transparent colour index

        // A frame without transparency must not set the flag.
        val opaque = listOf(IntArray(size * size) { 0xFFFF0000.toInt() })
        val solid = GifQuantizer.buildPalette(opaque, 64)
        assertEquals(-1, solid.transparentIndex)
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray): Int {
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
