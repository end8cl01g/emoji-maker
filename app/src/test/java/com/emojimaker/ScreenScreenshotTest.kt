package com.emojimaker

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
        tap("1:1 Crop tool")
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
    fun pickerFilter() {
        start()
        tap("1:1 Crop tool")
        composeRule.onNodeWithTag("filter_2").performClick()
        composeRule.waitForIdle()
        capture("picker_filter_downloads")
    }

    @Test
    fun sizeFps24() {
        start()
        tap("Convert GIF")
        composeRule.onNodeWithTag("fps_24").performClick()
        composeRule.waitForIdle()
        capture("size_fps24")
    }

    @Test
    fun clipsNoDrop() {
        start()
        tap("Speed tool")
        composeRule.onNodeWithTag("drop_switch").performClick()
        composeRule.waitForIdle()
        capture("clips_no_drop")
    }

    @Test
    fun chatToggleOn() {
        start()
        tap("Convert GIF")
        tap("Preview in Chat")
        composeRule.onNodeWithTag("chat_switch").performClick()
        composeRule.waitForIdle()
        capture("chat_toggle_on")
    }

    @Test
    fun pickerSecondClip() {
        start()
        tap("1:1 Crop tool")
        tap("Clip 0:04")
        capture("picker_second_clip")
    }

    @Test
    fun chatPingPong() {
        start()
        tap("Convert GIF")
        tap("Preview in Chat")
        tap("Ping-Pong")
        capture("chat_pingpong")
    }

    @Test
    fun chat() {
        start()
        tap("Convert GIF")
        tap("Preview in Chat")
        capture("chat")
    }
}
