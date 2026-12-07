# UX states for the real pipeline

The prototype only shows the happy path. Once real video is involved these states
exist, and they are part of the UX (not decoration). Copy is in English to match
the app.

## 1. Import

| State | Trigger | UI | Copy |
|---|---|---|---|
| Permission denied (first time) | Photo Picker unavailable / media permission denied | inline card with action | “EmojiMaker needs access to your videos to trim a clip.” · **Allow access** |
| Permission denied (forever) | “Don't ask again” | inline card with settings link | “Access is off. Enable Photos and videos in Settings.” · **Open settings** |
| Empty library | no videos | empty state + hint | “No videos yet. Record something and come back.” |
| Picker cancelled | user backs out | keep previous screen, no error | — |
| Unsupported file | codec/container can't be decoded | toast + stay | “This video can't be opened on this device.” |

Rules: never request permission before the user taps “Select Video”; the empty
state must not look like an error.

## 2. Loading a clip

| State | Trigger | UI | Copy |
|---|---|---|---|
| Analysing | opening the editor | skeleton + spinner on the canvas | “Preparing clip…” |
| Slow device | >3 s | keep spinner, show hint | “Large video — this may take a moment.” |
| Load failed | decoder error | retry card | “Couldn't read this clip.” · **Try again** / **Choose another** |

## 3. Trim / crop / cutout

| State | UI |
|---|---|
| Video shorter than 1 s | inline warning under the track: “Discord emoji loop best at 1–3 s.” |
| Selection shorter than 0.5 s | disable **Convert GIF** + hint |
| Eyedropper active | canvas crosshair + “Tap the background colour” banner; **Cancel** |
| Cutout removes everything | toast “Nothing left after cutout — undo?” with **Undo** |

## 4. Export (the long one)

| State | Trigger | UI | Copy |
|---|---|---|---|
| Encoding | tap Convert | determinate progress “Encoding 12 of 22 frames” + **Cancel** |
| Auto-shrink | result >256 KiB | progress restarts with a note | “Too large — reducing to 10 fps (2 of 4).” |
| Done | ≤256 KiB | success card with size + **Save & Share** / **Preview** | “192 KB · 128×128 · 12 fps” |
| Still too large | all fallbacks fail | error card | “Couldn't fit under 256 KB. Try a shorter clip.” |
| Cancelled | user cancels | return to editor, keep settings | — |
| Out of space | write failure | error card | “Not enough storage to save the GIF.” |
| App backgrounded | lifecycle | keep progress in a foreground-capable job; if killed, discard partial file | — |

Rules: encoding must be cancellable within ~100 ms; never leave a partial file
in the gallery; always show the final size before saving.

## 5. Save & share

| State | UI | Copy |
|---|---|---|
| Saved | snackbar with **Share** / **Open** | “Saved to Pictures/EmojiMaker” |
| Save failed | error card | “Couldn't save the GIF.” · **Retry** |
| No share targets | hide Share button; keep Save | — |

## 6. Chat preview

| State | UI |
|---|---|
| GIF decode failure | placeholder + “Preview unavailable” |
| Loop mode changed | re-render the preview immediately |

## Error taxonomy (for logging and copy)

| Code | Meaning | Recovery |
|---|---|---|
| `E_PERMISSION` | media access denied | open settings |
| `E_CODEC` | unsupported codec/container | choose another clip |
| `E_TOO_LARGE` | budget search exhausted | shorten clip / lower fps |
| `E_STORAGE` | write failed | free space, retry |
| `E_UNKNOWN` | anything else | retry, then report |

## Acceptance for the real build

- Every path above is reachable in a test (instrumented or Roborazzi state test).
- No spinner without a cancel path.
- No error without a next action.
- The exported size is always shown before saving.
- Killing the app mid-encode leaves no partial file.
