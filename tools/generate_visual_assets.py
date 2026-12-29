#!/usr/bin/env python3
"""Generate original, lightweight stadium backdrops for DK26."""
from pathlib import Path
import math
import random
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/assets/textures"
OUT.mkdir(parents=True, exist_ok=True)

THEMES = {
    "classic": {
        "sky": (8, 22, 34), "glow": (27, 63, 73), "stand": (19, 34, 43),
        "seat": [(22, 82, 64), (42, 112, 83), (180, 143, 48)],
        "pitch": (24, 112, 59), "light": (244, 226, 180), "accent": (73, 196, 126),
    },
    "royal": {
        "sky": (5, 10, 34), "glow": (25, 47, 104), "stand": (12, 21, 54),
        "seat": [(29, 56, 126), (60, 82, 157), (181, 146, 66)],
        "pitch": (19, 92, 54), "light": (206, 226, 255), "accent": (236, 187, 75),
    },
    "africa": {
        "sky": (9, 24, 18), "glow": (65, 83, 38), "stand": (23, 42, 27),
        "seat": [(27, 111, 54), (207, 155, 36), (158, 47, 36)],
        "pitch": (22, 117, 51), "light": (255, 234, 177), "accent": (237, 188, 54),
    },
    "neon": {
        "sky": (8, 13, 32), "glow": (30, 47, 91), "stand": (14, 25, 51),
        "seat": [(16, 136, 164), (89, 47, 145), (195, 60, 156)],
        "pitch": (16, 87, 72), "light": (166, 246, 255), "accent": (204, 93, 232),
    },
    "sunset": {
        "sky": (54, 22, 30), "glow": (155, 69, 39), "stand": (46, 26, 29),
        "seat": [(135, 47, 37), (181, 82, 38), (190, 128, 51)],
        "pitch": (31, 104, 58), "light": (255, 205, 145), "accent": (238, 128, 69),
    },
}

W, H = 1600, 900

def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

def make_scene(name, cfg):
    random.seed(2026 + sum(ord(c) for c in name))
    image = Image.new("RGB", (W, H))
    pixels = image.load()
    horizon = 515

    # Atmospheric sky gradient with a soft light source.
    for y in range(H):
        t = min(1.0, y / max(1, horizon))
        row = mix(cfg["sky"], cfg["glow"], min(1.0, t * 0.68))
        for x in range(W):
            dx = (x - W * 0.5) / (W * 0.72)
            dy = (y - H * 0.30) / (H * 0.62)
            bloom = max(0.0, 1.0 - math.sqrt(dx * dx + dy * dy)) * 0.18
            pixels[x, y] = tuple(min(255, int(c + 120 * bloom)) for c in row)

    draw = ImageDraw.Draw(image, "RGBA")

    # Roof structure and grandstands.
    draw.polygon([(0, 260), (210, 205), (1390, 205), (1600, 260),
                  (1600, 585), (0, 585)], fill=(*cfg["stand"], 255))
    draw.polygon([(0, 250), (250, 178), (1350, 178), (1600, 250),
                  (1600, 292), (0, 292)], fill=(6, 12, 21, 245))
    draw.line([(0, 252), (250, 180), (1350, 180), (1600, 252)],
              fill=(*cfg["light"], 180), width=7)

    # Layered seating decks with thousands of restrained, readable seat lights.
    for row in range(8):
        y0 = 300 + row * 32
        y1 = y0 + 23
        inset = int(18 + row * 7)
        draw.polygon([(inset, y0), (W - inset, y0), (W - inset - 12, y1),
                      (inset + 12, y1)], fill=(*mix(cfg["stand"], cfg["glow"], row / 18), 255))
        for col in range(110):
            x = random.randint(inset + 10, W - inset - 10)
            y = random.randint(y0 + 3, y1 - 2)
            color = random.choice(cfg["seat"])
            draw.ellipse((x, y, x + 3, y + 3), fill=(*color, random.randint(100, 225)))

    # A thin LED ribbon wraps the stadium.
    for band in range(3):
        y = 575 + band * 15
        draw.rectangle((0, y, W, y + 6), fill=(*cfg["accent"], 150 - band * 32))
    draw.polygon([(0, 620), (W, 620), (W, 680), (0, 680)], fill=(5, 13, 16, 205))

    # Floodlights and their glow.
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for fx, fy in [(100, 238), (340, 205), (1260, 205), (1500, 238)]:
        radius = 90
        gd.ellipse((fx-radius, fy-radius, fx+radius, fy+radius),
                   fill=(*cfg["light"], 30))
        gd.ellipse((fx-13, fy-13, fx+13, fy+13), fill=(*cfg["light"], 255))
        gd.ellipse((fx-5, fy-5, fx+5, fy+5), fill=(255, 255, 255, 255))
        gd.line((fx, fy+15, fx-35, 310), fill=(*cfg["light"], 90), width=3)
    glow = glow.filter(ImageFilter.GaussianBlur(35))
    image = Image.alpha_composite(image.convert("RGBA"), glow)
    draw = ImageDraw.Draw(image, "RGBA")

    # Perspective pitch foreground with alternating mowing strips.
    pitch_top = 660
    draw.polygon([(0, pitch_top), (W, pitch_top), (W, H), (0, H)],
                 fill=(*cfg["pitch"], 255))
    for stripe in range(10):
        x0 = stripe * W / 10
        x1 = (stripe + 1) * W / 10
        shade = 1.13 if stripe % 2 == 0 else 0.91
        c = tuple(max(0, min(255, int(v * shade))) for v in cfg["pitch"])
        draw.polygon([(x0, pitch_top), (x1, pitch_top), (x1, H), (x0, H)],
                     fill=(*c, 150))
    line = (235, 245, 224, 185)
    draw.line([(0, 704), (W, 704)], fill=line, width=4)
    draw.line([(800, 660), (800, 900)], fill=(235, 245, 224, 120), width=3)
    draw.ellipse((625, 690, 975, 830), outline=(235, 245, 224, 135), width=4)
    draw.polygon([(505, 660), (1095, 660), (1180, 900), (420, 900)],
                 outline=(235, 245, 224, 95), width=4)
    draw.line([(0, 850), (1600, 850)], fill=(255, 255, 255, 42), width=3)

    # Restrained vignetting increases contrast behind interface panels.
    vignette = Image.new("L", (W, H), 0)
    vp = vignette.load()
    for y in range(H):
        for x in range(W):
            dx = abs(x - W/2) / (W/2)
            dy = abs(y - H/2) / (H/2)
            vp[x, y] = int(min(115, (dx * dx + dy * dy) * 36))
    dark = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    dark.putalpha(vignette)
    image = Image.alpha_composite(image, dark)
    image.convert("RGB").save(OUT / f"stadium_{name}.jpg", quality=88,
                              optimize=True, progressive=True)

def main():
    for name, config in THEMES.items():
        make_scene(name, config)
        print(f"Generated {OUT / f'stadium_{name}.jpg'}")
    print("Generated five original DK26 stadium backdrops.")

if __name__ == "__main__":
    main()
