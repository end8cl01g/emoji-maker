package com.emojimaker.editor

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.emojimaker.gif.GifQuantizer
import com.emojimaker.gif.GifWriter
import com.emojimaker.gif.WebpAnimEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class VideoInfo(
    val durationMs: Long,
    val width: Int,
    val height: Int,
)

data class ExportProgress(val step: String, val done: Int, val total: Int)

enum class OutputFormat(val extension: String, val mime: String) {
    GIF("gif", "image/gif"),
    WEBP("webp", "image/webp"),
}

data class ExportResult(
    val file: File,
    val bytes: Int,
    val fps: Int,
    val colors: Int,
    val frames: Int,
    val fitsBudget: Boolean,
    val elapsedMs: Long,
    val samplingMs: Long,
    val transparent: Boolean,
    val keyColor: Int? = null,
    val removedPercent: Int? = null,
    val format: OutputFormat = OutputFormat.GIF,
)

/**
 * M1 exporter: sample frames from the picked video, centre-crop to 1:1, then
 * encode a 128x128 GIF and shrink it until it fits Discord's 256 KiB limit.
 *
 * Frame sampling uses MediaMetadataRetriever, which keeps M1 free of a media3
 * dependency; a later milestone can switch to MediaCodec for frame accuracy.
 */
object GifExporter {

    const val SIZE = 128
    const val MAX_BYTES = 256 * 1024
    private const val SAMPLE_FPS = 12

    // Three rungs keep the worst case at two encodes; the physics of GIF is
    // roughly bytes ∝ fps x colours^(1/2), so the middle jump is safe.
    private val ladder = listOf(
        12 to 64,
        10 to 32,
        8 to 16,
    )

    fun readInfo(context: Context, uri: Uri): VideoInfo? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: return null
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: return null
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: return null
            VideoInfo(duration, width, height)
        } catch (error: Exception) {
            null
        } finally {
            retriever.release()
        }
    }

    suspend fun export(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        target: File,
        cutout: Cutout.Config? = null,
        format: OutputFormat = OutputFormat.WEBP,
        onProgress: (ExportProgress) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        val durationMs = (endMs - startMs).coerceAtLeast(200)
        val started = System.currentTimeMillis()

        onProgress(ExportProgress("Sampling frames", 0, 0))
        var frames = try {
            VideoFrameSampler.sample(
                context = context,
                uri = uri,
                startMs = startMs,
                endMs = endMs,
                targetFps = SAMPLE_FPS,
                targetSize = SIZE,
            ) { done, total -> onProgress(ExportProgress("Sampling frames", done, total)) }.frames
        } catch (codecFailure: Throwable) {
            // Some devices/containers only work through MediaMetadataRetriever.
            sampleWithRetriever(context, uri, startMs, endMs, onProgress)
        }
        coroutineContext.ensureActive()
        var usedKey: Int? = null
        var removedPercent: Int? = null
        if (cutout != null) {
            val key = if (cutout.keyColor == 0) Cutout.detectKey(frames.first(), SIZE) else cutout.keyColor
            usedKey = key
            val config = cutout.copy(keyColor = key)
            frames = frames.map { Cutout.apply(it, SIZE, config) }
            val transparentPixels = frames.first().count { (it ushr 24) == 0 }
            removedPercent = transparentPixels * 100 / (SIZE * SIZE)
        }
        val sampledMs = System.currentTimeMillis() - started
        if (frames.isEmpty()) error("No frames could be decoded")

        var best: ExportResult? = null
        val steps: List<Triple<Int, Int, Int>> = if (format == OutputFormat.WEBP) {
            // fps, quality, colours(unused)
            listOf(Triple(12, 80, 0), Triple(10, 80, 0), Triple(12, 60, 0), Triple(10, 60, 0), Triple(8, 60, 0))
        } else {
            listOf(Triple(12, 64, 64), Triple(10, 32, 32), Triple(8, 16, 16))
        }
        for ((fps, qualityParam, colours) in steps) {
            coroutineContext.ensureActive()
            try {
                val resampled = resample(frames, durationMs, fps)
                val label = if (format == OutputFormat.WEBP) "Encoding $fps fps · q$qualityParam" else "Encoding $fps fps · $colours colours"
                onProgress(ExportProgress(label, 0, resampled.size))
                val bytes = if (format == OutputFormat.WEBP) {
                    WebpAnimEncoder.encode(resampled, SIZE, fps, qualityParam)
                } else {
                    val palette = GifQuantizer.buildPalette(resampled, colours)
                    val indices = GifQuantizer.mapFrames(resampled, palette)
                    val writer = GifWriter(SIZE, SIZE, palette.colors, palette.transparentIndex)
                    indices.forEach { writer.addFrame(it, delayCentis = 100 / fps) }
                    writer.finish()
                }
                onProgress(ExportProgress(label, resampled.size, resampled.size))

                val fits = bytes.size <= MAX_BYTES
                val result = ExportResult(
                    target,
                    bytes.size,
                    fps,
                    colours,
                    resampled.size,
                    fits,
                    System.currentTimeMillis() - started,
                    sampledMs,
                    cutout != null,
                    usedKey,
                    removedPercent,
                    format,
                )
                if (best == null || bytes.size < best.bytes) {
                    best = result
                    target.writeBytes(bytes)
                }
                if (fits) break
            } catch (failure: Throwable) {
                if (best == null && failure is Error) throw failure
            }
        }
        best ?: error("export produced no GIF")
    }

    /** One frame at [timeMs], centre-cropped and scaled to 128x128 ARGB. */
    fun previewFrame(context: Context, uri: Uri, timeMs: Long): IntArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bitmap = retriever.getFrameAtTime(timeMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: return null
            val pixels = toSquare(bitmap)
            bitmap.recycle()
            pixels
        } catch (failure: Throwable) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun sampleWithRetriever(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        onProgress: (ExportProgress) -> Unit,
    ): List<IntArray> {
        val durationMs = (endMs - startMs).coerceAtLeast(200)
        val frameCount = ((durationMs / 1000.0) * SAMPLE_FPS).roundToInt().coerceIn(2, 90)
        val frames = ArrayList<IntArray>(frameCount)
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            var last: IntArray? = null
            for (i in 0 until frameCount) {
                val timeUs = (startMs + i * 1000L / SAMPLE_FPS) * 1000
                val bitmap = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST,
                )
                val pixels = bitmap?.let { toSquare(it) } ?: last
                    ?: throw IllegalStateException("No frame at ${timeUs / 1000} ms")
                last = pixels
                frames.add(pixels)
                onProgress(ExportProgress("Sampling frames", i + 1, frameCount))
            }
        } finally {
            retriever.release()
        }
        return frames
    }

    private fun resample(frames: List<IntArray>, durationMs: Long, fps: Int): List<IntArray> {
        val target = max(2, ((durationMs / 1000f) * fps).roundToInt())
        if (target >= frames.size) return frames
        if (target <= 1) return listOf(frames.first())
        return (0 until target).map { i ->
            frames[((i.toFloat() / (target - 1)) * (frames.size - 1)).roundToInt()]
        }
    }

    /** Centre-crop to 1:1 and scale to 128x128. */
    private fun toSquare(source: Bitmap): IntArray {
        val side = min(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, left, top, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, SIZE, SIZE, true)
        val pixels = IntArray(SIZE * SIZE)
        scaled.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        if (cropped !== scaled) cropped.recycle()
        scaled.recycle()
        return pixels
    }
}
