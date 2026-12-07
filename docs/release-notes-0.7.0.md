# EmojiMaker 0.7.0 — M1: real GIF export

The app can now make a real emoji GIF.

## What works

- **Select Video** opens the system picker (videos only) and the editor.
- **Trim** with a range slider (up to 3 s) and live video preview.
- **Convert GIF** samples frames with the system decoder, centre-crops to 1:1,
  encodes 128×128 GIF and shrinks it until it is under 256 KiB.
- **Save to gallery** or **Share**; nothing is uploaded by the app.
- Opening a `video/*` file with EmojiMaker jumps straight into the editor.

Measured on a 720×1600 device: a 3 s Big Buck Bunny clip exported as
30 frames · 128×128 · 32 colours · **238 KB** in about 20 s.

## Known limits

- Sampling costs ~0.5 s per frame on the test device; longer clips are capped at
  3 s.
- The preview is letterboxed; the 1:1 crop is applied at export.
- No background removal yet (M2).
- The design screens remain available as the app's home; "Select Video" enters
  the real editor.

**Not affiliated with Discord Inc.** The app never uploads; you save or share
the GIF yourself.
