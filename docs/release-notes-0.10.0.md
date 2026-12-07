# EmojiMaker 0.10.0 — animated WebP

Smaller files, real alpha. GIF is still one tap away.

## What's new

- **WebP / GIF** format toggle next to Convert. WebP is the default.
- Animated WebP is encoded on-device: frames go through the platform WebP
  encoder and are packed into a VP8X + ANIM + ANMF container (no NDK).
- WebP keeps 8-bit alpha, so cutouts look cleaner than GIF's 1-bit transparency
  and the file is ~30–50% smaller at similar quality.
- Save/share use the right MIME type (`image/webp` vs `image/gif`).

## Try

1. Remove background (Green/White, tolerance 35–45).
2. Keep **WebP** selected → Convert.
3. The result card shows the format; Save or Share.
4. GIF is still there if a target needs it.

**Not affiliated with Discord Inc.**
