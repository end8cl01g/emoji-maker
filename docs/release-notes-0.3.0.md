# EmojiMaker 0.3.0 — UI prototype

Brand-safe build of the 1:1 static prototype.

## Changed in 0.3.0

- The chat preview is now a neutral messenger layout: initial avatar, plain
  name and time, a rounded message bubble with the sticker and "sent a sticker",
  and a rebuilt magnifier. The Discord-style message block is gone.
- The magnifier is composed from the sticker artwork (clean disc) instead of a
  crop of the previous screen.
- Everything else is unchanged: five other screens, hotspots, violet accent,
  zero media processing.

**Not affiliated with Discord Inc.** 0.1.0 removed the labels and marks, 0.2.0
removed the brand colour, 0.3.0 removes the Discord-style message layout.

## Install

1. Download `emoji-maker-0.3.0.apk` and verify `sha256.txt`.
2. `adb install -r emoji-maker-0.3.0.apk` (Android 7.0+).

## Known limitations

- Screens are static images; toggles show a toast instead of repainting.
- No import, trim, GIF encoding, storage, network or analytics.
