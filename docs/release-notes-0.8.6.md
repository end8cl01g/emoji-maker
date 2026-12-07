# EmojiMaker 0.8.6 — fix "removed 99%" (empty frame)

Chroma keys were leaking through the soft edge and eating the subject.

## Fixed

- In chroma mode the flood now matches **only** the CbCr distance to the key
  (shadows already share the same chroma), so it stops at the anti-aliased edge
  instead of walking into the character.
- The RGB mode (white/black keys) keeps a small neighbour drift for gradients,
  but the global distance cap dropped from 150 to 60.
- New test: green background with a one-pixel soft edge → subject kept.

## Try

- Green preset, Tolerance 40, White outline 4 px.
- `removed` should now be roughly the background share (50–80%), not 99%.
- Tick **Also remove black bars** only if the clip has bars.

**Not affiliated with Discord Inc.**
