package com.emojimaker.gif

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Minimal GIF89a writer with a global palette and LZW compression.
 *
 * Pure JVM (no Android APIs) so the spike can run as a unit test. The app's
 * pipeline will feed frames decoded by MediaCodec; the encoder is the same.
 */
class GifWriter(
    private val width: Int,
    private val height: Int,
    private val palette: IntArray,
    private val transparentIndex: Int = -1,
) {
    init {
        require(palette.size == 256) { "palette must hold 256 colors" }
        require(width in 1..65535 && height in 1..65535)
    }

    private val out = ByteArrayOutputStream()

    init {
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(width)
        writeShort(height)
        out.write(0xF7) // global color table, 8 bit color resolution, 256 entries
        out.write(0) // background colour index
        out.write(0) // pixel aspect ratio
        for (color in palette) {
            out.write((color shr 16) and 0xFF)
            out.write((color shr 8) and 0xFF)
            out.write(color and 0xFF)
        }
        // NETSCAPE looping extension: loop forever
        out.write(0x21)
        out.write(0xFF)
        out.write(0x0B)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(0x03)
        out.write(0x01)
        writeShort(0)
        out.write(0)
    }

    fun addFrame(indices: ByteArray, delayCentis: Int) {
        require(indices.size == width * height) { "frame must be ${width}x$height" }

        out.write(0x21)
        out.write(0xF9)
        out.write(0x04)
        out.write(if (transparentIndex >= 0) 0x05 else 0x04) // disposal 1 / 2 + transparency
        writeShort(delayCentis)
        out.write(if (transparentIndex >= 0) transparentIndex else 0)
        out.write(0)

        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0) // no local color table, no interlace

        out.write(8) // LZW minimum code size for a 256-colour table
        writeLzw(indices) // ends with the 0x00 block terminator
    }

    fun finish(): ByteArray {
        out.write(0x3B)
        return out.toByteArray()
    }

    fun writeTo(target: OutputStream): Int {
        val bytes = finish()
        target.write(bytes)
        return bytes.size
    }

    private fun writeShort(value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    /** Standard GIF LZW: 9..12 bit codes, LSB-first packing, sub-blocks of 255. */
    private fun writeLzw(pixels: ByteArray) {
        val clear = 1 shl 8
        val eoi = clear + 1
        var codeSize = 9
        var next = eoi + 1
        var table = HashMap<Int, Int>(8192)

        val block = ByteArrayOutputStream()
        var bitBuffer = 0
        var bitCount = 0

        fun flushBlock() {
            if (block.size() == 0) return
            val data = block.toByteArray()
            var offset = 0
            while (offset < data.size) {
                val chunk = minOf(255, data.size - offset)
                out.write(chunk)
                out.write(data, offset, chunk)
                offset += chunk
            }
            block.reset()
        }

        fun emit(code: Int) {
            bitBuffer = bitBuffer or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                block.write(bitBuffer and 0xFF)
                bitBuffer = bitBuffer ushr 8
                bitCount -= 8
                if (block.size() >= 255) flushBlock()
            }
        }

        emit(clear)

        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val value = pixels[i].toInt() and 0xFF
            val key = (prefix shl 8) or value
            val existing = table[key]
            if (existing != null) {
                prefix = existing
            } else {
                emit(prefix)
                if (next < 4096) {
                    table[key] = next
                    next++
                    if (next > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    emit(clear)
                    table = HashMap(8192)
                    codeSize = 9
                    next = eoi + 1
                }
                prefix = value
            }
        }
        emit(prefix)
        emit(eoi)

        if (bitCount > 0) {
            block.write(bitBuffer and 0xFF)
            if (block.size() >= 255) flushBlock()
        }
        flushBlock()
        out.write(0) // end of image data
    }
}
