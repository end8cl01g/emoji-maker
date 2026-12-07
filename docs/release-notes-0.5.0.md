# EmojiMaker 0.5.0 — UI prototype

Every control on the six screens now responds.

## Added in 0.5.0

- Clip selection: the violet ring and check badge move to the tapped clip.
- Loop mode: Ping-Pong / Normal Loop swap between primary and secondary.
- Builds on 0.4.0's live filters, FPS, server, frame-drop, sliders, swatches,
  play/pause and chat switch.

Still a prototype: no media processing, storage or network.
**Not affiliated with Discord Inc.**

## Install

1. Download `emoji-maker-0.5.0.apk` and verify `sha256.txt`.
2. `adb install -r emoji-maker-0.5.0.apk` (Android 7.0+).

## Known limitations

- Browse Files, Save to Device and Export 6 GIFs are toast-only.
- Redrawn controls use the system font, so those areas differ slightly from the
  mockup artwork (0.96–0.999 SSIM).
