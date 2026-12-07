# EmojiMaker 0.8.1 — cutout fixes

Fixes the background removal and adds a live preview.

## Fixed

- **Holes in the subject**: only background *connected to the border* is
  removed, so cream/white parts of the character no longer become transparent.
- **Wrong key colour**: the key is detected from the left/right bands (not the
  letterbox bars) using the dominant colour cluster. In the previous build a
  cream background could be detected as `#888888`.
- Letterbox black counts as background.

## Added

- **Live preview** inside the Remove background card: checkerboard, the detected
  `key #……` and `Background removed X%`, updated as you move the sliders. No
  export needed to see whether the cutout works.
- Every preset is labelled: Auto / Green / Blue / White / Black.
- A warning appears when almost nothing was removed.

## Try

1. Open a clip, enable **Remove background** (Auto).
2. Read the preview: `removed 50–80%` is normal for a flat background.
3. If `removed < 10%`, try **White** or **Black**, or raise Tolerance.
4. Export — the GIF has real transparency.

**Not affiliated with Discord Inc.**
