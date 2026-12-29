#!/usr/bin/env python3
"""Generate PDF Monk's animated showcase GIF (GitHub README) and MP4 (Telegram).

Uses only Pillow + ffmpeg and the official Calm Saffron & Liquid Glass brand kit.
Outputs:
  - docs/images/pdf_monk_showcase.gif  (720x405, 10fps, compact palette GIF)
  - docs/images/pdf_monk_showcase.mp4  (960x540, 24fps, H.264 yuv420p)
"""

from __future__ import annotations

import math
import os
import subprocess
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "docs" / "images"
SCREENSHOT_DIR = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images" / "phoneScreenshots"
EMBLEM_PATH = ROOT / "app" / "src" / "main" / "res" / "drawable" / "img_monk_icon_fg.webp"

WIDTH, HEIGHT = 960, 540
FPS = 24
DURATION_S = 9.0
TOTAL_FRAMES = int(FPS * DURATION_S)

# Official Brand Kit palette
BG_DARK = (14, 10, 8)
SURFACE_CARD = (31, 23, 19)
ORANGE_PRIMARY = (255, 94, 20)
ORANGE_VIBRANT = (255, 122, 51)
ORANGE_DEEP = (216, 67, 0)
AMBER_ACCENT = (255, 169, 77)
TEXT_PRIMARY = (255, 251, 248)
TEXT_SECONDARY = (230, 210, 197)
SUCCESS_EMERALD = (90, 230, 162)


def find_font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    candidates = (
        [
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
            "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf",
        ]
        if bold
        else [
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf",
        ]
    )
    for path in candidates:
        if os.path.exists(path):
            return ImageFont.truetype(path, size=size)
    return ImageFont.load_default()


def ease_out_cubic(x: float) -> float:
    x = max(0.0, min(1.0, x))
    return 1.0 - (1.0 - x) ** 3


def load_rounded_card(path: Path, target_w: int, target_h: int, radius: int = 20) -> Image.Image:
    src = Image.open(path).convert("RGBA")
    sw, sh = src.size
    scale = max(target_w / sw, target_h / sh)
    nw, nh = int(sw * scale), int(sh * scale)
    src = src.resize((nw, nh), Image.Resampling.LANCZOS)
    left = (nw - target_w) // 2
    top = (nh - target_h) // 2
    src = src.crop((left, top, left + target_w, top + target_h))

    mask = Image.new("L", (target_w, target_h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, target_w - 1, target_h - 1), radius=radius, fill=255)

    card = Image.new("RGBA", (target_w + 16, target_h + 16), (0, 0, 0, 0))
    # Subtle saffron rim shadow
    glow = Image.new("RGBA", (target_w + 16, target_h + 16), (0, 0, 0, 0))
    ImageDraw.Draw(glow).rounded_rectangle(
        (6, 6, target_w + 9, target_h + 9),
        radius=radius + 2,
        fill=(255, 94, 20, 62),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(6))
    card.alpha_composite(glow)
    card.paste(src, (8, 8), mask)
    ImageDraw.Draw(card).rounded_rectangle(
        (8, 8, target_w + 7, target_h + 7),
        radius=radius,
        outline=(255, 194, 158, 120),
        width=2,
    )
    return card


def load_emblem(size: int) -> Image.Image:
    if EMBLEM_PATH.exists():
        img = Image.open(EMBLEM_PATH).convert("RGBA").resize((size, size), Image.Resampling.LANCZOS)
    else:
        img = Image.new("RGBA", (size, size), ORANGE_PRIMARY + (255,))
    pad = 14
    out = Image.new("RGBA", (size + pad * 2, size + pad * 2), (0, 0, 0, 0))
    glow = Image.new("RGBA", out.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).rounded_rectangle(
        (pad - 2, pad - 2, pad + size + 1, pad + size + 1),
        radius=int(size * 0.34),
        fill=(255, 94, 20, 95),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(10))
    out.alpha_composite(glow)

    tile = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(tile).rounded_rectangle(
        (0, 0, size - 1, size - 1),
        radius=int(size * 0.32),
        fill=(40, 29, 23, 240),
        outline=(255, 169, 77, 175),
        width=3,
    )
    out.alpha_composite(tile, (pad, pad))
    out.alpha_composite(img, (pad, pad))
    return out


