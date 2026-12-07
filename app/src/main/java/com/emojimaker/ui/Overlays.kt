package com.emojimaker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emojimaker.AppState
import com.emojimaker.Screen

/**
 * The screens are pictures, so the controls on them are redrawn here on top of
 * the baked-in artwork. Everything is positioned in the same 768x1376 space as
 * the image; the cover boxes hide the painted widget before the live one is
 * drawn, so a tap actually moves the highlight/knob/switch.
 */
@Composable
fun BoxScope.ScreenOverlays(state: AppState) {
    when (state.screen) {
        Screen.Trim -> TrimOverlay(state)
        Screen.Picker -> PickerOverlay(state)
        Screen.Background -> BackgroundOverlay(state)
        Screen.Size -> SizeOverlay(state)
        Screen.Clips -> ClipsOverlay(state)
        Screen.Chat -> ChatOverlay(state)
    }
}

private val overlayColor = Color(0xFF27282C)
private val secondary = Color(0xFFB5BAC1)
private val outline = Color(0xFF4E5058)
private val yellow = Color(0xFFF6C445)
private val valuePill = Color(0xFF3F4147)

private val swatches = listOf(
    Color(0xFFE5484D), Color(0xFFF5A623), Color(0xFFF5D90A), Color(0xFFA8D24C),
    Color(0xFF3BA55D), Color(0xFF3BC5E8), Color(0xFF5865F2), Color(0xFF9B59B6),
    Color(0xFFFFFFFF), Color(0xFF000000),
)

@Composable
private fun BoxScope.Cover(x: Int, y: Int, w: Int, h: Int, color: Color = overlayColor) {
    Box(
        Modifier
            .offset(x.dp, y.dp)
            .size(w.dp, h.dp)
            .background(color),
    )
}

@Composable
private fun OverlayText(
    text: String,
    x: Int,
    y: Int,
    size: Int,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Medium,
    width: Int? = null,
) {
    Text(
        text = text,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        maxLines = 1,
        modifier = Modifier
            .offset(x.dp, y.dp)
            .then(if (width != null) Modifier.width(width.dp) else Modifier),
    )
}

// ------------------------------------------------------------------- picker

@Composable
private fun BoxScope.PickerOverlay(state: AppState) {
    val labels = listOf("All Videos", "Screen Rec", "Downloads", "Favorites")
    val widths = listOf(168, 196, 188, 151)
    val xs = listOf(32, 210, 420, 617)
    Cover(20, 650, 740, 86, EM.Bg)
    labels.forEachIndexed { index, label ->
        val active = state.filter == index
        Box(
            modifier = Modifier
                .offset(xs[index].dp, 660.dp)
                .size(widths[index].dp, 64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(if (active) EM.Accent else Color.Transparent)
                .then(
                    if (active) Modifier
                    else Modifier.border(2.dp, outline, RoundedCornerShape(32.dp))
                )
                .testTag("filter_$index")
                .clickable { state.filter = index },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (active) Color.White else secondary,
                fontSize = 27.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }

    // live selection ring + check badge
    val cells = listOf(
        intArrayOf(29, 758, 348, 189),
        intArrayOf(393, 758, 346, 189),
        intArrayOf(29, 965, 348, 190),
        intArrayOf(393, 965, 346, 190),
    )
    val cell = cells[state.selectedClip.coerceIn(0, cells.size - 1)]
    Box(
        Modifier
            .offset(cell[0].dp, cell[1].dp)
            .size(cell[2].dp, cell[3].dp)
            .border(8.dp, EM.Accent, RoundedCornerShape(18.dp)),
    )
    Box(
        Modifier
            .offset((cell[0] + cell[2] - 58).dp, (cell[1] + 16).dp)
            .size(42.dp)
            .clip(CircleShape)
            .background(EM.Accent),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            val p = Path().apply {
                moveTo(0f, size.height * 0.55f)
                lineTo(size.width * 0.4f, size.height * 0.92f)
                lineTo(size.width, size.height * 0.12f)
            }
            drawPath(
                p,
                Color(0xFF1E1F22),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                ),
            )
        }
    }
}

// --------------------------------------------------------------------- size

