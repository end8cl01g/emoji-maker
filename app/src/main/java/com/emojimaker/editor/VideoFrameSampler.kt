package com.emojimaker.editor

import android.content.Context
import android.media.Image
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlin.math.min

/**
 * Sequential frame sampler: one MediaExtractor pass + one MediaCodec session,
 * converting the YUV planes straight into 128x128 ARGB frames.
 *
 * This replaces MediaMetadataRetriever, which decodes and seeks for every
 * sampled frame (~0.5 s/frame on the test device). Sequential decoding is
 * bounded by the clip length, not the number of samples.
 */
object VideoFrameSampler {

    class Result(val frames: List<IntArray>, val fps: Int)

    fun sample(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        targetFps: Int,
        targetSize: Int = 128,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Result {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("video/") == true
            } ?: throw IllegalStateException("No video track in this file")

            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: throw IllegalStateException("Track has no MIME type")
            val rotation = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                format.getInteger(MediaFormat.KEY_ROTATION)
            } else {
                0
            }

            val startUs = startMs * 1000
            val endUs = endMs * 1000
            val durationUs = (endMs - startMs).coerceAtLeast(200) * 1000
            val frameCount = ((durationUs / 1_000_000.0) * targetFps)
                .toInt().coerceIn(2, 120)
            val targets = LongArray(frameCount) { startUs + it * 1_000_000L / targetFps }

            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val frames = ArrayList<IntArray>(frameCount)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var targetIndex = 0
            var idle = 0

            while (targetIndex < frameCount && idle < 400) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(10_000)
                    if (inputIndex >= 0) {
                        val buffer = codec.getInputBuffer(inputIndex)!!
                        val size = extractor.readSampleData(buffer, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(
                                inputIndex,
                                0,
                                0,
                                0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputDone = true
                        } else {
                            val pts = extractor.sampleTime
                            codec.queueInputBuffer(inputIndex, 0, size, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(info, 10_000)
                if (outputIndex >= 0) {
                    idle = 0
                    val ended = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    if (info.size > 0 && info.presentationTimeUs <= endUs) {
                        val image = codec.getOutputImage(outputIndex)
                        if (image != null) {
                            val pixels = try {
                                yuvToSquare(image, rotation, targetSize)
                            } finally {
                                image.close()
                            }
                            while (targetIndex < frameCount &&
                                targets[targetIndex] <= info.presentationTimeUs
                            ) {
                                frames.add(pixels)
                                targetIndex++
                                onProgress(targetIndex, frameCount)
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (ended) break
                } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    // Planar (19/21) and flexible (0x7F420888) YUV are all fine:
                    // getOutputImage exposes planes + strides for each of them.
                } else {
                    idle++
                }
            }

            // Fill any tail with the last decoded frame.
            while (frames.size < frameCount && frames.isNotEmpty()) {
                frames.add(frames.last())
                targetIndex++
                onProgress(targetIndex, frameCount)
            }
            if (frames.isEmpty()) {
                throw IllegalStateException("Decoder produced no frames")
            }
            Result(frames, targetFps)
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {
            }
            try {
                codec?.release()
            } catch (_: Exception) {
            }
            extractor.release()
        }
    }

    /**
     * Converts one YUV_420_888 image into a centre-cropped, square 128x128
     * ARGB array, applying the video rotation on the fly.
     *
     * Rotation mapping (metadata = clockwise rotation of the source for display):
     *   90: display(dx,dy) -> source(dy, h-1-dx)
     *  270: display(dx,dy) -> source(w-1-dy, dx)
     */
    internal fun yuvToSquare(image: Image, rotation: Int, target: Int): IntArray {
        val width = image.width
        val height = image.height
        val swap = rotation % 180 != 0
        val displayWidth = if (swap) height else width
        val displayHeight = if (swap) width else height
        val side = min(displayWidth, displayHeight)
        val offsetX = (displayWidth - side) / 2
        val offsetY = (displayHeight - side) / 2

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        val out = IntArray(target * target)
        val step = side.toFloat() / target
        for (oy in 0 until target) {
            val dy = (offsetY + (oy + 0.5f) * step).toInt().coerceIn(0, displayHeight - 1)
            for (ox in 0 until target) {
                val dx = (offsetX + (ox + 0.5f) * step).toInt().coerceIn(0, displayWidth - 1)
                val sx: Int
                val sy: Int
                when (rotation) {
                    90 -> {
                        sx = dy
                        sy = height - 1 - dx
                    }
                    180 -> {
                        sx = width - 1 - dx
                        sy = height - 1 - dy
                    }
                    270 -> {
                        sx = width - 1 - dy
                        sy = dx
                    }
                    else -> {
                        sx = dx
                        sy = dy
                    }
                }
                val cx = sx.coerceIn(0, width - 1)
                val cy = sy.coerceIn(0, height - 1)

                val y = yBuffer.get(cy * yPlane.rowStride + cx * yPlane.pixelStride).toInt() and 0xFF
                val u = uBuffer.get(
                    (cy / 2) * uPlane.rowStride + (cx / 2) * uPlane.pixelStride,
                ).toInt() and 0xFF
                val v = vBuffer.get(
                    (cy / 2) * vPlane.rowStride + (cx / 2) * vPlane.pixelStride,
                ).toInt() and 0xFF

                val c = (y - 16).coerceAtLeast(0)
                val d = u - 128
                val e = v - 128
                val r = ((298 * c + 409 * e + 128) shr 8).coerceIn(0, 255)
                val g = ((298 * c - 100 * d - 208 * e + 128) shr 8).coerceIn(0, 255)
                val b = ((298 * c + 516 * d + 128) shr 8).coerceIn(0, 255)
                out[oy * target + ox] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }
}
