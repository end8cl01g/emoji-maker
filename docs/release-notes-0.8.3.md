# EmojiMaker 0.8.3 — remove small pieces

Clean up stray fragments after the cutout.

## What's new

- **Remove small pieces** switch in the Remove background card. Detached islands
  smaller than 1% of the frame are dropped, so a hand or artefact at the clip
  edge does not survive as a floating sticker.
- Works with the live preview, so you can see it before exporting.

## Tip for hard backgrounds

If the background is busy, regenerate the clip with a **solid colour**
background (e.g. Google Flow / any rotoscoping tool) and use the matching
preset (White/Green/Blue). Chroma key on a flat background is near perfect and
much cheaper than per-frame ML segmentation.

## Try

1. Remove background → White → Also remove black bars (if needed).
2. Enable **Remove small pieces**.
3. Preview should show only the character + white outline.
4. Export.

**Not affiliated with Discord Inc.**
