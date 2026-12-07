package com.emojimaker.gif

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class WebpAnimEncoderTest {

    private val size = 32

    private fun frame(color: Int): IntArray =
        IntArray(size * size) { if (it % size < 8) 0 else color }

    @Test
    fun writesAnAnimatedWebp() {
        val frames = listOf(frame(0xFFFF0000.toInt()), frame(0xFF00FF00.toInt()), frame(0xFF0000FF.toInt()))
        val bytes = WebpAnimEncoder.encode(frames, size, fps = 12, quality = 80)

        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(bytes, 8, 4, Charsets.US_ASCII))
        assertTrue("VP8X missing", countChunk(bytes, "VP8X") == 1)
        assertTrue("ANIM missing", countChunk(bytes, "ANIM") == 1)
        assertEquals("ANMF count", 3, countChunk(bytes, "ANMF"))

        // VP8X flags: animation + alpha
        val vp8x = findChunk(bytes, "VP8X")
        assertTrue(vp8x >= 0)
        val flags = bytes[vp8x + 8].toInt() and 0xFF
        assertEquals(0x02 or 0x10, flags)

        val out = File("build/spike").apply { mkdirs() }.resolve("anim.webp")
        out.writeBytes(bytes)
        println("webp written: ${out.absolutePath} (${bytes.size} bytes)")
    }

    private fun findChunk(bytes: ByteArray, name: String): Int {
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val fourcc = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = (bytes[pos + 4].toInt() and 0xFF) or
                ((bytes[pos + 5].toInt() and 0xFF) shl 8) or
                ((bytes[pos + 6].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 7].toInt() and 0xFF) shl 24)
            if (fourcc == name) return pos
            pos += 8 + size + (size and 1)
        }
        return -1
    }

    private fun countChunk(bytes: ByteArray, name: String): Int {
        var pos = 12
        var count = 0
        while (pos + 8 <= bytes.size) {
            val fourcc = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = (bytes[pos + 4].toInt() and 0xFF) or
                ((bytes[pos + 5].toInt() and 0xFF) shl 8) or
                ((bytes[pos + 6].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 7].toInt() and 0xFF) shl 24)
            if (fourcc == name) count++
            pos += 8 + size + (size and 1)
        }
        return count
    }
}
