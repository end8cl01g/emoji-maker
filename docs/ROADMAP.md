# Roadmap — from prototype to a real tool

The prototype is a design replica with live controls. This is what is left before
it can trim real video and produce a Discord-legal emoji.

## Product decisions

| Decision | Value |
|---|---|
| Direct Discord upload | **No.** The app saves/shares the GIF; the user uploads it |
| Backend | None (no OAuth, no bot token, no server) |
| Target spec | 128×128, ≤256 KiB, 1–3 s loop (Discord's limits) |
| Output | GIF file in the gallery + Android share sheet |

## Gap by feature

| Feature | Now | Missing | Estimate |
|---|---|---|---|
| Media import | fake grid | Photo Picker / MediaStore + permissions | 0.5 d |
| Preview + trim | fake slider | ExoPlayer + Media3 `ClippingConfiguration` | 2–4 d |
| 1:1 framing | fake crop | gesture crop + `ScaleAndRotate` / GL effect | 3–5 d |
| GIF encode @128 | none | LZW encoder, palette, dithering, frame dropping | 7–10 d |
| Size budget | fake 218 KB | bitrate/palette/fps search to stay under 256 KiB | 3–4 d |
| Background removal | fake sliders | chroma key (easy) or per-frame ML (hard) | 3–5 d / 2–4 wk |
| White outline | fake | mask dilation + compositing | 2–3 d |
| Batch of 6 | fake | per-clip state, thumbnail cache | 4–6 d |
| 32 px preview | fake | decode the real GIF (`AnimatedImageDrawable`) | 1–2 d |
| Save / share | fake | MediaStore + FileProvider + `ACTION_SEND` | 1–2 d |
| QA / errors | none | codec variance, HDR/HEVC, 4K, low RAM | 5–8 d |

## Milestones

1. **M1 — real single-clip tool (3–4 weeks)**: pick → trim → 1:1 → GIF ≤256 KiB →
   save + share. This is already useful.
2. **M2 — cutout (2–4 weeks)**: chroma key + white outline; ML segmentation is a
   later upgrade (ML Kit subject segmentation is image-only, so video needs a
   per-frame model).
3. **M3 — batch + polish (2–3 weeks)**: 6 clips, 32 px preview from the real GIF,
   error handling, device matrix.

Total: **~7–11 weeks** for one experienced Android developer, down from ~12–16
before the upload cut (no OAuth/bot/backend).

## M1 status

Done on `v0.7.0`: Photo Picker → `VideoView` preview → range trim (max 3 s) →
`MediaMetadataRetriever` sampling at 12 fps → centre-crop 1:1 → GIF size ladder
(12/64 → 10/32 → 8/16) → gallery + share sheet. Measured on a 720×1600 device:
BBB 3 s clip exported as 30 frames / 128×128 / 32 colours / **238 KB** in ~20 s.

M1.1 (v0.7.1): sequential `MediaExtractor` + `MediaCodec` sampling (1.6 s for a
3 s clip), RGB555 lookup-table mapping, 3-step size ladder. End-to-end 5.2 s.

Still open: preview is letterboxed rather than cropped; no per-frame
transparency yet.

## Spike status (spike/gif-128)

The encoder risk is **retired**: a pure-Kotlin GIF89a writer + median-cut
quantiser produces 128×128, 1.8 s loops at **192 KiB (12 fps / 64 colours)** and
120 KiB (10/32) on real artwork. See `docs/SPIKE_GIF128.md`.

## Biggest risks

1. ~~**GIF encoder + 256 KiB**~~ — prototyped, under budget with margin.
2. **Background removal quality** — chroma key only works on flat backgrounds;
   ML on video is expensive and needs a model that runs per frame.
3. **Device codecs** — 4K/HDR/HEVC inputs and low-end GPUs vary wildly.

## What is reusable

- Design spec, colours, copy, brand decisions, de-branding pipeline.
- CI + Roborazzi goldens as design-regression fixtures.
- The interaction model (hotspots) is throwaway once real widgets arrive; the
  Compose draft in git history (`dev-history`) is the starting point.
