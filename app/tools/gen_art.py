#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Renders the decorative artwork: the mosque header, the splash scene, the gold
ornamental divider, the quill, and the frame corners.

Everything is drawn at 3x and downsampled. Output goes to drawable-nodpi (light)
and drawable-night-nodpi (dark) as transparent PNG/WebP.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

SS = 3

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "res")
LIGHT = os.path.join(RES, "drawable-nodpi")
DARK = os.path.join(RES, "drawable-night-nodpi")

PAL = {
    "light": dict(
        body=(0x3A, 0x22, 0x60), edge=(0x8B, 0x6B, 0xC4), glow=(0xC9, 0xA2, 0x27),
        gold=(0xD9, 0xB0, 0x4A), gold_hi=(0xF7, 0xE5, 0xB4), gold_dark=(0x9A, 0x6E, 0x18),
        lantern=(0xE8, 0xC1, 0x6A), sky=None,
    ),
    "dark": dict(
        body=(0x1B, 0x23, 0x40), edge=(0x6E, 0x58, 0xA0), glow=(0xD4, 0xAF, 0x37),
        gold=(0xE8, 0xC1, 0x6A), gold_hi=(0xFF, 0xF1, 0xC9), gold_dark=(0xA8, 0x7C, 0x22),
        lantern=(0xF2, 0xCF, 0x7C), sky=None,
    ),
}


def canvas(w, h):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def dome(d, cx, base_y, w, h, fill):
    """A pointed Islamic dome: a half ellipse with a slight ogive tip."""
    d.ellipse([cx - w / 2, base_y - h, cx + w / 2, base_y + h * 0.18], fill=fill)
    d.polygon([(cx - w * 0.10, base_y - h * 1.02), (cx, base_y - h * 1.24),
               (cx + w * 0.10, base_y - h * 1.02)], fill=fill)


def minaret(d, x, base_y, w, h, fill):
    d.rectangle([x - w / 2, base_y - h, x + w / 2, base_y], fill=fill)
    d.ellipse([x - w * 0.9, base_y - h * 0.62, x + w * 0.9, base_y - h * 0.52], fill=fill)
    d.ellipse([x - w * 0.9, base_y - h * 0.95, x + w * 0.9, base_y - h * 0.87], fill=fill)
    dome(d, x, base_y - h, w * 1.5, h * 0.16, fill)
    d.polygon([(x - w * 0.06, base_y - h * 1.18), (x, base_y - h * 1.34),
               (x + w * 0.06, base_y - h * 1.18)], fill=fill)


def mosque(w, h, pal, alpha=255):
    """Skyline of domes and minarets, transparent above the roofline."""
    img = canvas(w * SS, h * SS)
    d = ImageDraw.Draw(img)
    W, H = img.size
    body = pal["body"] + (alpha,)
    shade = tuple(max(0, c - 12) for c in pal["body"]) + (alpha,)
    base = int(H * 1.02)

    # wings either side of the hall
    d.rectangle([W * 0.08, base - H * 0.30, W * 0.34, base], fill=body)
    d.rectangle([W * 0.66, base - H * 0.30, W * 0.92, base], fill=body)
    # arcade arches on the wings
    for i in range(3):
        for x0 in (0.13, 0.71):
            x = W * (x0 + i * 0.075)
            d.ellipse([x - W * 0.022, base - H * 0.22, x + W * 0.022, base - H * 0.04],
                      fill=shade)
    # main hall
    d.rectangle([W * 0.30, base - H * 0.46, W * 0.70, base], fill=body)
    dome(d, W * 0.50, base - H * 0.46, W * 0.40, H * 0.30, body)
    # side domes sitting on the wings
    dome(d, W * 0.27, base - H * 0.30, W * 0.20, H * 0.16, body)
    dome(d, W * 0.73, base - H * 0.30, W * 0.20, H * 0.16, body)
    # minarets
    minaret(d, W * 0.10, base - H * 0.26, W * 0.030, H * 0.72, body)
    minaret(d, W * 0.90, base - H * 0.26, W * 0.030, H * 0.72, body)
    # crescent finial on the main dome
    cy = base - H * 0.46 - H * 0.30 - H * 0.055
    d.ellipse([W * 0.50 - W * 0.026, cy - H * 0.05, W * 0.50 + W * 0.026, cy + H * 0.05],
              fill=body)
    d.ellipse([W * 0.50 - W * 0.004, cy - H * 0.056, W * 0.50 + W * 0.046, cy + H * 0.044],
              fill=(0, 0, 0, 0))
    # a thin lit edge so the silhouette reads as an illustration
    edge = img.split()[3].filter(ImageFilter.GaussianBlur(W * 0.002))
    glow = Image.new("RGBA", img.size, pal["edge"] + (0,))
    glow.putalpha(edge.point(lambda v: int(v * 0.30)))
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.alpha_composite(glow, dest=(0, int(-H * 0.004)))
    out.alpha_composite(img)
    return out.resize((w, h), Image.LANCZOS)


