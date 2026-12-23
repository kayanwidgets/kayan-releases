#!/usr/bin/env python3
"""Four app-icon candidates for «هدي النبي ﷺ», each also as a one-colour
notification icon, drawn from the same geometry so the mark survives at 24px."""
import math
from PIL import Image, ImageDraw, ImageFilter

S = 512          # app icon size
SS = 4           # supersample factor
GOLD = (201, 162, 39)
GOLD_HI = (240, 214, 140)
GOLD_DEEP = (150, 112, 20)
PURPLE = (43, 23, 69)
PURPLE_L = (74, 43, 122)
OUT = "/workspace/hadith/design/icons/"


def squircle(size, top, bottom):
    img = Image.new("RGB", (size, size), top)
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        d.line([(0, y), (size, y)], fill=c)
    mask = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1],
                                           radius=int(size * 4 * 0.235), fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


# ---------------- motifs: each draws into a unit box 0..1 ----------------
def m_lantern(d, w, col, outline_only=False):
    """فانوس: dome cap, ribbed body, foot, hanging ring"""
    cx = 0.5 * w
    # hanging ring
    d.ellipse([cx - 0.06 * w, 0.02 * w, cx + 0.06 * w, 0.14 * w], outline=col, width=int(0.035 * w))
    # cap
    d.polygon([(cx - 0.20 * w, 0.20 * w), (cx + 0.20 * w, 0.20 * w),
               (cx + 0.13 * w, 0.30 * w), (cx - 0.13 * w, 0.30 * w)], fill=col)
    # body
    d.polygon([(cx - 0.13 * w, 0.30 * w), (cx + 0.13 * w, 0.30 * w),
               (cx + 0.23 * w, 0.72 * w), (cx - 0.23 * w, 0.72 * w)], fill=col)
    # foot
    d.polygon([(cx - 0.26 * w, 0.72 * w), (cx + 0.26 * w, 0.72 * w),
               (cx + 0.20 * w, 0.82 * w), (cx - 0.20 * w, 0.82 * w)], fill=col)
    d.rectangle([cx - 0.10 * w, 0.82 * w, cx + 0.10 * w, 0.88 * w], fill=col)


def m_dome(d, w, col, outline_only=False):
    """قبة ومنارة"""
    cx = 0.5 * w
    # dome
    d.pieslice([cx - 0.30 * w, 0.24 * w, cx + 0.30 * w, 0.84 * w], 180, 360, fill=col)
    d.rectangle([cx - 0.30 * w, 0.54 * w, cx + 0.30 * w, 0.62 * w], fill=col)
    # finial + crescent
    d.rectangle([cx - 0.015 * w, 0.16 * w, cx + 0.015 * w, 0.26 * w], fill=col)
    d.ellipse([cx - 0.055 * w, 0.03 * w, cx + 0.045 * w, 0.15 * w], fill=col)
    d.ellipse([cx - 0.020 * w, 0.045 * w, cx + 0.080 * w, 0.135 * w], fill=(0, 0, 0, 0))
    # minarets
    for sx in (-1, 1):
        x = cx + sx * 0.42 * w
        d.rectangle([x - 0.035 * w, 0.26 * w, x + 0.035 * w, 0.80 * w], fill=col)
        d.polygon([(x - 0.035 * w, 0.26 * w), (x + 0.035 * w, 0.26 * w), (x, 0.12 * w)], fill=col)
    # base
    d.rectangle([cx - 0.44 * w, 0.80 * w, cx + 0.44 * w, 0.88 * w], fill=col)


def m_book(d, w, col, outline_only=False):
    """كتاب مفتوح وهلال فوقه"""
    cx = 0.5 * w
    # crescent
    d.ellipse([cx - 0.17 * w, 0.02 * w, cx + 0.17 * w, 0.34 * w], fill=col)
    d.ellipse([cx - 0.08 * w, 0.06 * w, cx + 0.26 * w, 0.30 * w], fill=(0, 0, 0, 0))
    # open book: two pages meeting in the middle
    d.polygon([(cx - 0.44 * w, 0.56 * w), (cx - 0.02 * w, 0.50 * w),
               (cx - 0.02 * w, 0.86 * w), (cx - 0.44 * w, 0.90 * w)], fill=col)
    d.polygon([(cx + 0.44 * w, 0.56 * w), (cx + 0.02 * w, 0.50 * w),
               (cx + 0.02 * w, 0.86 * w), (cx + 0.44 * w, 0.90 * w)], fill=col)
    d.rectangle([cx - 0.02 * w, 0.50 * w, cx + 0.02 * w, 0.88 * w], fill=col)


def m_beads(d, w, col, outline_only=False):
    """مسبحة: حلقة خرزات وشرابة"""
    cx, cy, r = 0.5 * w, 0.42 * w, 0.30 * w
    n = 9
    for i in range(n):
        a = -math.pi / 2 + 2 * math.pi * i / n
        x, y = cx + r * math.cos(a), cy + r * math.sin(a)
        rr = 0.072 * w
        d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=col)
    # tassel
    d.rectangle([cx - 0.018 * w, cy + r * 0.98, cx + 0.018 * w, 0.80 * w], fill=col)
    d.polygon([(cx - 0.075 * w, 0.80 * w), (cx + 0.075 * w, 0.80 * w),
               (cx + 0.045 * w, 0.94 * w), (cx - 0.045 * w, 0.94 * w)], fill=col)


MOTIFS = [("1-lantern", m_lantern), ("2-dome", m_dome), ("3-book", m_book), ("4-beads", m_beads)]


def app_icon(fn, size=S):
    big = size * SS
    img = squircle(big, PURPLE_L, PURPLE)
    d = ImageDraw.Draw(img)
    pad = int(big * 0.075)
    d.rounded_rectangle([pad, pad, big - pad, big - pad], radius=int(big * 0.19),
                        outline=GOLD, width=int(big * 0.013))
    w = int(big * 0.60)
    off = (big - w) // 2
    layer = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    fn(ImageDraw.Draw(layer), w, (255, 255, 255, 255))
    mask = layer.split()[3]
    # deep-gold shadow a hair below, then the bright gold face
    def paint(col, dx, dy, blur=0.0):
        piece = Image.new("RGBA", (w, w), col + (255,))
        piece.putalpha(mask)
        if blur:
            piece = piece.filter(ImageFilter.GaussianBlur(blur))
        img.paste(piece, (off + dx, off + dy), piece)

    paint(GOLD_DEEP, 0, int(big * 0.012), big * 0.009)   # shadow
    paint(GOLD, 0, 0)                                     # face
    paint(GOLD_HI, 0, -int(big * 0.004))                  # highlight
    return img.resize((size, size), Image.LANCZOS)


def notif_icon(fn, size=108):
    big = size * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    fn(d, int(big * 0.86), (255, 255, 255, 255))
    return img.resize((size, size), Image.LANCZOS)


def sheet():
    cols = []
    for name, fn in MOTIFS:
        cols.append((name, app_icon(fn)))
    return cols


if __name__ == "__main__":
    for name, fn in MOTIFS:
        app_icon(fn).save(OUT + "icon-" + name + ".png")
        notif_icon(fn).save(OUT + "notif-" + name + ".png")
    print("written", OUT)