@Composable
private fun BoxScope.SizeOverlay(state: AppState) {
    // frame rate
    Cover(54, 940, 664, 78)
    Row(
        Modifier
            .offset(62.dp, 948.dp)
            .size(648.dp, 62.dp)
            .clip(RoundedCornerShape(31.dp))
            .border(2.dp, outline, RoundedCornerShape(31.dp))
            .padding(2.dp),
    ) {
        val options = listOf(12, 15, 24)
        val widths = listOf(216, 208, 222)
        options.forEachIndexed { index, fps ->
            val active = state.fps == fps
            Box(
                Modifier
                    .width(widths[index].dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(29.dp))
                    .background(if (active) EM.Accent else Color.Transparent)
                    .testTag("fps_$fps")
                    .clickable { state.fps = fps },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$fps FPS",
                    color = if (active) Color.White else secondary,
                    fontSize = 27.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }

    // target server label cycles
    val servers = listOf("Gaming Guild Server", "Meme Lords", "Art Corner")
    Cover(126, 1086, 520, 48)
    Box(
        Modifier
            .offset(126.dp, 1086.dp)
            .size(520.dp, 48.dp)
            .testTag("server_cycle")
            .clickable { state.server = (state.server + 1) % servers.size },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            servers[state.server],
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

// -------------------------------------------------------------------- clips

@Composable
private fun BoxScope.ClipsOverlay(state: AppState) {
    // speed label + slider
    Cover(56, 1000, 236, 44)
    OverlayText(
        "Speed: ${"%.1f".format(state.speed)}x",
        x = 62,
        y = 1006,
        size = 30,
        color = secondary,
    )
    Cover(300, 988, 400, 70)
    Box(
        Modifier
            .offset(306.dp, 1004.dp)
            .size(380.dp, 40.dp)
            .pointerInput(Unit) {
                detectTapGestures { position ->
                    state.speed = 0.5f + (position.x / size.width) * 2f
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    state.speed = 0.5f + (change.position.x / size.width) * 2f
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2
            val knobR = 13.dp.toPx()
            val stroke = 4.dp.toPx()
            val startX = 12.dp.toPx()
            val endX = size.width - 12.dp.toPx()
            val fraction = ((state.speed - 0.5f) / 2f).coerceIn(0f, 1f)
            val x = startX + (endX - startX) * fraction
            drawLine(outline, Offset(startX, cy), Offset(endX, cy), stroke, cap = StrokeCap.Round)
            drawLine(yellow, Offset(startX, cy), Offset(x, cy), stroke, cap = StrokeCap.Round)
            drawCircle(yellow, knobR, Offset(x, cy))
        }
    }

    // drop every 2nd frame
    Cover(596, 1056, 120, 88)
    Box(
        Modifier
            .offset(610.dp, 1072.dp)
            .size(90.dp, 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (state.dropFrames) EM.Accent else outline)
            .testTag("drop_switch")
            .clickable { state.dropFrames = !state.dropFrames },
        contentAlignment = if (state.dropFrames) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(horizontal = 6.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

// --------------------------------------------------------------- background

@Composable
private fun BoxScope.BackgroundOverlay(state: AppState) {
    // chroma tolerance row
    Cover(50, 870, 300, 46)
    OverlayText("Chroma Key Tolerance", x = 62, y = 876, size = 26, color = secondary)
    Cover(330, 870, 286, 46)
    Slider(state.chroma / 100f, 340, 874, 266) { state.chroma = (it * 100f).toInt().toFloat() }
    Cover(628, 866, 92, 54)
    ValuePill("${state.chroma.toInt()}%", 634, 870, 80, 44)

    // outline row
    Cover(50, 932, 300, 46)
    OverlayText("White Outline: ${state.outline}px", x = 62, y = 938, size = 26, color = secondary)
    Cover(330, 932, 286, 46)
    Slider((state.outline - 1) / 20f, 340, 936, 266) {
        state.outline = (it * 20f).toInt().coerceIn(1, 21)
    }
    Cover(628, 928, 92, 54)
    ValuePill("${state.outline}px", 634, 932, 80, 44)

    // colour swatches
    Cover(50, 975, 680, 72)
    swatches.forEachIndexed { index, color ->
        val x = 60 + index * 67
        Box(
            Modifier
                .offset(x.dp, 985.dp)
                .size(47.dp, 47.dp)
                .clip(CircleShape)
                .background(color)
                .testTag("swatch_$index")
                .clickable { state.swatch = index },
        ) {
            if (state.swatch == index) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(3.dp, Color.White, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.Slider(
    value: Float,
    x: Int,
    y: Int,
    width: Int,
    onChange: (Float) -> Unit,
) {
    Box(
        Modifier
            .offset(x.dp, y.dp)
            .size(width.dp, 38.dp)
            .pointerInput(Unit) {
                detectTapGestures { position -> onChange((position.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2
            val knobR = 12.dp.toPx()
            val stroke = 4.dp.toPx()
            val startX = knobR
            val endX = size.width - knobR
            val knobX = startX + (endX - startX) * value.coerceIn(0f, 1f)
            drawLine(outline, Offset(startX, cy), Offset(endX, cy), stroke, cap = StrokeCap.Round)
            drawLine(EM.Accent, Offset(startX, cy), Offset(knobX, cy), stroke, cap = StrokeCap.Round)
            drawCircle(EM.Accent, knobR, Offset(knobX, cy))
        }
    }
}

@Composable
private fun BoxScope.ValuePill(text: String, x: Int, y: Int, w: Int, h: Int) {
    Box(
        Modifier
            .offset(x.dp, y.dp)
            .size(w.dp, h.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(valuePill),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = secondary, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
    }
}

// --------------------------------------------------------------------- trim

@Composable
private fun BoxScope.TrimOverlay(state: AppState) {
    Cover(56, 884, 68, 66)
    Box(
        Modifier
            .offset(66.dp, 894.dp)
            .size(48.dp, 48.dp)
            .testTag("play_toggle")
            .clickable { state.playing = !state.playing },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(34.dp)) {
            if (state.playing) {
                val barW = size.width * 0.24f
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(size.width * 0.16f, size.height * 0.08f),
                    size = androidx.compose.ui.geometry.Size(barW, size.height * 0.84f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(size.width * 0.6f, size.height * 0.08f),
                    size = androidx.compose.ui.geometry.Size(barW, size.height * 0.84f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                )
            } else {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(0f, size.height)
                    lineTo(size.width * 0.88f, size.height / 2)
                    close()
                }
                drawPath(path, Color.White)
            }
        }
    }
}

// --------------------------------------------------------------------- chat

@Composable
private fun BoxScope.ChatOverlay(state: AppState) {
    // loop mode: repaint both pills so the active one is obvious
    Cover(20, 1192, 740, 112, EM.Bg)
    LoopButton(
        x = 31, y = 1200, w = 324, h = 97,
        text = "Ping-Pong", active = state.loopMode == 0, pingPong = true,
    ) { state.loopMode = 0 }
    LoopButton(
        x = 403, y = 1200, w = 333, h = 97,
        text = "Normal Loop", active = state.loopMode == 1, pingPong = false,
    ) { state.loopMode = 1 }

    Cover(600, 860, 112, 82)
    Box(
        Modifier
            .offset(610.dp, 876.dp)
            .size(90.dp, 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (state.lightChat) EM.Accent else outline)
            .testTag("chat_switch")
            .clickable { state.lightChat = !state.lightChat },
        contentAlignment = if (state.lightChat) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(horizontal = 6.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun BoxScope.LoopButton(
    x: Int,
    y: Int,
    w: Int,
    h: Int,
    text: String,
    active: Boolean,
    pingPong: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .offset(x.dp, y.dp)
            .size(w.dp, h.dp)
            .clip(RoundedCornerShape(48.5.dp))
            .background(if (active) EM.Accent else Color(0xFF343A48))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(32.dp)) {
            val stroke = 3.dp.toPx()
            val c = Color.White
            if (pingPong) {
                drawLine(c, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width * 0.7f, size.height * 0.05f), Offset(size.width, size.height * 0.3f), stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.7f), stroke, cap = StrokeCap.Round)
                drawLine(c, Offset(size.width * 0.3f, size.height * 0.95f), Offset(0f, size.height * 0.7f), stroke, cap = StrokeCap.Round)
            } else {
                drawArc(
                    c,
                    startAngle = 40f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.08f, size.height * 0.08f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.84f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round),
                )
                drawLine(c, Offset(size.width * 0.78f, 0f), Offset(size.width * 0.92f, size.height * 0.22f), stroke, cap = StrokeCap.Round)
            }
        }
        Box(Modifier.size(14.dp))
        Text(text, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
    }
}
