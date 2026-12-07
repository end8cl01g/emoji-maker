# EmojiMaker 0.1.0 — UI prototype

A static UI prototype of a "video → emoji" workflow for chat servers, reproduced
1:1 from six design mockups and driven by transparent interaction hotspots.

**This is not a working media tool.** It does not import, trim, convert, save or
upload anything. It is a design prototype showing the intended flow:

1. Trim a clip (1.8 s loop)
2. Pick the source clip and 1:1 framing
3. Remove the background and add a white sticker outline
4. Optimise to 128×128 px / under 256 KB
5. Batch six trimmed clips
6. Preview the emoji at chat size (32 px)

**Not affiliated with Discord Inc.** The public build is de-branded (no Discord
wordmark or Clyde mark); see `NOTICE` for asset licensing.

## Install

1. Download `emoji-maker-0.1.0.apk` below.
2. Verify the checksum with `sha256.txt`.
3. `adb install -r emoji-maker-0.1.0.apk` or open it on the device
   (allow install from unknown sources).

Requires Android 7.0+ (minSdk 24).

## What works

- All six screens, navigable through the on-screen buttons.
- Every visible button, chip, slider and switch has a tap target; non-navigation
  actions show a short toast.
- System back returns to the trim screen; the gear opens a settings dialog.

## Known limitations

- Screens are static images; toggles (dark/light, FPS, frame drop) do not repaint
  the design.
- On 20:9 phones the 24:43 design is letterboxed at the bottom.
- No media processing, storage, network or analytics.

## Verification

Six Roborazzi goldens (768×1376) are pixel-identical to the shipped screens
(SSIM 1.0000). `./gradlew :app:verifyRoborazziDebug` must pass before release.
