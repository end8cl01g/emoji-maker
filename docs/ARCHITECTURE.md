# Architecture

How this prototype is put together, why it is built the way it is, and where the
seams are if you want to extend it. The process itself (5W1H → gates → release)
lives in [`AGENTS.md`](../AGENTS.md); release mechanics in
[`RELEASE.md`](RELEASE.md).

## 1. What the app is

Six screens of a "video → emoji" workflow, each shown as the original design
mockup at 1:1, with transparent tap targets over every visible control. There is
no media pipeline, no storage and no network: actions either navigate to another
screen or show a short toast.

```
MainActivity            full-screen, hides system bars
 └─ EmojiMakerApp       design canvas (768×1376 units) + image + hotspots
     ├─ AppState        screen, dialog, toast state
     └─ Screen.hotspots list of (x, y, w, h, label, action)
```

## 2. Why "sticker mode"

Two implementation strategies were considered:

| | Compose redraw | Sticker + hotspots (chosen) |
|---|---|---|
| Visual fidelity | 0.73–0.81 SSIM (fonts, icons, JPEG) | 1.0000, pixel-identical to the shipped art |
| Effort | ~6 screens of layout code + asset cut-outs | one image per screen + hit boxes |
| Fidelity to the *design* | approximation | exact |
| Real UI semantics | full (text is text, sliders drag) | hit areas only; state does not repaint |
| Accessibility | native widgets | `contentDescription` labels only |
| Scalability | low (every change re-implements pixels) | high (art is the source of truth) |

The brief was "restore **these images** 1:1", not "build the product", so the
image path is the honest one. The cost is explicit: the screens are static and
toggles cannot change the artwork. If the product were to be real, the Compose
variant (kept in git history, `dev-history`) is the starting point.

### Consequences you must design around

- **State has no visual effect.** `AppState.lightChat`, FPS, clip selection etc.
  exist only to prove the hit areas work; feedback is a toast.
- **Text is raster.** It does not reflow, translate or scale with font settings.
- **Accessibility**: each hotspot is a clickable node with a label; the picture
  itself is described only by the screen `contentDescription`.

## 3. Coordinate system

All measurements come from the 768×1376 mockups and are used literally in code:

```kotlin
// EmojiMakerApp.kt
val scale = constraints.maxWidth.toFloat() / DESIGN_W      // 768
CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
    Box(Modifier.width(768.dp).height(1376.dp)) { … }
}
```

With `density = width / 768` and `fontScale = 1`, **1 dp == 1 mockup pixel**, so
a hotspot at `(403, 1200, 333, 97)` lands on the painted button. On device the
design scales to the screen width; on 20:9 phones the 24:43 design is letterboxed
at the bottom (background colour, not black).

`MainActivity` hides the system status/navigation bars because the mockups contain
their own status bar and home indicator. Swipe from an edge reveals the real bars
transiently.

## 4. Interaction model

`AppState.hotspots()` returns one `Hotspot` per control:

```kotlin
Hotspot(403, 1200, 333, 97, "Convert GIF") { state.go(Screen.Size) }
```

- `label` becomes the node's `contentDescription` (used by tests and TalkBack).
- Actions are navigation (`state.go`) or feedback (`state.status = "…"`, shown as
  a 1.8 s toast).
- System back returns to Trim; the gear opens a settings dialog.

Adding a control means adding one line to that list. Coordinates are measured
from the shipped image, not from the original mockup, because de-branding moved
some text.

## 5. Asset pipeline

`tools/debrand_assets.py` turns the six mockups into the shipped screens:

1. **Text/icon replacement** — "Discord Chat 32px Preview" → "Chat Preview",
   "Discord Size Optimizer" → "Emoji Size Optimizer", "Upload to Discord" →
   "Upload to Server", Clyde avatar → neutral smiley. Text is redrawn with
   Poppins (SIL OFL, fetched at run time, not redistributed).
2. **Accent rotation** — every hue in the blurple band (210–256°) is rotated to
   violet 258° while keeping saturation/value, so gradients and anti-aliasing
   survive. Applies to all six screens.
3. **Chat redesign** — the Discord-style message block is replaced by a neutral
   messenger layout, and the magnifier is rebuilt from the sticker art instead of
   a crop of the old screen (a crop would carry the old card edge with it).
