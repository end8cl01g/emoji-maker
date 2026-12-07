#!/usr/bin/env python3
"""De-brand the mockups for the public release.

The original six screens are a Discord-style concept.  Discord's brand
guidelines forbid imitating the app's look and feel and forbid using their
marks, so the public build ships these edited copies:

* "Discord Chat 32px Preview" -> "Chat 32px Preview"
* "Discord Size Optimizer"   -> "Emoji Size Optimizer"
* "Upload to Discord"        -> "Upload to Server"
* the Clyde-in-a-shield server icon -> a neutral emoji disc
* the Discord blurple accent (#5865F2) -> an independent violet (#8B5CF6)

The untouched originals stay in docs/mockups/ for reference and attribution but
are not committed or redistributed.

Fonts are not stored in the repo; fetch them first:

    mkdir -p tools/fonts && cd tools/fonts
    curl -A "Mozilla/5.0" "https://fonts.googleapis.com/css2?family=Poppins:wght@600" \
      | grep -o "https://fonts.gstatic.com[^)]*" | head -1 | xargs curl -o Poppins-semibold.ttf
"""
from __future__ import annotations

import io
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
FONT_SEMIBOLD = ROOT / "tools/fonts/Poppins-semibold.ttf"
FONT_MEDIUM = ROOT / "tools/fonts/Poppins-medium.ttf"

SOURCES = {
    "screen_trim.jpg": "322417880_1796620950186740.jpg",
    "screen_picker.jpg": "81355935_1796620948228777.jpg",
    "screen_background.jpg": "33204793_1796620947604541.jpg",
    "screen_size.jpg": "700658633_1796620948888835.jpg",
    "screen_clips.jpg": "93565568_1796620949560789.jpg",
    "screen_chat.jpg": "808339466_1796620946725315.jpg",
}


TARGET_ACCENT_HUE = 258.0  # violet, far enough from Discord blurple (235)
SOURCE_ACCENT_HUE = 235.0


def shift_accent(img: Image.Image) -> Image.Image:
    """Rotate only the blurple hues to the project's own violet.

    Saturation/value are preserved so gradients and anti-aliasing survive.
    """
    import colorsys

    a = np.asarray(img).astype(np.float32) / 255.0
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    mx = a.max(axis=2)
    mn = a.min(axis=2)
    diff = mx - mn
    hue = np.zeros_like(mx)
    mask = diff > 1e-6
    # standard hue calculation
    with np.errstate(invalid="ignore", divide="ignore"):
        hr = ((g - b) / diff) % 6.0
        hg = (b - r) / diff + 2.0
        hb = (r - g) / diff + 4.0
    hue = np.where(mx == r, hr, np.where(mx == g, hg, hb)) * 60.0
    sat = np.where(mx > 0, diff / np.maximum(mx, 1e-6), 0.0)

    in_range = (hue > 210) & (hue < 256) & (sat > 0.35) & (mx > 0.25)
    delta = (TARGET_ACCENT_HUE - SOURCE_ACCENT_HUE) * (in_range.astype(np.float32))
    new_hue = (hue + delta) % 360.0
    hs = new_hue / 360.0
    s = sat
    v = mx
    i = np.floor(hs * 6.0).astype(np.int32)
    f = hs * 6.0 - i
    p_ = v * (1.0 - s)
    q = v * (1.0 - f * s)
    t = v * (1.0 - (1.0 - f) * s)
    i = i % 6
    out = np.zeros_like(a)
    conds = [
        (i == 0, (v, t, p_)),
        (i == 1, (q, v, p_)),
        (i == 2, (p_, v, t)),
        (i == 3, (p_, q, v)),
        (i == 4, (t, p_, v)),
        (i == 5, (v, p_, q)),
    ]
    for cond, (rr, gg, bb) in conds:
        out[..., 0] = np.where(cond, rr, out[..., 0])
        out[..., 1] = np.where(cond, gg, out[..., 1])
        out[..., 2] = np.where(cond, bb, out[..., 2])
    out = np.clip(out * 255.0, 0, 255)
    blended = np.where(in_range[..., None], out, np.asarray(img).astype(np.float32))
    return Image.fromarray(blended.astype(np.uint8), "RGB")


def local_color(img: Image.Image, box, shrink=4) -> tuple[int, int, int]:
    """Median colour of the ring just outside the patch box."""
    l, t, r, b = box
    a = np.asarray(img.crop((l, t, r, b))).astype(int)
    border = np.concatenate(
        [a[:shrink].reshape(-1, 3), a[-shrink:].reshape(-1, 3),
         a[:, :shrink].reshape(-1, 3), a[:, -shrink:].reshape(-1, 3)]
    )
    return tuple(int(v) for v in np.median(border, axis=0))


