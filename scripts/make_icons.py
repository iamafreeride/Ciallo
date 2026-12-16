#!/usr/bin/env python3
"""Generate the launcher icons: a white speech bubble with the requested kaomoji on red."""
from PIL import Image, ImageDraw, ImageFont
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXT = "༼ つ ◕‿◕ ༽つ"
RED = (227, 59, 46, 255)
WHITE = (255, 255, 255, 255)
INK = (42, 30, 26, 255)
CANVAS = 2048

BASE_FONT = r"C:\Windows\Fonts\msgothic.ttc"
TIBETAN_FONT = r"C:\Windows\Fonts\himalaya.ttf"


def render_text(font_size=180):
    base = ImageFont.truetype(BASE_FONT, font_size)
    tibetan = ImageFont.truetype(TIBETAN_FONT, font_size)
    image = Image.new("RGBA", (2600, 760), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    x = 100.0
    baseline = 480
    for char in TEXT:
        font = tibetan if 0x0F00 <= ord(char) <= 0x0FFF else base
        if char == " ":
            x += base.getlength(char) * 1.1
            continue
        draw.text((x, baseline), char, font=font, fill=INK, anchor="ls")
        x += font.getlength(char) + 2.0
    return image.crop(image.getbbox())


TEXT_IMAGE = render_text()


def draw_bubble_art():
    """Transparent layer containing only the white speech bubble and kaomoji."""
    art = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    draw = ImageDraw.Draw(art)

    x0, y0 = int(CANVAS * 0.075), int(CANVAS * 0.215)
    x1, y1 = int(CANVAS * 0.925), int(CANVAS * 0.605)
    radius = int(CANVAS * 0.105)
    draw.rounded_rectangle([x0, y0, x1, y1], radius=radius, fill=WHITE)

    tail = [
        (int(CANVAS * 0.200), int(CANVAS * 0.575)),
        (int(CANVAS * 0.170), int(CANVAS * 0.745)),
        (int(CANVAS * 0.360), int(CANVAS * 0.590)),
    ]
    draw.polygon(tail, fill=WHITE)
    draw.ellipse([
        int(CANVAS * 0.175), int(CANVAS * 0.545),
        int(CANVAS * 0.260), int(CANVAS * 0.615),
    ], fill=WHITE)

    target_width = int(CANVAS * 0.75)
    target_height = int(TEXT_IMAGE.height * target_width / TEXT_IMAGE.width)
    text_layer = TEXT_IMAGE.resize((target_width, target_height), Image.LANCZOS)
    art.alpha_composite(text_layer, ((CANVAS - target_width) // 2,
                                     int((y0 + y1) / 2 - target_height / 2)))
    return art


BUBBLE_ART = draw_bubble_art()


def legacy_icon(round_shape):
    image = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    if round_shape:
        draw.ellipse([0, 0, CANVAS - 1, CANVAS - 1], fill=RED)
    else:
        draw.rounded_rectangle([0, 0, CANVAS - 1, CANVAS - 1],
                               radius=int(CANVAS * 0.21), fill=RED)
    image.alpha_composite(BUBBLE_ART)
    return image


def adaptive_foreground():
    """Keep the art inside the adaptive-icon safe zone."""
    image = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    scale = 0.68
    scaled = BUBBLE_ART.resize((int(CANVAS * scale), int(CANVAS * scale)),
                               Image.LANCZOS)
    image.alpha_composite(scaled, ((CANVAS - scaled.width) // 2,
                                   (CANVAS - scaled.height) // 2))
    return image.resize((432, 432), Image.LANCZOS)


def main():
    square = legacy_icon(False)
    round_icon = legacy_icon(True)

    densities = [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                 ("xxhdpi", 144), ("xxxhdpi", 192)]
    for density, size in densities:
        out_dir = os.path.join(ROOT, "res", "mipmap-" + density)
        os.makedirs(out_dir, exist_ok=True)
        square.resize((size, size), Image.LANCZOS).save(
            os.path.join(out_dir, "ic_launcher.png"), "PNG")
        round_icon.resize((size, size), Image.LANCZOS).save(
            os.path.join(out_dir, "ic_launcher_round.png"), "PNG")

    foreground_dir = os.path.join(ROOT, "res", "drawable-xxxhdpi")
    os.makedirs(foreground_dir, exist_ok=True)
    foreground = adaptive_foreground()
    foreground.save(os.path.join(foreground_dir, "ic_launcher_foreground.png"), "PNG")

    square.resize((512, 512), Image.LANCZOS).save(
        os.path.join(ROOT, "icon-preview.png"), "PNG")
    round_icon.resize((512, 512), Image.LANCZOS).save(
        os.path.join(ROOT, "icon-round-preview.png"), "PNG")

    adaptive_preview = Image.new("RGBA", (512, 512), RED)
    fg = foreground.resize((512, 512), Image.LANCZOS)
    adaptive_preview.alpha_composite(fg)
    adaptive_preview.save(os.path.join(ROOT, "icon-adaptive-preview.png"), "PNG")
    print("launcher icons generated")


if __name__ == "__main__":
    main()
