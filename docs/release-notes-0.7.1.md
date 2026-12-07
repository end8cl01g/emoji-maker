# EmojiMaker 0.7.1 — M1.1 performance

Same features, much faster export.

## Numbers (720×1600 test device, 3 s clip)

| | 0.7.0 | 0.7.1 |
|---|---|---|
| Sampling | ~18 s | **1.6 s** |
| Total export | ~20 s | **5.2 s** |
| Output | 238 KB | 245 KB (10 fps · 30 frames) |

## What changed

- One MediaExtractor + MediaCodec pass instead of a decode/seek per frame.
- Frames are converted from YUV planes straight to 128×128 (no Bitmap).
- RGB555 lookup table for palette mapping; palettes sample every third pixel.
- Size ladder is now 12/64 → 10/32 → 8/16 (at most two encodes).
- The result card shows sampling and total time.

## Known limits

- Longer clips are still capped at 3 s; the preview stays letterboxed.
- No background removal yet (M2).

**Not affiliated with Discord Inc.** The app saves/shares; you upload yourself.
