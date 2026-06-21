#!/usr/bin/env python3
"""Generate Android launcher icons from the macOS Cel icon recipe (packaging/make_icon.py)."""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res"
CEL_BLUE = (0, 113, 227, 255)
BACK_STROKE = (210, 228, 255, 255)
WHITE = (255, 255, 255, 255)

ADAPTIVE_DENSITIES = {
    "drawable-mdpi": 108,
    "drawable-hdpi": 162,
    "drawable-xhdpi": 216,
    "drawable-xxhdpi": 324,
    "drawable-xxxhdpi": 432,
}

LEGACY_DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def squircle_radius(size: int) -> int:
    return max(2, int(round(size * 0.223)))


def draw_layers(draw: ImageDraw.ImageDraw, size: int, *, include_background: bool) -> None:
    scale = size / 1024.0
    if include_background:
        draw.rounded_rectangle(
            (0, 0, size - 1, size - 1),
            radius=squircle_radius(size),
            fill=CEL_BLUE,
        )
    stroke = max(2, int(28 * scale))
    back = (int(280 * scale), int(380 * scale), int(760 * scale), int(860 * scale))
    front = (int(160 * scale), int(220 * scale), int(640 * scale), int(700 * scale))
    draw.rounded_rectangle(back, radius=int(70 * scale), outline=BACK_STROKE, width=stroke)
    draw.rounded_rectangle(front, radius=int(82 * scale), outline=WHITE, width=stroke)
    head_r = int(38 * scale)
    cx, cy = int(360 * scale), int(340 * scale)
    draw.ellipse((cx - head_r, cy - head_r, cx + head_r, cy + head_r), fill=WHITE)
    draw.arc(
        (int(220 * scale), int(430 * scale), int(500 * scale), int(700 * scale)),
        start=205,
        end=335,
        fill=WHITE,
        width=stroke,
    )


def draw_foreground(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw_layers(draw, size, include_background=False)
    return img


def draw_legacy_icon(size: int) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw_layers(draw, size, include_background=True)
    return img


def main() -> None:
    for folder, px in ADAPTIVE_DENSITIES.items():
        out_dir = ROOT / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        draw_foreground(px).save(out_dir / "ic_launcher_foreground.png")

    for folder, px in LEGACY_DENSITIES.items():
        out_dir = ROOT / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        icon = draw_legacy_icon(px)
        icon.save(out_dir / "ic_launcher.png")
        icon.save(out_dir / "ic_launcher_round.png")

    print("Generated Android launcher icons.")


if __name__ == "__main__":
    main()
