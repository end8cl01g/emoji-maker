package com.emojimaker.gif

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/**
 * Spike: can a 1.8 s, 128x128 animated GIF stay under Discord's 256 KiB limit
 * with a pure-Kotlin encoder?
 *
 * Frames come from the shipped artwork (the cat cell of the picker mockup) with
 * a small zoom/rotate animation, so the content complexity is realistic.
 * Bitmap decoding uses Android APIs (Robolectric native graphics) exactly like
 * the real pipeline will.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class GifEncoderSpikeTest {

    private val maxBytes = 256 * 1024

    @Test
    fun encodeUnder256KiB() {
        val frames15 = renderFrames(findSource(), 27)
        data class Combo(val fps: Int, val colors: Int)

        val combos = listOf(
            Combo(15, 256),
            Combo(15, 64),
            Combo(12, 64),
            Combo(12, 32),
            Combo(10, 32),
        )

        val outputDir = File("build/spike").apply { mkdirs() }
        val report = StringBuilder()
        var best: Pair<Combo, ByteArray>? = null

        for (combo in combos) {
            val frames = resample(frames15, combo.fps)
            val started = System.currentTimeMillis()
            val palette = GifQuantizer.buildPalette(frames, combo.colors)
            val indices = GifQuantizer.mapFrames(frames, palette)
            val writer = GifWriter(128, 128, palette.colors, palette.transparentIndex)
            indices.forEach { writer.addFrame(it, delayCentis = 100 / combo.fps) }
            val bytes = writer.finish()
            val ms = System.currentTimeMillis() - started
            report.appendLine(
                "fps=${combo.fps} colors=${combo.colors} frames=${indices.size} " +
                    "bytes=${bytes.size} (${bytes.size / 1024} KiB) encode=${ms}ms"
            )
            if (bytes.size <= maxBytes && best == null) {
                best = combo to bytes
                File(outputDir, "gif128_${combo.fps}fps_${combo.colors}c.gif").writeBytes(bytes)
            }
        }

        File(outputDir, "report.txt").writeText(report.toString())
        println(report)

        assertTrue("no combo fits under 256 KiB:\n$report", best != null)
        val chosenFile = outputDir.listFiles()?.firstOrNull { it.name.startsWith("gif128_") }
        assertTrue("no gif written", chosenFile != null)
        // Byte-level sanity: header + trailer + ImageIO can parse it.
        val bytes = chosenFile!!.readBytes()
        assertTrue("bad header", String(bytes, 0, 6, Charsets.US_ASCII) == "GIF89a")
        assertTrue("bad trailer", bytes.last().toInt() and 0xFF == 0x3B)
        assertTrue("output not decodable by BitmapFactory", BitmapFactory.decodeFile(chosenFile.absolutePath) != null)
        println("chosen: ${chosenFile.name} (${chosenFile.length()} bytes) at ${chosenFile.absolutePath}")
    }

    private fun resample(frames: List<IntArray>, fps: Int): List<IntArray> {
        val target = Math.round(1.8f * fps)
        if (target >= frames.size) return frames
        return (0 until target).map { i ->
            frames[Math.round(i * (frames.size - 1f) / (target - 1f))]
        }
    }

    private fun findSource(): Bitmap {
        val candidates = listOf(
            File("src/main/res/drawable-nodpi/screen_picker.jpg"),
            File("../app/src/main/res/drawable-nodpi/screen_picker.jpg"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("mockup not found in ${candidates.map { it.absolutePath }}")
        return BitmapFactory.decodeFile(file.absolutePath)
            ?: error("could not decode ${file.absolutePath}")
    }

    private fun renderFrames(source: Bitmap, count: Int): List<IntArray> {
        val cell = Bitmap.createBitmap(source, 135, 779, 152, 152)
        val out = ArrayList<IntArray>(count)
        val target = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(target)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val zoom = 1.0f + 0.06f * sin(PI * t).toFloat()
            val angle = Math.toDegrees(2.0 * sin(PI * t)).toFloat()
            val matrix = Matrix().apply {
                setTranslate(-cell.width / 2f, -cell.height / 2f)
                postScale(zoom * 128f / cell.width, zoom * 128f / cell.height)
                postRotate(angle)
                postTranslate(64f, 64f)
            }
            canvas.drawARGB(255, 30, 31, 34)
            canvas.drawBitmap(cell, matrix, paint)
            val pixels = IntArray(128 * 128)
            target.getPixels(pixels, 0, 128, 0, 0, 128, 128)
            out.add(pixels)
        }
        return out
    }
}
