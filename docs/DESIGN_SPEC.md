# Design spec — measured from the mockups

All numbers are **design pixels** of the original 768×1376 JPEGs. The app renders the
mockup at that exact coordinate space (`LocalDensity` override in `EmojiMakerApp.kt`), and
these values are the transparent hotspot boxes in `AppState.hotspots()`.

## Palette

| Token | Value | Source |
|---|---|---|
| Background | `#1E1F22` | sampled 29,30,34 |
| Surface (header, cards, chips) | `#27282C` | sampled 39,40,44 |
| Secondary button | `#343A48` | sampled 52,58,72 |
| Chat outer card | `#353D48` | sampled 53,61,72 |
| Accent (shipped) | `#8B5CF6` | recoloured from the mockup’s blurple |
| Text primary | `#F2F3F5` | |
| Text secondary | `#B5BAC1` | |
| Text muted | `#949BA4` | |
| Outline | `#4E5058` | |
| Green | `#23A55A` | check badge |
| Green text | `#3BA55D` | “Safe”, username |
| Yellow | `#F6C445` | trim track |
| Checker dark / light | `#27282C` / `#3F4247` | sampled 39,40,44 / 63,66,71 |

The spec markdown from the client claims `#1E1F22` / `#2B2D31`; the JPEGs measure
`#27282C` for cards, so the sample values are used for pixel fidelity.

## Shared chrome

| Element | Position (px) | Notes |
|---|---|---|
| Status bar zone | y 0–46 | system status bar on device; empty in goldens |
| Header band | y 46–180, full width | `#27282C` |
| Wordmark | x 31, glyphs y 91–146 | Inter Bold 56sp, tracking −1.0 |
| `VIDEO → GIF` pill | x 356–532, y 91–135 | radius 22, accent |
| Gear | x 700–736, y 94–132 | |
| Primary button | x 403–736, y 1200–1297 | pill, accent |
| Secondary button | x 31–355, y 1200–1297 | pill, `#343A48` |
| Home indicator | x 281–486, y 1349–1357 | `#E0E0E0` |

## Screen coordinates

**Trim / Background / Size** — 1:1 canvas `(112,212) 544×532`, checker tile 34,
crop handles 36px arms × 4px, duration badge top-right (`00:01.8s` / `128x128 GIF`).
Hero cat `(253,334) 247×283` (absolute).

- Trim card `(29,776) 710×269`; title glyph top 819; yellow track `(156,878) 558×117`
  radius 30, inner checker 12px, 5 cat frames, playhead x 400, handles at x 12/−12.
- Background card `(29,776) 710×269`; sliders x 356–612; value pills right edge 702;
  10 swatches ø40, row y 990–1032; active tool chip = accent.
- Size card `(29,776) 710×392`; progress 648×16 at y 858 (85% green `#2ECC47`);
  FPS segment 648×62 at y 948; server row 648×70 at y 1075.

**Picker** — preview `(210,210) 348×348` with cat `(262,295) 229×236`; “128x128 Ready”
badge at `(494,228)`; title glyphs y 599 (Inter Bold 36); filters y 660 h 64
(All Videos 168, Screen Rec 196, Downloads 188, Favorites 180 wide, gap 10);
grid cells `348×189` at x 29/393, y 758/965, gap 16/18, radius 18; selected cell =
4px accent border + ø42 accent check at top-right (−16,16); duration chip bottom-right.

**Clips** — title glyphs y 223 (Inter Bold 40); grid 3×2 cells 227 wide (249/254 tall),
gaps 15, origin `(28,297)`; each cell: checker tile 19, cat, `1.5s` badge top-right,
ø40 green check bottom-right (−12,−10); card `(29,898) 710×269` with speed slider
(x 315–675, yellow) and 86×44 switch.

**Chat (0.3.0, neutral redesign)** — outer card `(30,216) 708×474` `#353D48`;
title "Chat Preview" at `(64,252)`; avatar ø54 violet disc at `(106,332)` with a
"K" initial; name "Kaito" at `(150,316)`, time "10:42" right-aligned at `(690,320)`;
message bubble `(64,372) 306×148` `#2A2D35` radius 24 with a 96px sticker and
"GGWP!" / "sent a sticker"; magnifier disc ø324 at `(382,526)` (dark `#2E343E`
fill, cat sticker, 3px `#6D7480` ring, "Zoom" label); playback card
`(30,772) 708×382` unchanged.

## Assets and provenance

The six mockup JPEGs are copied byte-for-byte from `Discord Maker.zip` into
`res/drawable-nodpi/screen_*.jpg` and drawn whole; nothing is re-drawn in Compose.
The only app-owned chrome is the transient toast and the settings dialog, which are not
part of any golden.