def lantern(h, pal, glow=True):
    """Hanging lantern: chain, cap, glass body, base."""
    w = int(h * 0.62)
    img = canvas(w * SS, h * SS)
    d = ImageDraw.Draw(img)
    W, H = img.size
    gold = pal["gold"] + (255,)
    hi = pal["gold_hi"] + (255,)
    d.line([(W / 2, 0), (W / 2, H * 0.10)], fill=gold, width=int(W * 0.035))
    d.polygon([(W * 0.30, H * 0.10), (W * 0.70, H * 0.10), (W * 0.62, H * 0.20),
               (W * 0.38, H * 0.20)], fill=gold)
    d.polygon([(W * 0.24, H * 0.22), (W * 0.76, H * 0.22), (W * 0.66, H * 0.74),
               (W * 0.34, H * 0.74)], fill=pal["lantern"] + (235,))
    d.polygon([(W * 0.34, H * 0.74), (W * 0.66, H * 0.74), (W * 0.60, H * 0.84),
               (W * 0.40, H * 0.84)], fill=gold)
    d.ellipse([W * 0.42, H * 0.84, W * 0.58, H * 0.92], fill=gold)
    # glass highlight
    d.polygon([(W * 0.30, H * 0.26), (W * 0.38, H * 0.26), (W * 0.34, H * 0.70),
               (W * 0.28, H * 0.70)], fill=(255, 255, 255, 90))
    img = img.resize((w, h), Image.LANCZOS)
    if glow:
        g = Image.new("RGBA", img.size, (0, 0, 0, 0))
        gd = ImageDraw.Draw(g)
        gd.ellipse([w * 0.22, h * 0.24, w * 0.78, h * 0.80], fill=pal["gold"] + (70,))
        g = g.filter(ImageFilter.GaussianBlur(h * 0.06))
        g.alpha_composite(img)
        img = g
    return img


def divider(w, pal, thickness=3):
    """Gold rule with a central diamond and small flourishes."""
    h = max(12, int(w * 0.045))
    img = canvas(w * SS, h * SS)
    d = ImageDraw.Draw(img)
    W, H = img.size
    gold = pal["gold"] + (255,)
    hi = pal["gold_hi"] + (255,)
    y = H / 2
    t = max(2, int(H * 0.06))
    d.line([(W * 0.02, y), (W * 0.40, y)], fill=gold, width=t)
    d.line([(W * 0.60, y), (W * 0.98, y)], fill=gold, width=t)
    cx = W / 2
    r = H * 0.22
    d.polygon([(cx, y - r), (cx + r * 1.5, y), (cx, y + r), (cx - r * 1.5, y)], fill=gold)
    d.polygon([(cx, y - r * 0.55), (cx + r * 0.8, y), (cx, y + r * 0.55), (cx - r * 0.8, y)],
              fill=hi)
    for dx in (-W * 0.42, W * 0.42):
        d.ellipse([cx + dx - r * 0.45, y - r * 0.45, cx + dx + r * 0.45, y + r * 0.45],
                  fill=gold)
    return img.resize((w, h), Image.LANCZOS)