4. Screens are saved at JPEG quality 100 / 4:4:4; unedited screens are
   byte-identical to the mockups.

The script reads `Discord Maker.zip` from the repo root. **Neither the zip nor
`docs/mockups/` is committed**: the originals contain third-party marks, so they
stay out of the public repository. Regenerating the shipped images therefore
needs the owner's copy of the zip and the Poppins TTFs (both documented in the
script header).

Output: `app/src/main/res/drawable-nodpi/screen_*.jpg` — no scaling variants,
since the app draws them at design size.

## 6. Screenshot contract (Roborazzi)

The goldens are the regression test *and* the fidelity proof.

```kotlin
@Config(sdk = [35], qualifiers = "w768dp-h1376dp-mdpi")   // 768×1376, density 1
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenScreenshotTest {
    @get:Rule val composeRule = createComposeRule()
    …
    composeRule.onRoot().captureRoboImage("trim.png", roborazziOptions = RoborazziOptions())
}
```

Because the window is exactly the design size at density 1, the image is drawn
1:1 and each golden equals the shipped JPEG pixel-for-pixel (SSIM 1.0000). Tests
also walk the hotspots (`onNodeWithContentDescription("Select Video")`) so the
goldens prove navigation works, not just that an image loads.

Rules (also in AGENTS.md):

- Change UI → `recordRoborazziDebug` → **review the diff** → commit the golden.
- Never hand-edit a golden to make `verify` pass.
- Never run `record` and `verify` in one Gradle invocation; they fight.
- `tools/compare_goldens.py` reports SSIM/MAE against the shipped images;
  `--originals` reports the de-branding delta against the raw mockups.

## 7. Web demo (GitHub Pages)

`tools/build_pages.py` parses the `Hotspot(...)` literals in `AppState.kt` and
emits `docs/data.js`, so the browser demo cannot drift from the APK's hit boxes.
`docs/index.html` + `demo.css` + `demo.js` render the shipped screens with
percentage-positioned buttons, hash routing (`#picker`), back/forward and a
toast for non-navigation actions. `tools/check_pages.mjs` validates every action
target and coordinate without a browser. Pages serves the `docs/` folder.

## 8. Release and CI

- The APK is signed with a **local** keystore (`release.keystore` +
  `keystore.properties`, both gitignored). The certificate SHA-256 is recorded in
  `docs/RELEASE.md`; updates require the same key.
- `scripts/release.sh <version> [--publish]` verifies goldens, builds, checks the
  signature, writes `dist/…` + `sha256.txt` and optionally tags and publishes.
- CI (`ci.yml`) builds and runs `verifyRoborazziDebug` on every push/PR. The tag
  workflow verifies and uploads an **unsigned** APK as an artifact only — CI never
  holds the signing key.

## 9. Known limits

- Static images: toggles/sliders do not repaint; text cannot be selected,
  translated or enlarged.
- 24:43 design on 20:9 screens → bottom letterbox.
- One variant only: the repo ships the de-branded art. Keeping a pristine variant
  was considered and dropped to avoid shipping two golden sets and two asset trees.
- No real media processing, storage, network or analytics (by design).

## 10. Extending

| Task | Where |
|---|---|
| Add/move a tap target | `AppState.hotspots()`, re-record goldens |
| Change the artwork | replace `res/drawable-nodpi/screen_*.jpg`, re-record |
| Change brand colour | `TARGET_ACCENT_HUE` in `tools/debrand_assets.py`, regenerate, re-record |
| Add a screen | `Screen` enum + image + `hotspots()` + a golden test |
| Change release policy | `AGENTS.md` §8 (decision log) first, then code |

## 11. Decision log

| Date | Decision |
|---|---|
| 2026-12-07 | Sticker mode instead of Compose redraw (pixel fidelity over real widgets) |
| 2026-12-07 | Public release de-branded (labels, marks, accent, chat layout) |
| 2026-12-07 | MIT code, mockup art all rights reserved |
| 2026-12-07 | Local keystore signing; CI only verifies |
| 2026-12-07 | Original mockups and the source zip are not redistributed |
