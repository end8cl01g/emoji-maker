package com.emojimaker

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emojimaker.ui.EM
import com.emojimaker.ui.EmojiMakerTheme
import com.emojimaker.ui.ScreenOverlays
import kotlinx.coroutines.delay

const val DESIGN_W = 768
const val DESIGN_H = 1376

@Composable
fun EmojiMakerApp() {
    EmojiMakerTheme {
        val state = remember { AppState() }
        val context = LocalContext.current

        LaunchedEffect(state.openEditor) {
            if (state.openEditor) {
                state.openEditor = false
                context.startActivity(Intent(context, com.emojimaker.editor.EditorActivity::class.java))
            }
        }

        BackHandler(enabled = state.screen != Screen.Trim) {
            state.go(Screen.Trim)
        }

        BoxWithConstraints(Modifier.fillMaxSize().background(EM.Bg)) {
            val scale = constraints.maxWidth.toFloat() / DESIGN_W
            CompositionLocalProvider(
                LocalDensity provides Density(density = scale, fontScale = 1f),
            ) {
                Box(Modifier.width(DESIGN_W.dp).height(DESIGN_H.dp)) {
                    Image(
                        painter = painterResource(state.screen.image),
                        contentDescription = state.screen.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                    state.screen.hotspots(state).forEach { spot ->
                        Box(
                            Modifier
                                .offset(spot.x.dp, spot.y.dp)
                                .size(spot.w.dp, spot.h.dp)
                                .semantics { contentDescription = spot.label }
                                .clickable { spot.onClick() },
                        )
                    }
                    ScreenOverlays(state)
                }
            }
        }

        if (state.settingsOpen) {
            AlertDialog(
                onDismissRequest = { state.settingsOpen = false },
                confirmButton = {
                    TextButton(onClick = { state.settingsOpen = false }) { Text("Done") }
                },
                title = { Text("Settings") },
                text = {
                    Text(
                        "EmojiMaker demo build.\n" +
                            "The six screens are the original designs shown 1:1 with " +
                            "transparent hit areas; no video is decoded, cut or uploaded.",
                    )
                },
            )
        }

        state.status?.let { message ->
            LaunchedEffect(message) {
                delay(1800)
                state.status = null
            }
            Box(Modifier.fillMaxSize().padding(bottom = 90.dp), contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier
                        .background(Color(0xEE2B2D31), RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(message, color = EM.TextPrimary, fontSize = 14.sp)
                }
            }
        }
    }
}
