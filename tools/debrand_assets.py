#!/usr/bin/env python3
"""De-brand the mockups for the public release.

The original six screens are a Discord-style concept.  Discord's brand
guidelines forbid imitating the app's look and feel and forbid using their
marks, so the public build ships these edited copies:

* "Discord Chat 32px Preview" -> "Chat Preview" (and a neutral messenger block)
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


def patch_size_scope(img: Image.Image) -> None:
    """No direct Discord upload: the size screen saves/shares instead.

    Both the file row and the primary button are redrawn from scratch so no
    baked label can peek through.
    """
    card = local_color(img, (40, 1040, 60, 1100))
    d = ImageDraw.Draw(img)

    # label
    d.rectangle((54, 1026, 260, 1066), fill=card)
    small = ImageFont.truetype(str(FONT_SEMIBOLD), 27)
    d.text((62, 1034), "File name", font=small, fill=(181, 186, 193))

    # row: background + border + filename + chevron (no avatar)
    d.rectangle((54, 1070, 716, 1155), fill=card)
    d.rounded_rectangle((62, 1075, 710, 1145), radius=12, outline=(78, 80, 88), width=2)
    value = ImageFont.truetype(str(FONT_SEMIBOLD), 28)
    d.text((140, 1110), "kaito_ggwp.gif", font=value, fill=(242, 243, 245), anchor="lm")
    d.polygon([(660, 1106), (676, 1106), (668, 1116)], fill=(181, 186, 193))

    # primary button: redraw the pill, keep a cloud glyph
    d.rounded_rectangle((403, 1200, 736, 1297), radius=48, fill=(88, 101, 242))
    cx, cy = 470, 1248
    white = (255, 255, 255)
    d.rounded_rectangle((cx - 14, cy + 1, cx + 14, cy + 13), radius=6, fill=white)
    d.ellipse((cx - 15, cy - 7, cx - 1, cy + 7), fill=white)
    d.ellipse((cx - 1, cy - 10, cx + 13, cy + 6), fill=white)
    d.polygon([(cx, cy - 15), (cx + 7, cy - 7), (cx - 7, cy - 7)], fill=(88, 101, 242))
    d.rectangle((cx - 2, cy - 9, cx + 2, cy + 2), fill=(88, 101, 242))

    body = ImageFont.truetype(str(FONT_SEMIBOLD), 28)
    d.text((612, 1248), "Save & Share", font=body, fill=white, anchor="mm")

    # secondary button label
    d.rectangle((115, 1224, 340, 1276), fill=(52, 58, 72))
    d.text((237, 1250), "Preview in Chat", font=body, fill=white, anchor="mm")


def strip_picker_selection(img: Image.Image) -> None:
    """Remove the baked selected ring + badge from the first clip cell.

    The ring is a ~10px violet band inside the cell edge.  It is replaced with
    the synthetic checkerboard (fitted phase) because the selection is now drawn
    live in Compose, and the band is hidden under that border by default.
    """
    import numpy as np

    cell = (29, 758, 377, 947)
    w = cell[2] - cell[0]
    h = cell[3] - cell[1]
    a = np.asarray(img.crop(cell)).astype(np.int32)

    sample = a[70:140, 200:270]
    lum = sample.mean(axis=2)
    yy, xx = np.mgrid[70:140, 200:270]
    best = None
    for px in range(19):
        for py in range(19):
            pattern = ((xx - px) // 19 + (yy - py) // 19) % 2 == 0
            score = float(((lum > 52) == pattern).mean())
            if best is None or score > best[0]:
                best = (score, px, py)
    _, px, py = best

    gy, gx = np.mgrid[0:h, 0:w]
    light = ((gx - px) // 19 + (gy - py) // 19) % 2 == 0
    checker = np.zeros((h, w, 3), dtype=np.int32)
    checker[light] = (63, 66, 71)
    checker[~light] = (39, 40, 44)

    from PIL import ImageDraw

    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=18, outline=255, width=22)
    d.ellipse((310 - 24, 36 - 24, 310 + 24, 36 + 24), fill=255)
    m = np.asarray(mask) > 0

    a[m] = checker[m]
    img.paste(Image.fromarray(a.astype(np.uint8)), cell[:2])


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


def sticker_from_trim(img: Image.Image):
    """Cut the hero cat out of the trim screen (checkerboard flood fill)."""
    from scipy import ndimage

    box = (112, 212, 656, 744)
    crop = np.asarray(img.crop(box)).astype(np.int32)
    dark = np.sqrt(((crop - np.array([39, 40, 44])) ** 2).sum(axis=2)) < 14
    light = np.sqrt(((crop - np.array([63, 66, 71])) ** 2).sum(axis=2)) < 14
    checker = dark | light
    labels, _ = ndimage.label(checker)
    sizes = np.bincount(labels.ravel())
    bg = sizes[1:].argmax() + 1 if len(sizes) > 1 else 0
    alpha = np.where(labels == bg, 0, 255).astype(np.uint8)

    fg, _ = ndimage.label(alpha > 0)
    fg_sizes = np.bincount(fg.ravel())
    fg_sizes[0] = 0
    keep = fg_sizes.argmax()
    alpha[fg != keep] = 0
    ys, xs = np.where(alpha > 0)
    cat = np.dstack([crop.astype(np.uint8), alpha])[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    return Image.fromarray(cat, "RGBA")


def redesign_chat(img: Image.Image, trim_source: Image.Image) -> None:
    """Replace the Discord-style message block with a neutral messenger layout."""
    cat = sticker_from_trim(trim_source)

    card_bg = local_color(img, (44, 232, 724, 676))
    d = ImageDraw.Draw(img)
    d.rectangle((44, 232, 724, 676), fill=card_bg)

    title_font = ImageFont.truetype(str(FONT_SEMIBOLD), 34)
    body_font = ImageFont.truetype(str(FONT_SEMIBOLD), 30)
    name_font = ImageFont.truetype(str(FONT_SEMIBOLD), 30)
    meta_font = ImageFont.truetype(str(FONT_MEDIUM), 22)

    d.text((64, 252), "Chat Preview", font=title_font, fill=(169, 176, 186))

    # avatar: violet disc with an initial
    ax, ay, ar = 106, 332, 27
    for radius in range(ar, 0, -1):
        t = radius / ar
        col = (
            int(139 + (88 - 139) * (1 - t)),
            int(92 + (101 - 92) * (1 - t)),
            int(246 + (242 - 246) * (1 - t)),
        )
        d.ellipse((ax - radius, ay - radius, ax + radius, ay + radius), fill=col)
    initial_font = ImageFont.truetype(str(FONT_SEMIBOLD), 26)
    d.text((ax, ay), "K", font=initial_font, fill=(255, 255, 255), anchor="mm")

    d.text((150, 316), "Kaito", font=name_font, fill=(242, 243, 245))
    d.text((690, 320), "10:42", font=meta_font, fill=(148, 155, 164), anchor="ra")

    # message bubble
    bubble = (64, 372, 370, 520)
    bubble_color = (42, 45, 53)
    d.rounded_rectangle(bubble, radius=24, fill=bubble_color)
    emoji = cat.copy()
    emoji.thumbnail((96, 96), Image.LANCZOS)
    img.paste(emoji, (82, 392), emoji)
    d.text((192, 402), "GGWP!", font=body_font, fill=(242, 243, 245))
    d.text((192, 448), "sent a sticker", font=meta_font, fill=(148, 155, 164))

    # magnifier: clean disc built from the sticker, not a crop of the old screen
    dx, dy, dr = 382, 526, 162
    disc = Image.new("RGBA", (dr * 2, dr * 2), (0, 0, 0, 0))
    dd = ImageDraw.Draw(disc)
    dd.ellipse((0, 0, dr * 2 - 1, dr * 2 - 1), fill=(46, 52, 62, 255))
    big = cat.copy()
    big.thumbnail((dr * 2 - 10, dr * 2 - 10), Image.LANCZOS)
    disc.alpha_composite(big, ((dr * 2 - big.width) // 2, (dr * 2 - big.height) // 2 + 8))
    mask = Image.new("L", disc.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, dr * 2 - 1, dr * 2 - 1), fill=255)
    disc.putalpha(Image.composite(disc.getchannel("A"), Image.new("L", disc.size, 0), mask))
    img.paste(disc, (dx, dy), disc)
    d.ellipse((dx, dy, dx + dr * 2 - 1, dy + dr * 2 - 1), outline=(109, 116, 128), width=3)

    d.line((330, 500, 400, 556), fill=(140, 147, 160), width=3)
    zoom_font = ImageFont.truetype(str(FONT_MEDIUM), 25)
    d.text((628, 492), "Zoom", font=zoom_font, fill=(185, 190, 199))


def main() -> None:
    zf = zipfile.ZipFile(ROOT / "Discord Maker.zip")
    originals = ROOT / "docs/mockups"
    originals.mkdir(parents=True, exist_ok=True)

    out = ROOT / "app/src/main/res/drawable-nodpi"
    trim_source = Image.open(io.BytesIO(zf.read(SOURCES["screen_trim.jpg"]))).convert("RGB")
    for name, src in SOURCES.items():
        raw = zf.read(src)
        (originals / src).write_bytes(raw)
        img = Image.open(io.BytesIO(raw)).convert("RGB")

        if name == "screen_chat.jpg":
            redesign_chat(img, trim_source)
        elif name == "screen_picker.jpg":
            strip_picker_selection(img)
        elif name == "screen_size.jpg":
            patch_size_title(img)
            patch_size_scope(img)

        img = shift_accent(img)
        img.save(out / name, quality=100, subsampling=0)
        print(f"{name}: {img.size[0]}x{img.size[1]}")


if __name__ == "__main__":
    main()
