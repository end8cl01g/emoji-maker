# EmojiMaker 0.9.0 — clean, uniform outline

The white sticker border is rebuilt properly.

## Why it looked rough

The old outline was made by growing the mask 3×3 N times. That is **Chebyshev
distance**: corners turn square, the width wobbles and 1 px steps become spikes.

## What changed

- The mask is upsampled **4×** (512 px), a **chamfer distance transform** gives
  the distance to the subject, and the ring is the band
  `0 < distance ≤ outline radius`.
- Downsampling uses majority voting, so edges are smooth at 128 px.
- Tested: the ring is **exactly 4 px on all four sides** of a square, and one
  pixel further out is transparent (no stray spikes).
- The outline slider is now 0–6 px; preview and export use the same renderer,
  so what you see is what you get.

## Try

- Green (or any preset) → Tolerance 35–45 → White outline 3–4 px.
- Zoom into the 32 px preview: the border should be even all the way round.

**Not affiliated with Discord Inc.**
