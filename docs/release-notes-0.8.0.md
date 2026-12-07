# EmojiMaker 0.8.0 — M2: background removal

Cut the background out and get a transparent emoji.

## What works

- **Remove background** switch in the editor with chroma key + a white sticker
  outline.
- **Auto** key (median of the four corners) plus green / blue / white / black
  presets, a tolerance slider and an outline slider (0–10 px).
- The GIF is written with a reserved transparent index, so the background is
  genuinely transparent in chat, not just black.
- The editor now scrolls, so Save / Share are always reachable after exporting.

## Good to know

- Chroma key needs a fairly flat background (green screen, solid wall, plain
  game capture). On busy footage the auto key may remove nothing — raise the
  tolerance or pick a preset.
- GIF transparency is 1-bit; the white outline is what keeps the edges clean at
  32 px.
- Everything else is unchanged: 128×128, ≤256 KiB, save + share, no upload.

**Not affiliated with Discord Inc.**
