package com.emojimaker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Discord flavoured palette used by the mockups (toast / dialog chrome). */
object EM {
    val Bg = Color(0xFF1E1F22)
    val Surface = Color(0xFF27282C)
    val Accent = Color(0xFF5865F2)
    val TextPrimary = Color(0xFFF2F3F5)
}

@Composable
fun EmojiMakerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = EM.Accent,
            background = EM.Bg,
            surface = EM.Surface,
            onPrimary = Color.White,
            onBackground = EM.TextPrimary,
            onSurface = EM.TextPrimary,
        ),
        typography = Typography(),
        content = content,
    )
}
