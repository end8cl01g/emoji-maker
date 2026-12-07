# Handover

## Status

| Item | State |
|---|---|
| 6 screens shown 1:1 (original mockups + hotspots) | done |
| Dummy interactions on every button/chip/slider/switch | done |
| Roborazzi goldens (768×1376, committed) | done — `./gradlew :app:verifyRoborazziDebug` |
| Release APK | `./scripts/release.sh 0.1.0`（本地 release keystore 簽名） |
| CI | `.github/workflows/ci.yml`（build + golden verify）、`release.yml`（tag verify） |
| Device smoke test | `adb install -r …`；720×1600 / API 36 已驗證 |
| 去品牌化 | `tools/debrand_assets.py`（文字＋Clyde 圖示＋blurple→violet）；原圖在 `docs/mockups/` |
| 1:1 fidelity report | `python3 tools/compare_goldens.py` → SSIM 1.0000 / MAE 0.00 on all six screens |

## What is real vs dummy

* Real: layout, typography, artwork, colours, all UI state (navigation, filters,
  selection, sliders, switches, FPS, server dropdown, dark/light chat, loop mode).
* Dummy: no video import/decoding, no GIF encoding, no file save, no Discord upload.
  “Save to Device” / “Browse Files” show a transient toast; “Upload to Discord”
  navigates to the chat preview screen.

## Known deviations from the mockups

* **None on the six screens**: they are the original JPEGs drawn 1:1, so the goldens are
  pixel-identical (SSIM 1.0000). “Deviations” below are therefore about the prototype shell.
* Phone aspect ratios: the design is 768×1376 (24:43); on a 20:9 phone the image scales to
  the screen width and the remaining bottom strip shows the app background.
* System status/navigation bars are hidden, because the mockups already include their own
  status bar and home indicator. Swipe from an edge to reveal the real bars.
* The images are static: tapping a toggle (Dark/Light chat, drop-frame, FPS) shows a toast
  rather than repainting the design. Only navigation changes the visible screen.
* “Browse Files”, “Save to Device”, clip selection, filters etc. are dummy actions (toast).

## Verification commands

```bash
./gradlew :app:assembleDebug
./gradlew :app:verifyRoborazziDebug
python3 tools/compare_goldens.py
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Next steps (if desired)

1. Replace Material icons with custom vector drawables traced from the mockups.
2. Add `@Preview` wrappers per screen for Android Studio.
3. Wire real media: `ACTION_OPEN_DOCUMENT`, MediaCodec trim, GIF encode (giflib),
   `MediaStore` save, Discord OAuth upload.
