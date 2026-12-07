package com.emojimaker.editor

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.emojimaker.ui.EmojiMakerTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual smoke test for the real editor shell (empty state). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-mdpi")
class EditorScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyState() {
        composeRule.setContent {
            EmojiMakerTheme {
                EditorScreen(initialUri = null)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(
            "editor_empty.png",
            roborazziOptions = RoborazziOptions(),
        )
    }
}