def make_orb_layer(t_norm: float) -> Image.Image:
    """Drifting warm saffron/amber ambient aura orbs matching MonkBackgroundAura."""
    layer = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    a = t_norm * math.tau
    orbs = [
        (WIDTH * (0.82 + 0.06 * math.sin(a)), HEIGHT * (0.20 + 0.08 * math.cos(a)), 260, (255, 94, 20, 68)),
        (WIDTH * (0.16 + 0.05 * math.cos(a * 0.9)), HEIGHT * (0.76 + 0.06 * math.sin(a * 0.9)), 240, (255, 169, 77, 50)),
        (WIDTH * (0.50 + 0.07 * math.sin(a * 1.1)), HEIGHT * (0.95 + 0.04 * math.cos(a)), 220, (216, 67, 0, 56)),
    ]
    for cx, cy, r, color in orbs:
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color)
    return layer.filter(ImageFilter.GaussianBlur(72))


def draw_pill(
    draw: ImageDraw.ImageDraw,
    x: int,
    y: int,
    text: str,
    font: ImageFont.FreeTypeFont,
    fill: tuple[int, int, int, int],
    outline: tuple[int, int, int, int],
    text_color: tuple[int, int, int, int],
) -> int:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    pw, ph = tw + 28, th + 16
    draw.rounded_rectangle((x, y, x + pw, y + ph), radius=ph // 2, fill=fill, outline=outline, width=1)
    draw.text((x + 14, y + 6), text, font=font, fill=text_color)
    return pw


def draw_centered_pills(
    canvas: Image.Image,
    y: int,
    labels: list[tuple[str, tuple[int, int, int]]],
    font: ImageFont.FreeTypeFont,
    alpha: float,
) -> None:
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    gap = 14
    widths = []
    for text, _ in labels:
        bbox = d.textbbox((0, 0), text, font=font)
        widths.append((bbox[2] - bbox[0]) + 28)
    total_w = sum(widths) + gap * (len(labels) - 1)
    cx = (WIDTH - total_w) // 2
    a = int(255 * alpha)
    for (text, accent), pw in zip(labels, widths):
        fill = (38, 27, 21, int(225 * alpha))
        outline = (accent[0], accent[1], accent[2], int(180 * alpha))
        tc = (TEXT_PRIMARY[0], TEXT_PRIMARY[1], TEXT_PRIMARY[2], a)
        draw_pill(d, cx, y, text, font, fill, outline, tc)
        cx += pw + gap
    canvas.alpha_composite(overlay)


def draw_centered_text(
    canvas: Image.Image,
    y: int,
    text: str,
    font: ImageFont.FreeTypeFont,
    color: tuple[int, int, int],
    alpha: float,
) -> None:
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    bbox = d.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    d.text(((WIDTH - tw) // 2, y), text, font=font, fill=color + (int(255 * alpha),))
    canvas.alpha_composite(overlay)


def paste_alpha(canvas: Image.Image, img: Image.Image, x: int, y: int, alpha: float) -> None:
    if alpha <= 0.01:
        return
    if alpha >= 0.99:
        canvas.alpha_composite(img, (x, y))
        return
    tmp = img.copy()
    r, g, b, a = tmp.split()
    a = a.point(lambda px: int(px * alpha))
    tmp = Image.merge("RGBA", (r, g, b, a))
    canvas.alpha_composite(tmp, (x, y))


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    f_title = find_font(56, bold=True)
    f_head = find_font(38, bold=True)
    f_sub = find_font(20, bold=False)
    f_pill = find_font(16, bold=True)

    emblem_lg = load_emblem(132)
    emblem_sm = load_emblem(92)
    shot_home = load_rounded_card(SCREENSHOT_DIR / "01_home_light.jpg", 184, 344, 18)
    shot_tools = load_rounded_card(SCREENSHOT_DIR / "02_tools_hub.jpg", 184, 344, 18)
    shot_reader = load_rounded_card(SCREENSHOT_DIR / "03_reader_doodle.jpg", 174, 326, 18)
    shot_crop = load_rounded_card(SCREENSHOT_DIR / "05_crop_rotate.jpg", 186, 350, 18)
    shot_sign = load_rounded_card(SCREENSHOT_DIR / "07_sign_pdf.jpg", 174, 326, 18)
    shot_vault = load_rounded_card(SCREENSHOT_DIR / "04_vault_dark.jpg", 204, 382, 20)

    def scene_weight(t: float, start: float, end: float, fade: float = 0.38) -> float:
        if t < start or t > end:
            return 0.0
        w_in = ease_out_cubic((t - start) / fade) if t < start + fade else 1.0
        w_out = ease_out_cubic((end - t) / fade) if t > end - fade else 1.0
        return min(w_in, w_out)

    with tempfile.TemporaryDirectory() as tmp_dir:
        tmp_path = Path(tmp_dir)
        gif_frames: list[Image.Image] = []

        for idx in range(TOTAL_FRAMES):
            t = idx / FPS
            t_norm = t / DURATION_S
            frame = Image.new("RGBA", (WIDTH, HEIGHT), BG_DARK + (255,))
            frame.alpha_composite(make_orb_layer(t_norm))

            # Subtle top saffron progress hairline
            pd = ImageDraw.Draw(frame)
            pd.rectangle((0, 0, WIDTH, 4), fill=(54, 40, 32, 255))
            pd.rectangle((0, 0, int(WIDTH * t_norm), 4), fill=ORANGE_PRIMARY + (255,))

            # Scene 1: Hero Intro (0.0 -> 2.35s)
            w1 = scene_weight(t, 0.0, 2.35, fade=0.35)
            if w1 > 0.01:
                p = ease_out_cubic(min(1.0, t / 0.7))
                y_off = int((1.0 - p) * 26)
                bob = int(math.sin(t * 2.8) * 4)
                paste_alpha(frame, emblem_lg, (WIDTH - emblem_lg.width) // 2, 74 + y_off + bob, w1)
                draw_centered_text(frame, 246 + y_off, "PDF Monk", f_title, TEXT_PRIMARY, w1)
                draw_centered_text(
                    frame,
                    320 + y_off,
                    "Calm Saffron & Liquid Glass · 100% Offline PDF Sanctuary",
                    f_sub,
                    TEXT_SECONDARY,
                    w1,
                )
                draw_centered_pills(
                    frame,
                    378 + y_off,
                    [
                        ("30 Offline Tools", ORANGE_PRIMARY),
                        ("Rust Native Core", AMBER_ACCENT),
                        ("100% Free & Open Source", SUCCESS_EMERALD),
                    ],
                    f_pill,
                    w1,
                )

            # Scene 2: Home Sanctuary & 30 Tools (2.1 -> 4.65s)
            w2 = scene_weight(t, 2.1, 4.65, fade=0.38)
            if w2 > 0.01:
                p = ease_out_cubic(min(1.0, (t - 2.1) / 0.8))
                slide = int((1.0 - p) * 34)
                drift = int((t - 2.1) * 4)
                paste_alpha(frame, shot_home, 470, 82 + slide - drift, w2)
                paste_alpha(frame, shot_tools, 690, 108 + slide + drift, w2)

                ov = Image.new("RGBA", frame.size, (0, 0, 0, 0))
                d = ImageDraw.Draw(ov)
                a = int(255 * w2)
                draw_pill(
                    d, 56, 130, "CALM SAFFRON UI", f_pill,
                    (40, 29, 23, int(225 * w2)), (255, 94, 20, int(190 * w2)), ORANGE_VIBRANT + (a,)
                )
                d.text((56, 186), "30 Tools.\nOne Quiet App.", font=f_head, fill=TEXT_PRIMARY + (a,))
                d.text(
                    (56, 292),
                    "Merge, split, organize, scan,\nconvert, redact & design PDFs\nwith zero cloud uploads.",
                    font=f_sub,
                    fill=TEXT_SECONDARY + (a,),
                    spacing=8,
                )
                frame.alpha_composite(ov)

            # Scene 3: Reader, Touch Crop & Digital Signatures (4.4 -> 6.95s)
            w3 = scene_weight(t, 4.4, 6.95, fade=0.38)
            if w3 > 0.01:
                p = ease_out_cubic(min(1.0, (t - 4.4) / 0.8))
                slide = int((1.0 - p) * 32)
                paste_alpha(frame, shot_reader, 74, 112 + slide, w3)
                paste_alpha(frame, shot_crop, 286, 84 + slide, w3)
                paste_alpha(frame, shot_sign, 506, 112 + slide, w3)

                ov = Image.new("RGBA", frame.size, (0, 0, 0, 0))
                d = ImageDraw.Draw(ov)
                a = int(255 * w3)
                d.text((726, 168), "Read.\nCrop.\nSign.", font=f_head, fill=TEXT_PRIMARY + (a,))
                d.text(
                    (726, 322),
                    "Locked selection\n0°–360° crop\nAES-128 & signs",
                    font=f_sub,
                    fill=TEXT_SECONDARY + (a,),
                    spacing=8,
                )
                frame.alpha_composite(ov)

            # Scene 4: Vault & Outro (6.7 -> 9.0s)
            w4 = scene_weight(t, 6.7, 9.0, fade=0.35)
            if w4 > 0.01:
                p = ease_out_cubic(min(1.0, (t - 6.7) / 0.7))
                slide = int((1.0 - p) * 26)
                paste_alpha(frame, shot_vault, 68, 72 + slide, w4)
                paste_alpha(frame, emblem_sm, 560, 84 + slide, w4)

                ov = Image.new("RGBA", frame.size, (0, 0, 0, 0))
                d = ImageDraw.Draw(ov)
                a = int(255 * w4)
                d.text((342, 214 + slide), "100% Offline. Forever Free.", font=f_head, fill=TEXT_PRIMARY + (a,))
                d.text(
                    (342, 272 + slide),
                    "Your documents never leave your device.\nOpen source on GitHub · Updates on Telegram.",
                    font=f_sub,
                    fill=TEXT_SECONDARY + (a,),
                    spacing=8,
                )
                draw_pill(
                    d, 342, 354 + slide, "github.com/yNeer/Pdf.Monk", f_pill,
                    (40, 29, 23, int(225 * w4)), (255, 94, 20, int(190 * w4)), TEXT_PRIMARY + (a,)
                )
                draw_pill(
                    d, 636, 354 + slide, "@PDFmonk", f_pill,
                    (40, 29, 23, int(225 * w4)), (90, 230, 162, int(190 * w4)), SUCCESS_EMERALD + (a,)
                )
                draw_pill(
                    d, 342, 404 + slide, "Bot: @Pdfmonkbot", f_pill,
                    (40, 29, 23, int(225 * w4)), (255, 169, 77, int(190 * w4)), AMBER_ACCENT + (a,)
                )
                frame.alpha_composite(ov)

            rgb = frame.convert("RGB")
            rgb.save(tmp_path / f"f_{idx:04d}.png")
            # Sample every 3rd frame (8 fps) for a crisp, compact GitHub README GIF
            if idx % 3 == 0:
                gif_img = rgb.resize((640, 360), Image.Resampling.LANCZOS)
                gif_frames.append(gif_img.quantize(colors=96, method=Image.Quantize.MEDIANCUT))

        mp4_out = OUT_DIR / "pdf_monk_showcase.mp4"
        subprocess.run(
            [
                "ffmpeg",
                "-y",
                "-framerate",
                str(FPS),
                "-i",
                str(tmp_path / "f_%04d.png"),
                "-c:v",
                "libx264",
                "-pix_fmt",
                "yuv420p",
                "-preset",
                "medium",
                "-crf",
                "26",
                "-movflags",
                "+faststart",
                str(mp4_out),
            ],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )

        gif_out = OUT_DIR / "pdf_monk_showcase.gif"
        gif_frames[0].save(
            gif_out,
            save_all=True,
            append_images=gif_frames[1:],
            duration=125,  # 8 fps
            loop=0,
            optimize=True,
        )

        print(f"MP4: {mp4_out} ({mp4_out.stat().st_size / 1024:.1f} KB)")
        print(f"GIF: {gif_out} ({gif_out.stat().st_size / 1024:.1f} KB)")


if __name__ == "__main__":
    main()
