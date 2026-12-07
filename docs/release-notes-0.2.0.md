# EmojiMaker 0.2.0 — UI prototype

De-branded build of the 1:1 static prototype.

## Changed in 0.2.0

- The Discord blurple accent (`#5865F2`) is replaced by an independent violet
  (`#8B5CF6`) across all six screens, including the colour-picker swatch.
  The rest of the design, including the artwork, is unchanged.
- Same six screens, same interaction hotspots, same zero media processing.

**Not affiliated with Discord Inc.** Labels and marks were removed in 0.1.0;
0.2.0 removes the remaining brand colour.

## Install

1. Download `emoji-maker-0.2.0.apk` below and verify `sha256.txt`.
2. `adb install -r emoji-maker-0.2.0.apk` (Android 7.0+).

## Known limitations

- Screens are static images; toggles show a toast instead of repainting.
- No import, trim, GIF encoding, storage, network or analytics.
