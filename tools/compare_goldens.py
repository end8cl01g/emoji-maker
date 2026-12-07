#!/usr/bin/env python3
"""Compare Roborazzi goldens (768x1376) with the original design mockups.

Usage: python3 tools/compare_goldens.py [--refs DIR]
"""
from __future__ import annotations

import argparse
import json
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image
from skimage.metrics import structural_similarity

GOLDENS = Path("app/src/test/screenshots")
OUT = Path("build/compare")

# Screens shipped in the app (de-branded copies of the mockups).
REFERENCES = {
    "trim": "app/src/main/res/drawable-nodpi/screen_trim.jpg",
    "background": "app/src/main/res/drawable-nodpi/screen_background.jpg",
    "picker": "app/src/main/res/drawable-nodpi/screen_picker.jpg",
    "size": "app/src/main/res/drawable-nodpi/screen_size.jpg",
    "clips": "app/src/main/res/drawable-nodpi/screen_clips.jpg",
    "chat": "app/src/main/res/drawable-nodpi/screen_chat.jpg",
}

# Original, unedited mockups (for the de-branding delta).
ORIGINALS = {
    "trim": "322417880_1796620950186740.jpg",
    "background": "33204793_1796620947604541.jpg",
    "picker": "81355935_1796620948228777.jpg",
    "size": "700658633_1796620948888835.jpg",
    "clips": "93565568_1796620949560789.jpg",
    "chat": "808339466_1796620946725315.jpg",
}


def load_reference(zip_path: Path, name: str) -> Image.Image:
    path = Path(name)
    if path.exists():
        return Image.open(path).convert("RGB")
    with zipfile.ZipFile(zip_path) as zf:
        import io

        return Image.open(io.BytesIO(zf.read(name))).convert("RGB")


def diff_image(a: np.ndarray, b: np.ndarray) -> Image.Image:
    d = np.abs(a.astype(np.int16) - b.astype(np.int16)).max(axis=2)
    heat = np.zeros((*d.shape, 3), dtype=np.uint8)
    heat[..., 0] = np.clip(d * 8, 0, 255)
    heat[..., 1] = np.clip((d - 32) * 6, 0, 255)
    heat[..., 2] = np.clip((d - 64) * 4, 0, 200)
    return Image.fromarray(heat)


def label(im: Image.Image, text: str) -> Image.Image:
    from PIL import ImageDraw

    out = Image.new("RGB", (im.width, im.height + 26), (18, 18, 20))
    out.paste(im, (0, 26))
    ImageDraw.Draw(out).text((6, 6), text, fill=(230, 230, 235))
    return out


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--zip", default="Discord Maker.zip")
    ap.add_argument(
        "--originals",
        action="store_true",
        help="compare against the untouched mockups inside the zip (de-brand delta)",
    )
    args = ap.parse_args()
    global REFERENCES
    if args.originals:
        REFERENCES = ORIGINALS

    OUT.mkdir(parents=True, exist_ok=True)
    report = {}
    for name, ref_name in REFERENCES.items():
        golden_path = GOLDENS / f"{name}.png"
        if not golden_path.exists():
            continue
        golden = Image.open(golden_path).convert("RGB")
        ref = load_reference(Path(args.zip), ref_name)
        if golden.size != ref.size:
            golden = golden.resize(ref.size, Image.LANCZOS)
        ga = np.asarray(golden).astype(np.float32)
        ra = np.asarray(ref).astype(np.float32)

        ssim_full = structural_similarity(
            ra.mean(2), ga.mean(2), data_range=255, channel_axis=None
        )
        content = slice(46, ref.size[1])
        ssim_content = structural_similarity(
            ra[content].mean(2), ga[content].mean(2), data_range=255, channel_axis=None
        )
        mae = float(np.abs(ra - ga).mean())

        panel = Image.new("RGB", (ref.width, ref.height * 2 + 26 + 52), (18, 18, 20))
        panel.paste(label(ref, f"{name} reference (mockup)"), (0, 0))
        panel.paste(label(golden, f"{name} golden (Roborazzi)"), (0, ref.height + 26))
        diff = diff_image(ra, ga)
        panel.paste(
            label(diff, f"diff x8  MAE={mae:.2f}  SSIM={ssim_full:.4f}"),
            (0, (ref.height + 26) * 2),
        )
        panel.save(OUT / f"{name}_compare.png")

        report[name] = {
            "ssim_full": round(float(ssim_full), 4),
            "ssim_content": round(float(ssim_content), 4),
            "mae": round(mae, 2),
        }
        print(
            f"{name:11s} SSIM full={ssim_full:.4f}  content={ssim_content:.4f}  MAE={mae:6.2f}"
        )

    (OUT / "metrics.json").write_text(json.dumps(report, indent=2) + "\n")
    if report:
        avg = sum(v["ssim_full"] for v in report.values()) / len(report)
        print(f"average SSIM (full) = {avg:.4f}")


if __name__ == "__main__":
    main()
