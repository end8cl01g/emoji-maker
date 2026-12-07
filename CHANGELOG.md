# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.10.0] — 2026-12-07

### Added
- **Animated WebP export** (default), with GIF still available. WebP is roughly
  30–50% smaller at the same quality and keeps real 8-bit alpha.
- WebP container is written on-device: each frame is encoded by the platform
  WebP encoder, then packed into VP8X/ANIM/ANMF chunks (no NDK).



### Changed
- White outline is now rendered from a **distance transform** on a 4x
  supersampled mask instead of iterative 3x3 dilation. The ring is uniform on
  every side (tested: 4 px on all four sides), corners stay round and the
  Chebyshev spikes are gone.
- Outline slider is 0–6 px; preview and export share the same renderer.



### Fixed
- Chroma keying no longer floods through the anti-aliased edge into the subject
  (the preview could show "removed 99%" with an empty frame). Chroma mode now
  matches strictly on CbCr distance without neighbour drift; the RGB mode keeps
  a small drift but with a much tighter global cap.

## [0.8.5] — 2026-12-07

### Changed
- Key matching uses **CbCr chroma distance** (BT.601) for saturated keys such as
  green/blue screens: screen shadows and gradients key out at the same
  tolerance, without leaving dark-green fringes. Near-grey keys (white/black)
  automatically fall back to RGB distance, because they have no chroma.

## [0.8.4] — 2026-12-07

### Fixed
- White fringe on the cutout edge: the matte is eroded by 1 px before the white
  outline is drawn, which is the standard chroma-key edge cleanup.

## [0.8.3] — 2026-12-07

### Added
- **Remove small pieces** switch: detached islands smaller than 1% of the frame
  are dropped from the cutout, so stray hands/artefacts at the edge disappear.

## [0.8.2] — 2026-12-07

### Added
- **Also remove black bars**: a second key colour (near-black) runs through the
  same border-connected mask, so a white/cream background *and* a letterbox or
  picture frame are removed in one pass.

## [0.8.1] — 2026-12-07 (M2 fixes)

### Fixed
- Cutout only removes background **connected to the image border**, so
  same-coloured parts inside the subject (hair, shirt) stay opaque.
- Key detection samples the **left/right bands only** and takes the dominant
  colour cluster, so letterbox bars no longer drag the key to a grey.
- Letterbox black is treated as background.

### Added
- **Live cutout preview** in the editor (checkerboard + `key #…` +
  `Background removed X%`) that updates with the sliders — no export needed.
- Text labels on all presets (Auto / Green / Blue / White / Black) and a warning
  when almost nothing was removed.

## [0.8.0] — 2026-12-07 (M2)

### Added
- Chroma-key background removal with a white sticker outline, exported as a
  transparent GIF (one reserved palette index).
- Editor card: on/off switch, Auto (corner detection) + green/blue/white/black
  presets, tolerance and outline sliders.
- The editor scrolls, so the result card (Save / Share) is always reachable.

### Notes
- The mask is border-connected: same-coloured pixels inside the subject stay
  opaque instead of becoming holes. Chroma key still needs a fairly flat
  background; auto picks the corner colour.
- Transparency is 1-bit (GIF), softened by the outline.

## [0.7.1] — 2026-12-07 (M1.1)

### Performance
- Frame sampling replaced with one `MediaExtractor` + `MediaCodec` pass:
  3 s clip sampling went from ~18 s to **1.6 s** on the test device.
- Nearest-colour mapping uses an RGB555 lookup table and palettes are built from
  every third pixel (3–6× faster, slightly smaller files).
- Size ladder shortened to 12/64 → 10/32 → 8/16 (worst case two encodes).
- End-to-end export for the 3 s test clip: **~20 s → 5.2 s**, output 245 KB.

### Fixed
- The decoder on the test device emits `COLOR_FormatYUV420Planar`; the sampler
  now accepts planar and flexible YUV instead of silently falling back.

## [0.7.0] — 2026-12-07 (M1)

### Added
- Real editing flow (`EditorActivity`): pick a video, preview it, choose a clip
  with a range slider, export a 128×128 GIF, save to the gallery or share it.
- Frame sampling with `MediaMetadataRetriever`, centre-crop to 1:1, pure-Kotlin
  GIF encoder, and a size ladder that drops fps/colours until the file fits
  256 KiB.
- The app also accepts `VIEW` intents for `video/*`, so a video can be opened
  with EmojiMaker.

### Fixed
- `GifQuantizer.mapFrames` cached the output buffer by frame size, so every
  frame ended up identical (the GIF looked static). Each frame now gets its own
  buffer; exports on device animate.

## [0.6.0] — 2026-12-07

### Changed
- Product scope: **no direct Discord upload**. The size screen now shows a file
  name and the primary action is "Save & Share"; "Save to Device" became
  "Preview in Chat" so the 32 px preview is still reachable.
- The baked server row and avatar were replaced in the size artwork.

## [0.5.0] — 2026-12-07

### Added
- Clip selection is now live: the ring and check badge move to the tapped cell
  (the baked ring was removed from the artwork).
- Loop mode is live: Ping-Pong / Normal Loop repaint with the active one in the
  accent colour.
- Two more interaction goldens: `picker_second_clip`, `chat_pingpong`.

## [0.4.0] — 2026-12-07

### Added
- Live control layer on top of the static screens: source filters, FPS segments,
  target server, drop-frame switch, speed slider (drag), chroma/outline sliders
  (drag) with value pills, colour swatches, play/pause and the chat switch now
  actually change state and redraw.
- Four new interaction goldens: `picker_filter_downloads`, `size_fps24`,
  `clips_no_drop`, `chat_toggle_on`.

### Changed
- Fidelity against the shipped artwork is now 0.965–0.999 SSIM (was 1.0000):
  the redrawn controls use the platform font instead of the baked artwork.

## [0.3.0] — 2026-12-07

### Changed
- Chat preview redesigned as a neutral messenger layout: initial avatar, plain
  name/timestamp, a message bubble with the sticker and "sent a sticker", and a
  cleanly rebuilt magnifier. No Discord-style message block remains.
- The magnifier is now composed from the sticker artwork instead of a crop of
  the old screen.

## [0.2.0] — 2026-12-07

### Changed
- Deeper de-branding: the Discord blurple accent (`#5865F2`) is recoloured to an
  independent violet (`#8B5CF6`) across all six screens. Shading and gradients
  are preserved; the colour-picker swatch follows the new brand colour.
- README now shows the shipped screens.

## [0.1.0] — 2026-12-07

### Added
- Six screens reproduced 1:1 from the design mockups: trim, clip picker,
  background/border, size optimizer, trimmed clips, chat preview.
- Transparent interaction hotspots with `contentDescription` labels for every
  visible button, chip, slider and switch; dummy actions with toast feedback.
- System back returns to the trim screen; gear opens a settings dialog.
- Roborazzi screenshot tests (768×1376 goldens) and a fidelity report tool.
- Release signing via a local keystore, plus CI for build + golden verification.
- Public build is de-branded (no Discord wordmark or Clyde mark).

### Notes
- This is a static UI prototype; no media processing is performed.
- Mockup artwork: all rights reserved (see NOTICE). Code: MIT.
