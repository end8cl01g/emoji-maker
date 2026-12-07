package com.emojimaker

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The six mockups are rendered 1:1 (768x1376 window, density 1), so the goldens
 * are pixel-comparable with the original JPEGs. Navigation is exercised through
 * the transparent hotspots.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w768dp-h1376dp-mdpi")
class ScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun start() {
        composeRule.setContent { EmojiMakerApp() }
        composeRule.waitForIdle()
    }

    private fun tap(label: String) {
        composeRule.onNodeWithContentDescription(label).performClick()
        composeRule.waitForIdle()
    }

    private fun capture(name: String) {
        composeRule.onRoot().captureRoboImage("$name.png", roborazziOptions = RoborazziOptions())
    }

    @Test
    fun trim() {
        start()
        capture("trim")
    }

    @Test
    fun picker() {
        start()
        tap("Select Video")
        capture("picker")
    }

    @Test
    fun background() {
        start()
        tap("BG Remove tool")
        capture("background")
    }

    @Test
    fun size() {
        start()
        tap("Convert GIF")
        capture("size")
    }

    @Test
    fun clips() {
        start()
        tap("Speed tool")
        capture("clips")
    }

    @Test
    fun chat() {
        start()
        tap("Convert GIF")
        tap("Upload to Discord")
        capture("chat")
    }
}