def patch_size_title(img: Image.Image) -> None:
    box = (54, 810, 400, 862)
    bg = local_color(img, box)
    ImageDraw.Draw(img).rectangle(box, fill=bg)
    font = ImageFont.truetype(str(FONT_SEMIBOLD), 32)
    d = ImageDraw.Draw(img)
    bb = d.textbbox((0, 0), "Emoji Size Optimizer", font=font)
    d.text((62, 820 - bb[1]), "Emoji Size Optimizer", font=font, fill=(227, 229, 232))


def patch_upload_button(img: Image.Image) -> None:
    """Redraw the whole pill so no part of the old label can peek through."""
    scale = 4
    w, h = img.size
    layer = Image.new("RGBA", (w * scale, h * scale), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    accent = (88, 101, 242, 255)
    d.rounded_rectangle(
        (403 * scale, 1200 * scale, 736 * scale, 1297 * scale),
        radius=48 * scale,
        fill=accent,
    )

    font = ImageFont.truetype(str(FONT_SEMIBOLD), 30 * scale)
    text = "Upload to Server"
    bb = d.textbbox((0, 0), text, font=font)
    tw = (bb[2] - bb[0]) / scale
    icon = 32
    gap = 14
    group = icon + gap + tw
    icon_cx = (403 + 736) / 2 - group / 2 + icon / 2
    text_x = icon_cx + icon / 2 + gap

    cx, cy = icon_cx * scale, 1248 * scale
    u = scale
    white = (255, 255, 255, 255)
    d.rounded_rectangle((cx - 14 * u, cy + 1 * u, cx + 14 * u, cy + 13 * u),
                        radius=6 * u, fill=white)
    d.ellipse((cx - 15 * u, cy - 7 * u, cx - 1 * u, cy + 7 * u), fill=white)
    d.ellipse((cx - 1 * u, cy - 10 * u, cx + 13 * u, cy + 6 * u), fill=white)
    d.polygon([(cx, cy - 15 * u), (cx + 7 * u, cy - 7 * u), (cx - 7 * u, cy - 7 * u)],
              fill=accent)
    d.rectangle((cx - 2 * u, cy - 9 * u, cx + 2 * u, cy + 2 * u), fill=accent)

    d.text((text_x * scale, 1248 * scale), text, font=font, fill=white, anchor="lm")

    resized = layer.resize((w, h), Image.LANCZOS)
    img.paste(resized, (0, 0), resized)


def patch_server_icon(img: Image.Image) -> None:
    """Replace the Clyde-in-a-shield avatar with a neutral emoji disc."""
    scale = 4
    w, h = img.size
    box = (72, 1079, 132, 1143)
    fill = local_color(img, box)
    ImageDraw.Draw(img).rectangle(box, fill=fill)

    layer = Image.new("RGBA", (w * scale, h * scale), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy, r = 101 * scale, 1111 * scale, 23 * scale
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(78, 80, 88, 255))
    d.ellipse((cx - 10 * scale, cy - 7 * scale, cx - 3 * scale, cy), fill=(242, 243, 245, 255))
    d.ellipse((cx + 3 * scale, cy - 7 * scale, cx + 10 * scale, cy), fill=(242, 243, 245, 255))
    d.arc((cx - 11 * scale, cy - 4 * scale, cx + 11 * scale, cy + 12 * scale),
          start=25, end=155, fill=(242, 243, 245, 255), width=3 * scale)
    img.paste(layer.resize((w, h), Image.LANCZOS), (0, 0), layer.resize((w, h), Image.LANCZOS))


def main() -> None:
    zf = zipfile.ZipFile(ROOT / "Discord Maker.zip")
    originals = ROOT / "docs/mockups"
    originals.mkdir(parents=True, exist_ok=True)

    out = ROOT / "app/src/main/res/drawable-nodpi"
    for name, src in SOURCES.items():
        raw = zf.read(src)
        (originals / src).write_bytes(raw)
        img = Image.open(io.BytesIO(raw)).convert("RGB")

        if name == "screen_chat.jpg":
            box = (56, 244, 486, 296)
            bg = local_color(img, box)
            ImageDraw.Draw(img).rectangle(box, fill=bg)
            font = ImageFont.truetype(str(FONT_SEMIBOLD), 34)
            d = ImageDraw.Draw(img)
            bb = d.textbbox((0, 0), "Chat 32px Preview", font=font)
            d.text((64, 254 - bb[1]), "Chat 32px Preview", font=font, fill=(169, 176, 186))
        elif name == "screen_size.jpg":
            patch_size_title(img)
            patch_upload_button(img)
            patch_server_icon(img)

        img = shift_accent(img)
        img.save(out / name, quality=100, subsampling=0)
        print(f"{name}: {img.size[0]}x{img.size[1]}")


if __name__ == "__main__":
    main()
