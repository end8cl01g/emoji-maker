# Spike: 128×128 GIF under 256 KiB

**Question:** can a 1.8 s emoji loop fit Discord's limits (128×128, ≤256 KiB) with
a pure-Kotlin encoder, and what settings does it need?

**Answer: yes, with margin.** 12 fps / 64 colours lands at **192 KiB**, and the
safe fallback 10 fps / 32 colours at **120 KiB**.

## How it was measured

`GifEncoderSpikeTest` (`app/src/test/java/com/emojimaker/gif/`) builds 27 frames
(1.8 s at 15 fps) from the shipped cat artwork with a small zoom/rotate
animation, then encodes them with the new `GifWriter` (GIF89a + LZW) and
`GifQuantizer` (median cut + nearest colour). Bitmaps are decoded with Android
APIs under Robolectric, i.e. the same code path the app will use.

After the M1.1 optimisations (RGB555 lookup table + palette sampling every 3rd
pixel):

| fps | colours | frames | size | encode time |
|---|---|---|---|---|
| 15 | 256 | 27 | **219 KiB ✓** | 0.54 s |
| 15 | 64 | 27 | **197 KiB ✓** | 0.25 s |
| 12 | 64 | 22 | **161 KiB ✓** | 0.29 s |
| 12 | 32 | 22 | **127 KiB ✓** | 0.13 s |
| 10 | 32 | 18 | **105 KiB ✓** | 0.11 s |

(The first pass measured 351/239/192/146/120 KiB; the lookup table made the
nearest-colour mapping 3–6× faster and the sampled palette slightly smaller.)

Encode time is on the CI-class JVM; a mid-range phone will be slower but this is
well under a second per second of animation.

## Recommendation

1. Start at **12 fps / 64 colours** (161 KiB, comfortable headroom).
2. If the result is still >256 KiB (busy footage), jump to **10 fps / 32**
   (the ladder in the app is 12/64 → 10/32 → 8/16).
3. 15 fps/64 is viable for stickers (197 KiB); 15/256 is 219 KiB but rarely
   worth the palette size.
4. Transparency: reserve one palette index (the writer already supports a
   transparent index) and let the sticker outline stay opaque.

## What is proven

- A platform-independent encoder is feasible and small (~250 lines).
- The size budget is reachable without exotic tricks (no delta frames needed).
- `BitmapFactory` can read the output; GIF89a header/trailer/loop are correct.
- 27-frame 128×128 output opens in an independent decoder (Pillow) with
  `n_frames = 27` and `loop = 0`.

## What is not proven yet

- Real video frames (MediaCodec output, rotation, HDR) instead of stills.
- Per-frame transparency from background removal.
- Peak memory on low-end devices (frames are held as ARGB ints: 128×128×27 ≈
  1.8 MB, fine).
- Quality judgement on real footage (banding in gradients, dithering trade-offs).

## Files

- `app/src/main/java/com/emojimaker/gif/GifWriter.kt` — GIF89a + LZW.
- `app/src/main/java/com/emojimaker/gif/GifQuantizer.kt` — median cut + mapping.
- `app/src/test/java/com/emojimaker/gif/GifEncoderSpikeTest.kt` — the measurement.
- Output samples: `app/build/spike/gif128_*.gif`.

Run it with:

```bash
./gradlew :app:testDebugUnitTest --tests "com.emojimaker.gif.GifEncoderSpikeTest"
```
