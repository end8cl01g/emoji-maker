package com.emojimaker.gif

import com.emojimaker.editor.Cutout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cutout -> palette -> GIF with transparency, end to end on the JVM. */
class CutoutGifIntegrationTest {

    private val size = 64
    private val green = 0x00B140

    private fun greenScreenFrame(): IntArray {
        val frame = IntArray(size * size) { 0xFF000000.toInt() or green }
        for (y in 20 until 44) {
            for (x in 20 until 44) frame[y * size + x] = 0xFFE5484D.toInt()
        }
        return frame
    }

    @Test
    fun producesTransparentGifWithWhiteOutline() {
        val config = Cutout.Config(
            keyColor = Cutout.detectKey(greenScreenFrame(), size),
            tolerance = 20,
            outlinePx = 2,
            edgeShrinkPx = 0,
        )
        val cut = listOf(greenScreenFrame(), greenScreenFrame()).map {
            Cutout.apply(it, size, config)
        }
        assertEquals(0, cut[0][0] ushr 24)
        assertEquals(0xFFFFFFFF.toInt(), cut[0][19 * size + 30]) // ring edge midpoint

        val palette = GifQuantizer.buildPalette(cut, 64)
        assertEquals(0, palette.transparentIndex)

        val writer = GifWriter(size, size, palette.colors, palette.transparentIndex)
        GifQuantizer.mapFrames(cut, palette).forEach { writer.addFrame(it, 8) }
        val bytes = writer.finish()

        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertTrue("transparency flag missing", hasTransparencyFlag(bytes))
        assertTrue("file too large for the test content", bytes.size < 64 * 1024)
    }

    private fun hasTransparencyFlag(bytes: ByteArray): Boolean {
        for (i in 0..bytes.size - 4) {
            if (bytes[i].toInt() == 0x21 &&
                bytes[i + 1].toInt() and 0xFF == 0xF9 &&
                bytes[i + 2].toInt() == 0x04 &&
                bytes[i + 3].toInt() and 0xFF == 0x05
            ) {
                return true
            }
        }
        return false
    }
}
