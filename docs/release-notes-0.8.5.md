# EmojiMaker 0.8.5 — chroma-distance keying

Green/blue screens now key on **chroma**, not RGB.

## What changed

- Key matching converts the pixel to YCbCr (BT.601) and compares **Cb/Cr only**
  (plus a small luma term) when the key is saturated. A shadowed or gradient
  green screen therefore matches at Tolerance 35–45 instead of leaving dark-green
  fringes.
- White/black keys have no chroma signature, so they automatically use the RGB
  distance (otherwise white would match every grey).
- Covered by a test that keys a green screen whose luma drops to 45% in a
  shadow.

## Try

1. Remove background → Green (or Auto on a green screen).
2. Tolerance 35–45; the whole screen should disappear, shadows included.
3. White outline 3–5 px, export.

**Not affiliated with Discord Inc.**