def quill(w, h, pal):
    """A feather quill leaning into the corner."""
    img = canvas(w * SS, h * SS)
    d = ImageDraw.Draw(img)
    W, H = img.size
    shaft = pal["gold"] + (255,)
    body = pal["gold_hi"] + (200,)
    # spine
    d.line([(W * 0.85, H * 0.10), (W * 0.30, H * 0.92)], fill=shaft, width=int(W * 0.02))
    # barbs, drawn as two lobed outlines either side of the spine
    for side in (-1, 1):
        pts = []
        for i in range(24):
            t = i / 23.0
            x = W * (0.85 - 0.55 * t)
            y = H * (0.10 + 0.82 * t)
            nx = 0.82 * side * W * 0.055 * math.sin(math.pi * min(1.0, t * 1.15))
            pts.append((x + nx, y - abs(nx) * 0.35))
        for i in range(23, -1, -1):
            t = i / 23.0
            x = W * (0.85 - 0.55 * t)
            y = H * (0.10 + 0.82 * t)
            pts.append((x, y))
        d.polygon(pts, fill=body)
    return img.resize((w, h), Image.LANCZOS)


def frame(w, h, pal, inset=6):
    """Thin double gold frame with corner flourishes, for the hadith card."""
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    gold = pal["gold"] + (170,)
    d.rectangle([inset, inset, w - inset, h - inset], outline=gold, width=2)
    d.rectangle([inset + 6, inset + 6, w - inset - 6, h - inset - 6],
                outline=pal["gold"] + (80,), width=1)
    r = 10
    for (cx, cy) in ((inset + 10, inset + 10), (w - inset - 10, inset + 10),
                     (inset + 10, h - inset - 10), (w - inset - 10, h - inset - 10)):
        d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)],
                  fill=pal["gold"] + (190,))
    return img


def splash_scene(w, h, pal):
    """Full splash art: night sky, crescent, lanterns, mosque, gold frame."""
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    # sky glow behind the mosque
    sky = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sky)
    sd.ellipse([w * 0.10, h * 0.10, w * 0.90, h * 0.62], fill=pal["edge"] + (70,))
    sky = sky.filter(ImageFilter.GaussianBlur(w * 0.05))
    img.alpha_composite(sky)
    # crescent
    cr = int(w * 0.10)
    cx, cy = int(w * 0.50), int(h * 0.16)
    cres = canvas(cr * 4, cr * 4)
    cd = ImageDraw.Draw(cres)
    cd.ellipse([cr * 0.6, cr * 0.6, cr * 3.4, cr * 3.4], fill=pal["gold_hi"] + (235,))
    cd.ellipse([cr * 1.5, cr * 0.2, cr * 4.2, cr * 2.9], fill=(0, 0, 0, 0))
    img.alpha_composite(cres.resize((cr * 2, cr * 2), Image.LANCZOS), (cx - cr, cy - cr))
    # stars
    for (sx, sy, sr) in ((0.24, 0.10, 0.006), (0.74, 0.08, 0.005), (0.82, 0.20, 0.004),
                         (0.18, 0.24, 0.004)):
        d.ellipse([w * (sx - sr), h * (sy - sr), w * (sx + sr), h * (sy + sr)],
                  fill=pal["gold_hi"] + (200,))
    # mosque
    mh = int(h * 0.42)
    m = mosque(w, mh, pal, alpha=255)
    img.alpha_composite(m, (0, h - mh))
    # lanterns hanging either side
    lh = int(h * 0.20)
    lan = lantern(lh, pal)
    img.alpha_composite(lan, (int(w * 0.06), int(h * 0.04)))
    img.alpha_composite(lan, (int(w * 0.80), int(h * 0.09)))
    # gold frame
    fr = frame(w, h, pal, inset=8)
    img.alpha_composite(fr)
    return img


def main():
    os.makedirs(LIGHT, exist_ok=True)
    os.makedirs(DARK, exist_ok=True)
    for variant, folder in (("light", LIGHT), ("dark", DARK)):
        pal = PAL[variant]
        mosque(1080, 620, pal).save(os.path.join(folder, "art_mosque.png"))
        lantern(320, pal).save(os.path.join(folder, "art_lantern.png"))
        divider(720, pal).save(os.path.join(folder, "art_divider.png"))
        quill(220, 220, pal).save(os.path.join(folder, "art_quill.png"))
        frame(360, 520, pal).save(os.path.join(folder, "art_frame.png"))
        splash_scene(1080, 1920, pal).save(os.path.join(folder, "art_splash.png"))
    print("art written")


if __name__ == "__main__":
    main()
