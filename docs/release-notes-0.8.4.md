# EmojiMaker 0.8.4 — clean cutout edges

Removes the white fringe that chroma keying leaves on the matte edge.

## What changed

- The foreground matte is **eroded by 1 px** before the white outline is drawn.
  The fringe is the outermost 1 px of blended background colour; shrinking the
  matte drops it and the outline covers the edge cleanly.
- This is the standard chroma-key cleanup (alpha matte + edge handling); see
  the Wikipedia chroma-key article on matte and spill suppression.
- Increase **White outline** to 4–5 px if the artwork edge is still visible.

## Note

- Keep **Remove small pieces** off if a hand or another element should stay.
- The rest is unchanged: transparent GIF, 128×128, ≤256 KiB, save/share.

**Not affiliated with Discord Inc.**
