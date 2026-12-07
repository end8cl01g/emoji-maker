package com.emojimaker.editor

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeomSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import android.widget.VideoView
import com.emojimaker.ui.EM
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToLong

/**
 * M1 editor: pick a video, choose a clip, export a 128x128 GIF under 256 KiB,
 * then save/share it. The visual language follows the design mockups.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(initialUri: Uri? = null, initialCutout: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var videoUri by remember { mutableStateOf<Uri?>(initialUri) }
    var info by remember { mutableStateOf<VideoInfo?>(null) }
    var startMs by remember { mutableStateOf(0L) }
    var endMs by remember { mutableStateOf(0L) }
    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<ExportProgress?>(null) }
    var result by remember { mutableStateOf<ExportResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedUri by remember { mutableStateOf<Uri?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    var cutoutEnabled by remember { mutableStateOf(initialCutout) }
    var tolerance by remember { mutableStateOf(40) }
    var outline by remember { mutableStateOf(3) }
    var preset by remember { mutableStateOf(0) } // 0 = auto corners
    var removeBlack by remember { mutableStateOf(false) }
    var removePieces by remember { mutableStateOf(false) }
    var outputFormat by remember { mutableStateOf(OutputFormat.WEBP) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewKey by remember { mutableStateOf<Int?>(null) }
    var previewRemoved by remember { mutableStateOf<Int?>(null) }
    val presets = listOf(
        0 to ("Auto" to 0x888888),
        1 to ("Green" to 0x00B140),
        2 to ("Blue" to 0x0047BB),
        3 to ("White" to 0xFFFFFF),
        4 to ("Black" to 0x000000),
    )

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // the grant lasts for the activity; fine for M1
            }
            videoUri = uri
            result = null
            savedUri = null
            error = null
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { GifExporter.readInfo(context, uri) }
                info = loaded
                if (loaded != null) {
                    startMs = 0
                    endMs = loaded.durationMs.coerceAtMost(3000)
                }
            }
        }
    }

    LaunchedEffect(initialUri) {
        if (initialUri != null) {
            val loaded = withContext(Dispatchers.IO) { GifExporter.readInfo(context, initialUri) }
            info = loaded
            if (loaded != null) {
                startMs = 0
                endMs = loaded.durationMs.coerceAtMost(3000)
            }
        }
    }

    LaunchedEffect(
        videoUri, startMs, cutoutEnabled, preset, tolerance, outline, removeBlack, removePieces,
    ) {
        val uri = videoUri ?: return@LaunchedEffect
        val frame = withContext(Dispatchers.Default) {
            GifExporter.previewFrame(context, uri, startMs)
        } ?: return@LaunchedEffect
        var out = frame
        if (cutoutEnabled) {
            val key = if (presets[preset].second.second == 0) {
                Cutout.detectKey(frame, GifExporter.SIZE)
            } else {
                presets[preset].second.second
            }
            previewKey = key
            out = Cutout.apply(
                frame,
                GifExporter.SIZE,
                Cutout.Config(
                    key,
                    tolerance,
                    outline,
                    extraKeys = if (removeBlack) listOf(0x000000) else emptyList(),
                    minPiecePercent = if (removePieces) 1 else 0,
                ),
            )
            previewRemoved = out.count { (it ushr 24) == 0 } * 100 / (GifExporter.SIZE * GifExporter.SIZE)
        } else {
            previewKey = null
            previewRemoved = null
        }
        previewBitmap = android.graphics.Bitmap
            .createBitmap(out, GifExporter.SIZE, GifExporter.SIZE, android.graphics.Bitmap.Config.ARGB_8888)
            .asImageBitmap()
    }

    DisposableEffect(Unit) {
        onDispose { job?.cancel() }
    }

    fun startExport() {
        val uri = videoUri ?: return
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "emoji_${System.currentTimeMillis()}.${outputFormat.extension}")
        exporting = true
        result = null
        error = null
        savedUri = null
        job = scope.launch {
            try {
                val config = if (cutoutEnabled) {
                    Cutout.Config(
                        keyColor = presets[preset].second.second,
                        tolerance = tolerance,
                        outlinePx = outline,
                    )
                } else {
                    null
                }
                val exported = GifExporter.export(
                    context,
                    uri,
                    startMs,
                    endMs,
                    file,
                    config,
                    outputFormat,
                ) { update ->
                    mainHandler.post { progress = update }
                }
                result = exported
            } catch (cancelled: CancellationException) {
                error = "Export cancelled"
            } catch (failure: Throwable) {
                error = failure.message ?: "Export failed"
            } finally {
                exporting = false
                progress = null
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(result) {
        if (result != null) scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(EM.Bg)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Trim & Convert", color = EM.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    "128×128 GIF · under 256 KB · no upload",
                    color = Color(0xFFB5BAC1),
                    fontSize = 13.sp,
                )
            }
            TextButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                    )
                },
            ) { Text(if (videoUri == null) "Select video" else "Change") }
        }

        Spacer(Modifier.height(14.dp))

        if (videoUri == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = EM.Surface),
                modifier = Modifier.fillMaxWidth().height(420.dp),
            ) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Pick a video to start", color = EM.TextPrimary, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Nothing is uploaded. The GIF is saved to your gallery and shared by you.",
                        color = Color(0xFFB5BAC1),
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EM.Accent),
                    ) { Text("Select video") }
                }
            }
            return@Column
        }

        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { player ->
                            player.isLooping = true
                            seekTo(startMs.toInt())
                            start()
                        }
                    }
                },
                update = { view ->
                    val current = view.tag as? String
                    if (current != videoUri.toString()) {
                        view.tag = videoUri.toString()
                        view.setVideoURI(videoUri)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                "1:1 centre-cropped on export",
                color = Color(0xCCFFFFFF),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
                    .background(Color(0x99000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(10.dp))
        val duration = info?.durationMs ?: 0L
        Text(
            "Clip ${format(startMs)} – ${format(endMs)}  ·  ${"%.1f".format((endMs - startMs) / 1000f)}s",
            color = EM.TextPrimary,
            fontSize = 15.sp,
        )
        RangeSlider(
            value = startMs.toFloat()..endMs.toFloat(),
            onValueChange = { range ->
                var start = range.start.roundToLong().coerceAtLeast(0)
                var end = range.endInclusive.roundToLong().coerceAtMost(duration)
                if (end - start > 3000) {
                    if (start != startMs) start = (end - 3000).coerceAtLeast(0)
                    else end = (start + 3000).coerceAtMost(duration)
                }
                if (end - start >= 300) {
                    startMs = start
                    endMs = end
                }
            },
            valueRange = 0f..(duration.coerceAtLeast(1)).toFloat(),
            enabled = !exporting,
        )

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(OutputFormat.WEBP, OutputFormat.GIF).forEach { option ->
                val active = outputFormat == option
                Text(
                    option.name,
                    color = if (active) Color.White else Color(0xFFB5BAC1),
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) EM.Accent else Color(0xFF2B2D31))
                        .clickable { outputFormat = option }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { startExport() },
                enabled = !exporting && endMs - startMs >= 300,
                colors = ButtonDefaults.buttonColors(containerColor = EM.Accent),
                modifier = Modifier.height(46.dp),
            ) {
                if (exporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(if (exporting) "Converting…" else "Convert GIF")
            }
            Spacer(Modifier.width(10.dp))
            if (exporting) {
                OutlinedButton(onClick = { job?.cancel() }) { Text("Cancel") }
            }
        }

        if (exporting) {
            Spacer(Modifier.height(12.dp))
            val p = progress
            LinearProgressIndicator(
                progress = {
                    if (p == null || p.total == 0) 0f else p.done / p.total.toFloat()
                },
                modifier = Modifier.fillMaxWidth(),
                color = EM.Accent,
                trackColor = EM.Surface,
            )
            Spacer(Modifier.height(6.dp))
            Text(p?.step ?: "Preparing…", color = Color(0xFFB5BAC1), fontSize = 12.sp)
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Color(0xFFFF8A80), fontSize = 13.sp)
        }

        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = EM.Surface)) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Remove background", color = EM.TextPrimary, fontSize = 15.sp)
                        Text(
                            "Chroma key + white sticker outline · applied on export",
                            color = Color(0xFF949BA4),
                            fontSize = 11.sp,
                        )
                    }
                    Switch(checked = cutoutEnabled, onCheckedChange = { cutoutEnabled = it })
                }
                if (cutoutEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CheckerBox(previewBitmap, Modifier.size(110.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (previewRemoved == null) "Preview" else "Background removed ${previewRemoved}%",
                                color = EM.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            previewKey?.let { key ->
                                Text(
                                    "key #%06X".format(key),
                                    color = Color(0xFF949BA4),
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                if ((previewRemoved ?: 0) < 10) {
                                    "Little removed — try White/Black or raise tolerance"
                                } else {
                                    "Preview applies on export"
                                },
                                color = if ((previewRemoved ?: 0) < 10) Color(0xFFFFB74D) else Color(0xFF949BA4),
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presets.forEach { (index, value) ->
                            val (label, color) = value
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (preset == index) Color(0xFF3A3D45) else Color.Transparent,
                                    )
                                    .border(
                                        if (preset == index) 1.dp else 0.dp,
                                        if (preset == index) Color(0xFF8B5CF6) else Color.Transparent,
                                        RoundedCornerShape(20.dp),
                                    )
                                    .clickable { preset = index }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF000000.toInt() or color)),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    label,
                                    color = if (preset == index) Color.White else Color(0xFFB5BAC1),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Also remove black bars",
                            color = Color(0xFFB5BAC1),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = removeBlack, onCheckedChange = { removeBlack = it })
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Remove small pieces",
                            color = Color(0xFFB5BAC1),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = removePieces, onCheckedChange = { removePieces = it })
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("Tolerance $tolerance", color = Color(0xFFB5BAC1), fontSize = 12.sp)
                    Slider(
                        value = tolerance / 120f,
                        onValueChange = { tolerance = (it * 120).toInt() },
                    )
                    Text("White outline ${outline}px", color = Color(0xFFB5BAC1), fontSize = 12.sp)
                    Slider(
                        value = outline / 6f,
                        onValueChange = { outline = (it * 6f).toInt().coerceIn(0, 6) },
                    )
                }
            }
        }

        result?.let { exported ->
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = EM.Surface)) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val bitmap = remember(exported.file) {
                            android.graphics.BitmapFactory.decodeFile(exported.file.absolutePath)?.asImageBitmap()
                        }
                        Box(
                            Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val tile = size.width / 8f
                                var row = 0
                                var y = 0f
                                while (y < size.height) {
                                    var col = 0
                                    var x = 0f
                                    while (x < size.width) {
                                        drawRect(
                                            if ((row + col) % 2 == 0) Color(0xFF3F4247) else Color(0xFF2B2D31),
                                            Offset(x, y),
                                            GeomSize(tile, tile),
                                        )
                                        x += tile
                                        col++
                                    }
                                    y += tile
                                    row++
                                }
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Exported GIF preview",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "${exported.bytes / 1024} KB · 128×128 · ${exported.fps} fps" +
                                    " · ${exported.frames} frames" +
                                    if (exported.transparent) " · transparent" else "",
                                color = EM.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "sample ${"%.1f".format(exported.samplingMs / 1000f)} s" +
                                    " · total ${"%.1f".format(exported.elapsedMs / 1000f)} s",
                                color = Color(0xFF949BA4),
                                fontSize = 12.sp,
                            )
                            exported.keyColor?.let { key ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF000000.toInt() or key)),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "key #%06X".format(key),
                                        color = Color(0xFF949BA4),
                                        fontSize = 11.sp,
                                    )
                                    exported.removedPercent?.let { pct ->
                                        Text(
                                            " · removed $pct%",
                                            color = Color(0xFF949BA4),
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (!exported.fitsBudget) {
                        Text(
                            "Still over 256 KB — shorten the clip for Discord.",
                            color = Color(0xFFFFB74D),
                            fontSize = 12.sp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Button(
                            onClick = {
                                try {
                                    savedUri = GifSaver.saveToGallery(
                                        context,
                                        exported.file,
                                        "emoji_${System.currentTimeMillis()}.${exported.format.extension}",
                                        exported.format.mime,
                                    )
                                } catch (failure: Throwable) {
                                    error = failure.message ?: "Could not save"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EM.Accent),
                        ) { Text(if (savedUri == null) "Save to gallery" else "Saved") }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = {
                                GifSaver.share(context, exported.file, exported.format.mime)
                            },
                        ) {
                            Text("Share")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Frames are sampled with the system decoder; longer clips are limited to 3 s to stay small.",
            color = Color(0xFF949BA4),
            fontSize = 11.sp,
        )
    }
}

private fun format(ms: Long): String {
    val totalSeconds = ms / 1000.0
    return String.format(Locale.US, "%.1fs", totalSeconds)
}

@Composable
private fun CheckerBox(bitmap: ImageBitmap?, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val tile = size.width / 8f
            var row = 0
            var y = 0f
            while (y < size.height) {
                var col = 0
                var x = 0f
                while (x < size.width) {
                    drawRect(
                        if ((row + col) % 2 == 0) Color(0xFF3F4247) else Color(0xFF2B2D31),
                        Offset(x, y),
                        GeomSize(tile, tile),
                    )
                    x += tile
                    col++
                }
                y += tile
                row++
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
