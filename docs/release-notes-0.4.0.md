# EmojiMaker 0.4.0 — UI prototype

The controls now actually move.

## Added in 0.4.0

- Source filters, FPS segments, target server, drop-frame switch, playback,
  chat switch and colour swatches respond and stay in sync.
- Both background sliders and the speed slider are draggable; the value pills
  and "White Outline: Npx" label update live.
- Four interaction goldens prove the state changes (24 FPS, Downloads filter,
  frame-drop off, chat switch on).

Everything else is unchanged: six de-branded screens, no media processing,
no storage, no network. **Not affiliated with Discord Inc.**

## Install

1. Download `emoji-maker-0.4.0.apk` and verify `sha256.txt`.
2. `adb install -r emoji-maker-0.4.0.apk` (Android 7.0+).

## Known limitations

- Clip selection, loop mode and Save/Export are still toast-only.
- The redrawn controls use the system font, so those areas differ slightly from
  the mockup artwork.
- No import, trim, GIF encoding, storage, network or analytics.
