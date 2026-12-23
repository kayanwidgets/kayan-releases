#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Renders the 3D icon set and the mono silhouettes used for tinting.

Every icon is drawn at 4x and downsampled, on a transparent canvas, and saved
as its own WebP file: light variant in drawable-nodpi, dark in
drawable-night-nodpi, mono silhouettes in drawable-nodpi (tinted in code).
"""
import math
import os

from PIL import Image, ImageChops, ImageDraw, ImageFilter

SS = 4
SIZE = 256
C = SIZE * SS

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "res")
LIGHT_DIR = os.path.join(RES, "drawable-nodpi")
DARK_DIR = os.path.join(RES, "drawable-night-nodpi")

PALETTE = {
    "light": dict(
        gold=(0xDD, 0xAE, 0x3F), gold_dark=(0x8A, 0x5F, 0x12), gold_hi=(0xF9, 0xE7, 0xAE),
        purple=(0x7C, 0x51, 0xB8), purple_dark=(0x3A, 0x20, 0x63), purple_hi=(0xB6, 0x93, 0xE2),
        teal=(0x2F, 0xC4, 0xB4), ivory=(0xFD, 0xF8, 0xEE), ivory_dark=(0xE2, 0xD5, 0xC0),
        shadow=(20, 12, 40),
    ),
    "dark": dict(
        gold=(0xF5, 0xD9, 0x82), gold_dark=(0xB8, 0x8C, 0x28), gold_hi=(0xFF, 0xF6, 0xD6),
        purple=(0x9B, 0x76, 0xD8), purple_dark=(0x46, 0x2A, 0x78), purple_hi=(0xCE, 0xB4, 0xF2),
        teal=(0x4F, 0xE3, 0xD2), ivory=(0xF4, 0xEE, 0xE2), ivory_dark=(0xD3, 0xC5, 0xB2),
        shadow=(0, 0, 0),
    ),
}


def canvas():
    return Image.new("RGBA", (C, C), (0, 0, 0, 0))


def mask():
    return Image.new("L", (C, C), 0)


def linear(size, c1, c2, vertical=True):
    img = Image.new("RGB", size, c1)
    d = ImageDraw.Draw(img)
    n = size[1] if vertical else size[0]
    for i in range(n):
        t = i / max(1, n - 1)
        col = tuple(int(c1[k] + (c2[k] - c1[k]) * t) for k in range(3))
        if vertical:
            d.line([(0, i), (size[0], i)], fill=col)
        else:
            d.line([(i, 0), (i, size[1])], fill=col)
    return img


def metal(size, c1, c2, hi):
    """Gold-ish gradient with a diagonal specular band."""
    base = linear(size, c1, c2, vertical=True)
    band = Image.new("L", size, 0)
    d = ImageDraw.Draw(band)
    d.line([(0, int(size[1] * 0.30)), (size[0], int(size[1] * 0.10))],
           fill=140, width=int(size[1] * 0.16))
    band = band.filter(ImageFilter.GaussianBlur(size[1] * 0.03))
    hi_img = Image.new("RGB", size, hi)
    return Image.composite(hi_img, base, band)


def paint(img, m, color_img):
    img.paste(color_img, (0, 0), m)


def shade(img, m, color, alpha=70, offset=(0, 0), blur=0):
    layer = Image.new("RGBA", img.size, color + (0,))
    a = m.point(lambda v: int(v * alpha / 255))
    if blur:
        a = a.filter(ImageFilter.GaussianBlur(blur))
    layer.putalpha(a)
    img.alpha_composite(layer, dest=(offset[0], offset[1]))


def drop_shadow(img, m, pal, blur=22, dy=14, alpha=110):
    a = m.filter(ImageFilter.GaussianBlur(blur * SS / 4))
    a = a.point(lambda v: int(v * alpha / 255))
    layer = Image.new("RGBA", img.size, pal["shadow"] + (0,))
    layer.putalpha(a)
    img.alpha_composite(layer, dest=(0, int(dy * SS / 4)))


def gloss(img, m, strength=150):
    g = Image.new("L", img.size, 0)
    d = ImageDraw.Draw(g)
    d.ellipse([-C * 0.2, -C * 0.55, C * 1.2, C * 0.55], fill=strength)
    g = g.filter(ImageFilter.GaussianBlur(C * 0.02))
    g = Image.composite(g, Image.new("L", img.size, 0), m)
    layer = Image.new("RGBA", img.size, (255, 255, 255, 0))
    layer.putalpha(g)
    img.alpha_composite(layer)


def outline(img, alpha=70, color=(46, 26, 70)):
    """A thin dark rim so pale icons keep their shape on a pale background."""
    a = img.split()[3]
    edge = ImageChops.subtract(a, a.filter(ImageFilter.MinFilter(3)))
    layer = Image.new("RGBA", img.size, color + (0,))
    layer.putalpha(edge.point(lambda v: int(v * alpha / 255)))
    img.alpha_composite(layer)


def circle(d, cx, cy, r, fill=255):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=fill)


def rr(d, box, r, fill=255):
    d.rounded_rectangle(box, radius=r, fill=fill)


def shape_from(fn):
    m = mask()
    fn(ImageDraw.Draw(m))
    return m


# ---------------------------------------------------------------- 3D icons

def ic_search(pal):
    img = canvas()
    cx, cy, R, r = C * 0.42, C * 0.40, C * 0.27, C * 0.20
    full = mask()
    ImageDraw.Draw(full).ellipse([cx - R, cy - R, cx + R, cy + R], fill=255)
    drop_shadow(img, full, pal, blur=26, dy=16)
    glass = mask()
    ImageDraw.Draw(glass).ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    paint(img, glass, linear((C, C), pal["purple_hi"], pal["purple_dark"]))
    gloss(img, glass, 110)
    ring = mask()
    rd = ImageDraw.Draw(ring)
    rd.ellipse([cx - R, cy - R, cx + R, cy + R], fill=255)
    rd.ellipse([cx - r, cy - r, cx + r, cy + r], fill=0)
    paint(img, ring, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    hm = mask()
    hd = ImageDraw.Draw(hm)
    hd.line([(cx + R * 0.60, cy + R * 0.60), (C * 0.80, C * 0.80)],
            fill=255, width=int(C * 0.10))
    hd.ellipse([cx + R * 0.60 - C * 0.05, cy + R * 0.60 - C * 0.05,
                cx + R * 0.60 + C * 0.05, cy + R * 0.60 + C * 0.05], fill=255)
    paint(img, hm, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    return img


def ic_book(pal):
    """Open book."""
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    left = [(C * 0.10, C * 0.30), (C * 0.50, C * 0.24), (C * 0.50, C * 0.80), (C * 0.10, C * 0.74)]
    right = [(C * 0.90, C * 0.30), (C * 0.50, C * 0.24), (C * 0.50, C * 0.80), (C * 0.90, C * 0.74)]
    d.polygon(left, fill=255)
    d.polygon(right, fill=255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, linear((C, C), pal["ivory"], pal["ivory_dark"]))
    # page lines
    ink = ImageDraw.Draw(img)
    for i in range(4):
        y = C * (0.38 + i * 0.09)
        ink.line([(C * 0.17, y + C * 0.03), (C * 0.45, y)], fill=(120, 96, 60, 190), width=int(C * 0.014))
        ink.line([(C * 0.55, y), (C * 0.83, y + C * 0.03)], fill=(120, 96, 60, 190), width=int(C * 0.014))
    # cover edges
    edge = mask()
    ed = ImageDraw.Draw(edge)
    ed.line(left + [left[0]], fill=255, width=int(C * 0.02))
    ed.line(right + [right[0]], fill=255, width=int(C * 0.02))
    paint(img, edge, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    # spine
    spine = mask()
    ImageDraw.Draw(spine).polygon([(C * 0.47, C * 0.24), (C * 0.53, C * 0.24),
                                   (C * 0.53, C * 0.80), (C * 0.47, C * 0.80)], fill=255)
    paint(img, spine, linear((C, C), pal["purple"], pal["purple_dark"]))
    gloss(img, m, 90)
    return img


def _closed_book(pal, cover_a, cover_b, ornament):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    box = [C * 0.22, C * 0.14, C * 0.80, C * 0.86]
    rr(d, box, C * 0.07, 255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, linear((C, C), cover_a, cover_b, vertical=False))
    # spine
    sp = mask()
    rr(ImageDraw.Draw(sp), [C * 0.22, C * 0.14, C * 0.33, C * 0.86], C * 0.05, 255)
    paint(img, sp, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    # gold frame
    fr = mask()
    fd = ImageDraw.Draw(fr)
    fd.rounded_rectangle([C * 0.38, C * 0.24, C * 0.72, C * 0.76], radius=C * 0.04,
                         outline=255, width=int(C * 0.018))
    paint(img, fr, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    ornament(ImageDraw.Draw(img))
    gloss(img, m, 110)
    return img


def ic_bukhari(pal):
    def orn(d):
        cx, cy, r = C * 0.55, C * 0.50, C * 0.085
        pts = []
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            rad = r if i % 2 == 0 else r * 0.45
            pts.append((cx + rad * math.cos(a), cy + rad * math.sin(a)))
        d.polygon(pts, fill=pal["gold_hi"] + (255,))
    return _closed_book(pal, pal["purple"], pal["purple_dark"], orn)


def ic_muslim(pal):
    def orn(d):
        cx, cy, r = C * 0.55, C * 0.50, C * 0.09
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=pal["gold_hi"] + (255,))
        d.ellipse([cx - r * 0.35, cy - r * 1.05, cx + r * 1.05, cy + r * 0.35],
                  fill=pal["teal"] + (255,))
    return _closed_book(pal, pal["teal"], pal["purple_dark"], orn)


def ic_fav(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    cx, cy = C * 0.5, C * 0.52
    s = C * 0.30
    d.ellipse([cx - s, cy - s * 1.05, cx, cy + s * 0.15], fill=255)
    d.ellipse([cx, cy - s * 1.05, cx + s, cy + s * 0.15], fill=255)
    d.polygon([(cx - s * 0.98, cy - s * 0.18), (cx + s * 0.98, cy - s * 0.18),
               (cx, cy + s * 1.35)], fill=255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, linear((C, C), pal["purple_hi"], pal["purple_dark"]))
    gloss(img, m, 170)
    return img


def ic_today(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    rr(d, [C * 0.14, C * 0.18, C * 0.78, C * 0.86], C * 0.10, 255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, linear((C, C), pal["ivory"], pal["ivory_dark"]))
    head = mask()
    rr(ImageDraw.Draw(head), [C * 0.14, C * 0.18, C * 0.78, C * 0.40], C * 0.10, 255)
    paint(img, head, linear((C, C), pal["purple"], pal["purple_dark"]))
    # rings
    rings = mask()
    rd = ImageDraw.Draw(rings)
    for x in (C * 0.30, C * 0.62):
        rd.rounded_rectangle([x - C * 0.035, C * 0.10, x + C * 0.035, C * 0.26],
                             radius=C * 0.035, fill=255)
    paint(img, rings, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    # clock
    cl = mask()
    cd = ImageDraw.Draw(cl)
    ccx, ccy, cr = C * 0.72, C * 0.70, C * 0.22
    cd.ellipse([ccx - cr, ccy - cr, ccx + cr, ccy + cr], fill=255)
    drop_shadow(img, cl, pal, blur=14, dy=8, alpha=90)
    paint(img, cl, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    hands = ImageDraw.Draw(img)
    hands.line([(ccx, ccy), (ccx, ccy - cr * 0.55)], fill=(60, 40, 15, 255), width=int(C * 0.018))
    hands.line([(ccx, ccy), (ccx + cr * 0.42, ccy)], fill=(60, 40, 15, 255), width=int(C * 0.018))
    gloss(img, m, 80)
    return img


def ic_bell(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    cx = C * 0.5
    d.polygon([(cx - C * 0.26, C * 0.66), (cx - C * 0.20, C * 0.30),
               (cx, C * 0.18), (cx + C * 0.20, C * 0.30), (cx + C * 0.26, C * 0.66)], fill=255)
    d.ellipse([cx - C * 0.26, C * 0.58, cx + C * 0.26, C * 0.74], fill=255)
    d.rounded_rectangle([cx - C * 0.30, C * 0.64, cx + C * 0.30, C * 0.70],
                        radius=C * 0.03, fill=255)
    d.ellipse([cx - C * 0.05, C * 0.70, cx + C * 0.05, C * 0.80], fill=255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    gloss(img, m, 150)
    return img


def ic_gear(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    cx = cy = C * 0.5
    teeth = 8
    r_out, r_in = C * 0.36, C * 0.28
    pts = []
    for i in range(teeth * 4):
        a = i * math.pi / (teeth * 2)
        r = r_out if (i // 2) % 2 == 0 else r_in
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    d.polygon(pts, fill=255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    hole = mask()
    ImageDraw.Draw(hole).ellipse([cx - C * 0.15, cy - C * 0.15, cx + C * 0.15, cy + C * 0.15], fill=255)
    img.paste(Image.new("RGBA", (C, C), (0, 0, 0, 0)), (0, 0), hole)
    inner = mask()
    ImageDraw.Draw(inner).ellipse([cx - C * 0.12, cy - C * 0.12, cx + C * 0.12, cy + C * 0.12], fill=255)
    paint(img, inner, linear((C, C), pal["purple"], pal["purple_dark"]))
    gloss(img, m, 90)
    return img


def ic_share(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    d.polygon([(C * 0.14, C * 0.52), (C * 0.86, C * 0.20), (C * 0.56, C * 0.84)], fill=255)
    drop_shadow(img, m, pal, blur=24, dy=14)
    paint(img, m, linear((C, C), pal["purple_hi"], pal["purple_dark"]))
    fold = mask()
    ImageDraw.Draw(fold).polygon([(C * 0.14, C * 0.52), (C * 0.86, C * 0.20), (C * 0.56, C * 0.52)], fill=255)
    paint(img, fold, linear((C, C), pal["ivory"], pal["purple_hi"]))
    gloss(img, m, 110)
    return img


def ic_copy(pal):
    img = canvas()
    back = mask()
    rr(ImageDraw.Draw(back), [C * 0.16, C * 0.16, C * 0.66, C * 0.70], C * 0.08, 255)
    paint(img, back, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    front = mask()
    rr(ImageDraw.Draw(front), [C * 0.32, C * 0.30, C * 0.84, C * 0.84], C * 0.08, 255)
    drop_shadow(img, front, pal, blur=18, dy=10)
    paint(img, front, linear((C, C), pal["ivory"], pal["ivory_dark"]))
    lines = mask()
    ld = ImageDraw.Draw(lines)
    for i in range(3):
        y = C * (0.44 + i * 0.11)
        ld.line([(C * 0.40, y), (C * 0.76, y)], fill=255, width=int(C * 0.02))
    paint(img, lines, linear((C, C), pal["purple"], pal["purple_dark"]))
    gloss(img, front, 70)
    return img


def ic_info(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    d.ellipse([C * 0.14, C * 0.14, C * 0.86, C * 0.86], fill=255)
    drop_shadow(img, m, pal, blur=26, dy=16)
    paint(img, m, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    inner = mask()
    ImageDraw.Draw(inner).ellipse([C * 0.20, C * 0.20, C * 0.80, C * 0.80], fill=255)
    paint(img, inner, linear((C, C), pal["purple"], pal["purple_dark"]))
    idraw = ImageDraw.Draw(img)
    idraw.ellipse([C * 0.46, C * 0.30, C * 0.54, C * 0.38], fill=pal["ivory"] + (255,))
    idraw.rounded_rectangle([C * 0.46, C * 0.44, C * 0.54, C * 0.70], radius=C * 0.04,
                            fill=pal["ivory"] + (255,))
    gloss(img, m, 100)
    return img


def ic_moon(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    d.ellipse([C * 0.18, C * 0.16, C * 0.82, C * 0.84], fill=255)
    cut = mask()
    ImageDraw.Draw(cut).ellipse([C * 0.34, C * 0.10, C * 0.98, C * 0.78], fill=255)
    m = Image.composite(Image.new("L", (C, C), 0), m, cut)
    drop_shadow(img, m, pal, blur=24, dy=14)
    paint(img, m, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    stars = ImageDraw.Draw(img)
    for (sx, sy, sr) in ((0.72, 0.30, 0.035), (0.82, 0.52, 0.022), (0.64, 0.62, 0.018)):
        stars.ellipse([C * (sx - sr), C * (sy - sr), C * (sx + sr), C * (sy + sr)],
                      fill=pal["teal"] + (255,))
    gloss(img, m, 120)
    return img


def ic_books(pal):
    img = canvas()
    cols = [(pal["purple"], pal["purple_dark"]), (pal["teal"], pal["purple_dark"]),
            (pal["gold"], pal["gold_dark"])]
    for i in range(3):
        y0 = C * (0.24 + i * 0.18)
        m = mask()
        rr(ImageDraw.Draw(m), [C * 0.16, y0, C * 0.84, y0 + C * 0.16], C * 0.03, 255)
        drop_shadow(img, m, pal, blur=14, dy=8, alpha=80)
        paint(img, m, linear((C, C), cols[i][0], cols[i][1], vertical=False))
        band = mask()
        rr(ImageDraw.Draw(band), [C * 0.22, y0 + C * 0.02, C * 0.28, y0 + C * 0.14], C * 0.02, 255)
        paint(img, band, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    gloss(img, m, 60)
    return img


def ic_narrator(pal):
    img = canvas()
    m = mask()
    d = ImageDraw.Draw(m)
    d.ellipse([C * 0.30, C * 0.16, C * 0.70, C * 0.56], fill=255)
    d.pieslice([C * 0.16, C * 0.50, C * 0.84, C * 1.10], 180, 360, fill=255)
    drop_shadow(img, m, pal, blur=24, dy=14)
    paint(img, m, linear((C, C), pal["purple_hi"], pal["purple_dark"]))
    gloss(img, m, 120)
    return img


def ic_logo(pal):
    """App emblem: gold ring, crescent, open book."""
    img = canvas()
    ring = mask()
    ImageDraw.Draw(ring).ellipse([C * 0.06, C * 0.06, C * 0.94, C * 0.94], fill=255)
    paint(img, ring, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))
    inner = mask()
    ImageDraw.Draw(inner).ellipse([C * 0.12, C * 0.12, C * 0.88, C * 0.88], fill=255)
    img.paste(Image.new("RGBA", (C, C), (0, 0, 0, 0)), (0, 0), inner)
    paint(img, inner, linear((C, C), pal["purple"], pal["purple_dark"]))

    cres = mask()
    ImageDraw.Draw(cres).ellipse([C * 0.34, C * 0.18, C * 0.66, C * 0.50], fill=255)
    cut = mask()
    ImageDraw.Draw(cut).ellipse([C * 0.42, C * 0.14, C * 0.74, C * 0.46], fill=255)
    cres = Image.composite(Image.new("L", (C, C), 0), cres, cut)
    paint(img, cres, metal((C, C), pal["gold_hi"], pal["gold_dark"], pal["gold_hi"]))

    bk = mask()
    bd = ImageDraw.Draw(bk)
    bd.polygon([(C * 0.24, C * 0.60), (C * 0.50, C * 0.55), (C * 0.50, C * 0.82),
                (C * 0.24, C * 0.77)], fill=255)
    bd.polygon([(C * 0.76, C * 0.60), (C * 0.50, C * 0.55), (C * 0.50, C * 0.82),
                (C * 0.76, C * 0.77)], fill=255)
    paint(img, bk, linear((C, C), pal["ivory"], pal["ivory_dark"]))
    gloss(img, ring, 80)
    return img


ICONS_3D = {
    "ic_search": ic_search,
    "ic_book": ic_book,
    "ic_bukhari": ic_bukhari,
    "ic_muslim": ic_muslim,
    "ic_fav": ic_fav,
    "ic_today": ic_today,
    "ic_bell": ic_bell,
    "ic_gear": ic_gear,
    "ic_share": ic_share,
    "ic_copy": ic_copy,
    "ic_info": ic_info,
    "ic_moon": ic_moon,
    "ic_books": ic_books,
    "ic_narrator": ic_narrator,
    "ic_logo": ic_logo,
}


# ------------------------------------------------------------ mono set

def mono_from(img):
    """White silhouette of whatever the icon drew, for tinting in code."""
    a = img.split()[3]
    out = Image.new("RGBA", img.size, (255, 255, 255, 0))
    out.putalpha(a)
    return out


def mono_custom(name):
    img = canvas()
    d = ImageDraw.Draw(img)
    w = int(C * 0.09)
    if name == "ic_home":
        d.polygon([(C * 0.50, C * 0.14), (C * 0.90, C * 0.48), (C * 0.82, C * 0.48),
                   (C * 0.82, C * 0.86), (C * 0.58, C * 0.86), (C * 0.58, C * 0.62),
                   (C * 0.42, C * 0.62), (C * 0.42, C * 0.86), (C * 0.18, C * 0.86),
                   (C * 0.18, C * 0.48), (C * 0.10, C * 0.48)], fill=(255, 255, 255, 255))
    elif name == "ic_back":
        d.line([(C * 0.62, C * 0.18), (C * 0.34, C * 0.50), (C * 0.62, C * 0.82)],
               fill=(255, 255, 255, 255), width=w, joint="curve")
    elif name == "ic_close":
        d.line([(C * 0.24, C * 0.24), (C * 0.76, C * 0.76)], fill=(255, 255, 255, 255), width=w)
        d.line([(C * 0.76, C * 0.24), (C * 0.24, C * 0.76)], fill=(255, 255, 255, 255), width=w)
    elif name == "ic_share":
        # three nodes and two links: the share glyph, drawn as one silhouette
        d.line([(C * 0.30, C * 0.50), (C * 0.72, C * 0.24)], fill=(255, 255, 255, 255),
               width=int(C * 0.06))
        d.line([(C * 0.30, C * 0.50), (C * 0.72, C * 0.76)], fill=(255, 255, 255, 255),
               width=int(C * 0.06))
        for (cx, cy, r) in ((0.72, 0.24, 0.11), (0.28, 0.50, 0.11), (0.72, 0.76, 0.11)):
            d.ellipse([C * (cx - r), C * (cy - r), C * (cx + r), C * (cy + r)],
                      fill=(255, 255, 255, 255))
    elif name == "ic_copy":
        # back sheet as an outline, front sheet solid, so they read as two pages
        d.rounded_rectangle([C * 0.14, C * 0.14, C * 0.62, C * 0.68], radius=C * 0.06,
                            outline=(255, 255, 255, 255), width=int(C * 0.055))
        d.rounded_rectangle([C * 0.36, C * 0.34, C * 0.86, C * 0.86], radius=C * 0.06,
                            fill=(255, 255, 255, 255))
        d.rounded_rectangle([C * 0.44, C * 0.48, C * 0.78, C * 0.53], radius=C * 0.02,
                            fill=(0, 0, 0, 0))
        d.rounded_rectangle([C * 0.44, C * 0.60, C * 0.78, C * 0.65], radius=C * 0.02,
                            fill=(0, 0, 0, 0))
        d.rounded_rectangle([C * 0.44, C * 0.72, C * 0.66, C * 0.77], radius=C * 0.02,
                            fill=(0, 0, 0, 0))
    elif name == "ic_notif":
        d.polygon([(C * 0.5, C * 0.14), (C * 0.72, C * 0.34), (C * 0.76, C * 0.66),
                   (C * 0.24, C * 0.66), (C * 0.28, C * 0.34)], fill=(255, 255, 255, 255))
        d.rounded_rectangle([C * 0.18, C * 0.62, C * 0.82, C * 0.70], radius=C * 0.03,
                            fill=(255, 255, 255, 255))
        d.ellipse([C * 0.44, C * 0.70, C * 0.56, C * 0.82], fill=(255, 255, 255, 255))
    return img


MONO_FROM_3D = ["ic_search", "ic_fav", "ic_gear", "ic_info",
                "ic_book", "ic_books", "ic_narrator"]
MONO_CUSTOM_PLAIN = ["ic_home", "ic_back", "ic_close", "ic_notif"]
MONO_CUSTOM_MONO = ["ic_share", "ic_copy"]


def main():
    os.makedirs(LIGHT_DIR, exist_ok=True)
    os.makedirs(DARK_DIR, exist_ok=True)
    count = 0
    for name, fn in ICONS_3D.items():
        for variant, folder in (("light", LIGHT_DIR), ("dark", DARK_DIR)):
            img = fn(PALETTE[variant])
            outline(img, 60 if variant == "light" else 90)
            out = img.resize((SIZE, SIZE), Image.LANCZOS)
            out.save(os.path.join(folder, name + ".webp"), "WEBP", quality=88, method=6)
            count += 1
    for name in MONO_FROM_3D:
        img = mono_from(ICONS_3D[name](PALETTE["light"]))
        out = img.resize((SIZE, SIZE), Image.LANCZOS)
        out.save(os.path.join(LIGHT_DIR, name + "_mono.webp"), "WEBP", quality=88, method=6)
        count += 1
    for name in MONO_CUSTOM_PLAIN:
        img = mono_custom(name)
        out = img.resize((SIZE, SIZE), Image.LANCZOS)
        out.save(os.path.join(LIGHT_DIR, name + ".webp"), "WEBP", quality=88, method=6)
        count += 1
    for name in MONO_CUSTOM_MONO:
        img = mono_custom(name)
        out = img.resize((SIZE, SIZE), Image.LANCZOS)
        out.save(os.path.join(LIGHT_DIR, name + "_mono.webp"), "WEBP", quality=88, method=6)
        count += 1
    print("wrote", count, "icon files")


if __name__ == "__main__":
    main()
