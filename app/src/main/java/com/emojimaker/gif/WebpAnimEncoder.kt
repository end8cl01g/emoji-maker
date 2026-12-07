package com.emojimaker.gif

import android.graphics.Bitmap
import android.os.Build
import java.io.ByteArrayOutputStream

/**
 * Animated WebP writer built on the platform encoder.
 *
 * Android has no animated-WebP API, but `Bitmap.compress(WEBP)` produces a valid
 * single-frame file. Each frame's ALPH/VP8 chunks are lifted out and packed into
 * an extended WebP container (VP8X + ANIM + ANMF). No NDK dependency.
 *
 * Frames are ARGB; alpha 0 becomes transparent in the output.
 */
object WebpAnimEncoder {

    fun encode(frames: List<IntArray>, size: Int, fps: Int, quality: Int): ByteArray {
        require(frames.isNotEmpty())
        val hasAlpha = frames.any { frame -> frame.any { (it ushr 24) == 0 } }
        val framePayloads = ArrayList<ByteArray>(frames.size)
        for (frame in frames) {
            val bitmap = Bitmap.createBitmap(frame, size, size, Bitmap.Config.ARGB_8888)
            val buffer = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, quality, buffer)
            bitmap.recycle()
            framePayloads.add(imageChunks(buffer.toByteArray()))
        }

        val riff = ByteArrayOutputStream()
        fun fourcc(value: String) = riff.write(value.toByteArray(Charsets.US_ASCII))
        fun u32(value: Int) {
            riff.write(value and 0xFF)
            riff.write((value shr 8) and 0xFF)
            riff.write((value shr 16) and 0xFF)
            riff.write((value shr 24) and 0xFF)
        }
        fun u24(value: Int) {
            riff.write(value and 0xFF)
            riff.write((value shr 8) and 0xFF)
            riff.write((value shr 16) and 0xFF)
        }
        fun chunkHeader(name: String, payloadSize: Int) {
            fourcc(name)
            u32(payloadSize)
        }

        // VP8X
        val flags = 0x02 or (if (hasAlpha) 0x10 else 0x00) // animation (+ alpha)
        chunkHeader("VP8X", 10)
        riff.write(flags)
        riff.write(0); riff.write(0); riff.write(0)
        u24(size - 1)
        u24(size - 1)

        // ANIM: transparent background, loop forever
        chunkHeader("ANIM", 6)
        u32(0)
        riff.write(0)
        riff.write(0)

        val durationMs = (1000 / fps).coerceAtLeast(10)
        for (payload in framePayloads) {
            chunkHeader("ANMF", 16 + payload.size)
            u24(0); u24(0) // x, y
            u24(size - 1); u24(size - 1)
            u24(durationMs)
            riff.write(0x03) // do not blend | dispose to background
            riff.write(payload)
            if (payload.size and 1 == 1) riff.write(0) // pad ANMF payload to even
        }

        val body = riff.toByteArray()
        val out = ByteArrayOutputStream(body.size + 12)
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        out.write((body.size + 4) and 0xFF)
        out.write(((body.size + 4) shr 8) and 0xFF)
        out.write(((body.size + 4) shr 16) and 0xFF)
        out.write(((body.size + 4) shr 24) and 0xFF)
        out.write("WEBP".toByteArray(Charsets.US_ASCII))
        out.write(body)
        return out.toByteArray()
    }

    /** RIFF header + VP8X/ALPH/VP8 chunks of one frame, without the outer RIFF. */
    private fun imageChunks(file: ByteArray): ByteArray {
        val chunks = ByteArrayOutputStream()
        var pos = 12 // RIFF....WEBP
        while (pos + 8 <= file.size) {
            val name = String(file, pos, 4, Charsets.US_ASCII)
            val size = le32(file, pos + 4)
            val end = pos + 8 + size + (size and 1)
            if (name == "ALPH" || name == "VP8 " || name == "VP8L") {
                chunks.write(file, pos, minOf(end, file.size) - pos)
            }
            pos = end
        }
        return chunks.toByteArray()
    }

    private fun le32(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
}
