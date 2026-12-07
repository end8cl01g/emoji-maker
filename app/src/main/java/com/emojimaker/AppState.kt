package com.emojimaker

import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * One screen of the prototype. Every screen is the original design mockup
 * rendered 1:1; the only thing the app adds on top is a set of transparent
 * interaction hotspots (see [hotspots]).
 */
enum class Screen(@DrawableRes val image: Int) {
    Trim(R.drawable.screen_trim),
    Picker(R.drawable.screen_picker),
    Background(R.drawable.screen_background),
    Size(R.drawable.screen_size),
    Clips(R.drawable.screen_clips),
    Chat(R.drawable.screen_chat),
}

/**
 * Prototype state: which mockup is visible, whether the settings dialog is open
 * and the transient feedback message of the last dummy action.
 */
class AppState {
    var screen by mutableStateOf(Screen.Trim)
    var settingsOpen by mutableStateOf(false)
    var lightChat by mutableStateOf(false)
    var status by mutableStateOf<String?>(null)
    var openEditor by mutableStateOf(false)

    // live control state (overlaid on the static screens)
    var filter by mutableStateOf(0)
    var selectedClip by mutableStateOf(0)
    var fps by mutableStateOf(15)
    var server by mutableStateOf(0)
    var dropFrames by mutableStateOf(true)
    var speed by mutableStateOf(1.5f)
    var playing by mutableStateOf(false)
    var swatch by mutableStateOf(-1)
    var chroma by mutableStateOf(0f)
    var outline by mutableStateOf(4)
    var loopMode by mutableStateOf(1)

    fun go(target: Screen) {
        screen = target
    }
}

/** A transparent tap target placed on top of the mockup, in design pixels. */
class Hotspot(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val label: String,
    val onClick: () -> Unit,
)

/**
 * Hit boxes measured from the mockups. Coordinates are the same 768x1376 space
 * as the screenshots, so they line up with the painted buttons exactly.
 */
fun Screen.hotspots(state: AppState): List<Hotspot> = when (this) {
    Screen.Trim -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(31, 1088, 140, 66, "Trim tool") { state.go(Screen.Trim) },
        Hotspot(191, 1088, 182, 66, "1:1 Crop tool") { state.go(Screen.Picker) },
        Hotspot(391, 1088, 165, 66, "Speed tool") { state.go(Screen.Clips) },
        Hotspot(571, 1088, 197, 66, "BG Remove tool") { state.go(Screen.Background) },
        Hotspot(68, 896, 44, 44, "Play") { state.status = "Playing 00:01.8s loop" },
        Hotspot(31, 1200, 324, 97, "Select Video") { state.openEditor = true },
        Hotspot(403, 1200, 333, 97, "Convert GIF") { state.go(Screen.Size) },
    )

    Screen.Picker -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(32, 660, 168, 64, "All Videos") { state.status = "Filter: All Videos" },
        Hotspot(210, 660, 196, 64, "Screen Rec") { state.status = "Filter: Screen Rec" },
        Hotspot(420, 660, 188, 64, "Downloads") { state.status = "Filter: Downloads" },
        Hotspot(617, 660, 151, 64, "Favorites") { state.status = "Filter: Favorites" },
        Hotspot(29, 758, 348, 189, "Clip 0:02") { state.selectedClip = 0 },
        Hotspot(393, 758, 346, 189, "Clip 0:04") { state.selectedClip = 1 },
        Hotspot(29, 965, 348, 190, "Clip 0:01") { state.selectedClip = 2 },
        Hotspot(393, 965, 346, 190, "Clip 0:03") { state.selectedClip = 3 },
        Hotspot(31, 1200, 324, 97, "Browse Files") { state.status = "Browse Files (demo)" },
        Hotspot(403, 1200, 333, 97, "Import Clip") { state.go(Screen.Trim) },
    )

    Screen.Background -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(33, 1088, 219, 66, "BG Remove tool") { state.go(Screen.Background) },
        Hotspot(264, 1088, 136, 66, "Trim tool") { state.go(Screen.Trim) },
        Hotspot(413, 1088, 187, 66, "1:1 Crop tool") { state.go(Screen.Picker) },
        Hotspot(607, 1088, 161, 66, "Speed tool") { state.go(Screen.Clips) },
        Hotspot(55, 996, 655, 48, "Colour swatches") { state.status = "Colour picked" },
        Hotspot(31, 1200, 324, 97, "Pick Color") { state.status = "Eyedropper armed" },
        Hotspot(403, 1200, 333, 97, "Apply Cutout") { state.go(Screen.Size) },
    )

    Screen.Size -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(62, 948, 216, 62, "12 FPS") { state.status = "Frame rate: 12 FPS" },
        Hotspot(280, 948, 208, 62, "15 FPS") { state.status = "Frame rate: 15 FPS" },
        Hotspot(488, 948, 222, 62, "24 FPS") { state.status = "Frame rate: 24 FPS" },
        Hotspot(62, 1075, 648, 70, "File name") { state.status = "kaito_ggwp.gif" },
        Hotspot(31, 1200, 324, 97, "Preview in Chat") { state.go(Screen.Chat) },
        Hotspot(403, 1200, 333, 97, "Save & Share") { state.status = "Saved kaito_ggwp.gif · share sheet (demo)" },
    )

    Screen.Clips -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(28, 297, 227, 249, "Clip wave") { state.status = "Clip 1 selected" },
        Hotspot(270, 297, 227, 249, "Clip laugh") { state.status = "Clip 2 selected" },
        Hotspot(513, 297, 227, 249, "Clip nod") { state.status = "Clip 3 selected" },
        Hotspot(28, 561, 227, 254, "Clip cheer") { state.status = "Clip 4 selected" },
        Hotspot(270, 561, 227, 254, "Clip surprise") { state.status = "Clip 5 selected" },
        Hotspot(513, 561, 227, 254, "Clip sleep") { state.status = "Clip 6 selected" },
        Hotspot(610, 1072, 90, 52, "Drop every 2nd frame") {
            state.status = "Drop every 2nd frame toggled"
        },
        Hotspot(31, 1200, 324, 97, "Edit Frames") { state.go(Screen.Trim) },
        Hotspot(403, 1200, 333, 97, "Export 6 GIFs") { state.status = "Exporting 6 GIFs…" },
    )

    Screen.Chat -> listOf(
        Hotspot(698, 92, 40, 42, "Settings") { state.settingsOpen = true },
        Hotspot(610, 878, 90, 48, "Dark / Light Chat") {
            state.lightChat = !state.lightChat
            state.status = if (state.lightChat) "Light chat" else "Dark chat"
        },
        Hotspot(31, 1200, 324, 97, "Ping-Pong") { state.loopMode = 0 },
        Hotspot(403, 1200, 333, 97, "Normal Loop") { state.loopMode = 1 },
    )
}
