package com.emojimaker.editor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier
import com.emojimaker.ui.EM
import com.emojimaker.ui.EmojiMakerTheme

/** Real editing flow (M1). Opened from the design's "Select Video". */
class EditorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            EmojiMakerTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(EM.Bg)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    EditorScreen(
                        initialUri = intent?.data,
                        initialCutout = intent?.getBooleanExtra("cutout", false) ?: false,
                    )
                }
            }
        }
    }
}
