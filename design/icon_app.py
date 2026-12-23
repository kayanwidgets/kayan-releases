#!/usr/bin/env python3
"""App icon: open book + quill + crescent, gold on the app's purple.

Flat vector shapes, supersampled 4x. No name, no gold frame, no ornate
corners: the launcher crops and the name sits under the icon anyway.

Outputs (design/iconout/):
  app-512.png       full icon, content ~74% of the canvas
  adaptive-fg.png   512 foreground, content inside the 66% safe circle
  adaptive-bg.png   flat background layer for the adaptive icon
  notif-96.png      white silhouette on transparent, bold enough for 24px
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

SS = 4
OUT = "/workspace/hadith/design/iconout/"
os.makedirs(OUT, exist_ok=True)

BG_TOP = (80, 48, 132)
BG_BOT = (40, 20, 64)
GOLD_L = (250, 231, 175)
GOLD_M = (226, 179, 86)
GOLD_D = (172, 120, 30)
GOLD_DD = (126, 82, 14)


def cubic(p0, p1, p2, p3, n=64):
    out = []
    for i in range(n + 1):
        t = i / n
        u = 1 - t
        out.append((u**3*p0[0] + 3*u*u*t*p1[0] + 3*u*t*t*p2[0] + t**3*p3[0],
                    u**3*p0[1] + 3*u*u*t*p1[1] + 3*u*t*t*p2[1] + t**3*p3[1]))
    return out


def quad(p0, p1, p2, n=32):
    out = []
    for i in range(n + 1):
        t = i / n
        u = 1 - t
        out.append((u*u*p0[0] + 2*u*t*p1[0] + t*t*p2[0],
                    u*u*p0[1] + 2*u*t*p1[1] + t*t*p2[1]))
    return out


class G:
    def __init__(self, img, cx, cy, s):
        self.img = img
        self.d = ImageDraw.Draw(img)
        self.cx, self.cy, self.s = cx, cy, s

    def p(self, xy):
        return (self.cx + xy[0] * self.s, self.cy + xy[1] * self.s)

    def poly(self, pts, fill=None):
        self.d.polygon([self.p(pt) for pt in pts], fill=fill)

    def line(self, pts, fill, w):
        q = [self.p(pt) for pt in pts]
        self.d.line(q, fill=fill, width=max(1, int(w * self.s)), joint="curve")

    def mask_of(self, pts):
        m = Image.new("L", self.img.size, 0)
        ImageDraw.Draw(m).polygon([self.p(pt) for pt in pts], fill=255)
        return m


# ------------------------------------------------------------------ geometry
TOP_C = ((0.02, 0.13), (0.14, 0.00), (0.32, -0.06), (0.55, -0.09))
OUT_C = ((0.55, -0.09), (0.585, 0.10), (0.585, 0.34), (0.55, 0.52))
BOT_C = ((0.55, 0.52), (0.37, 0.585), (0.18, 0.61), (0.02, 0.63))


def _dist(a, b):
    return math.hypot(a[0] - b[0], a[1] - b[1])


def fillet(pts, r=0.055, thresh=32):
    """Round the sharp joints of a closed polygon: a page has soft corners."""
    n = len(pts)
    out = []
    for i in range(n):
        p = pts[i]
        a, b = pts[i - 1], pts[(i + 1) % n]
        v1 = (a[0] - p[0], a[1] - p[1])
        v2 = (b[0] - p[0], b[1] - p[1])
        l1, l2 = math.hypot(*v1), math.hypot(*v2)
        if l1 < 1e-6 or l2 < 1e-6:
            out.append(p)
            continue
        cosang = (v1[0] * v2[0] + v1[1] * v2[1]) / (l1 * l2)
        ang = math.degrees(math.acos(max(-1.0, min(1.0, cosang))))
        if ang > 180 - thresh:
            out.append(p)
            continue
        rr = min(r, l1 * 0.45, l2 * 0.45)
        a1 = (p[0] + v1[0] / l1 * rr, p[1] + v1[1] / l1 * rr)
        b1 = (p[0] + v2[0] / l2 * rr, p[1] + v2[1] / l2 * rr)
        out.extend(cubic(a1, p, p, b1, 10))
    return out


def page_path(side=1, rounded=True):
    top = cubic(*TOP_C)
    out = cubic(*OUT_C)
    bot = cubic(*BOT_C)
    pts = [(x * side, y) for (x, y) in top]
    pts += [(x * side, y) for (x, y) in out[1:]]
    pts += [(x * side, y) for (x, y) in bot[1:]]
    pts += [(0.02 * side, 0.63), (0.02 * side, 0.13)]
    return fillet(pts) if rounded else pts


def page_lines(side=1, count=2):
    top = cubic(*TOP_C)
    out = []
    for k in range(count):
        off = 0.18 + k * 0.125
        seg = [(x * side, y + off) for (x, y) in top]
        lo, hi = int(len(seg) * 0.14), int(len(seg) * 0.84)
        out.append(seg[lo:hi])
    return out


def crescent_poly(cx, cy, r, ox, oy, r2):
    keep = []
    for a in range(0, 360, 1):
        x = cx + r * math.cos(math.radians(a))
        y = cy + r * math.sin(math.radians(a))
        if (x - (cx + ox)) ** 2 + (y - (cy + oy)) ** 2 > r2 * r2:
            keep.append((x, y))
    return keep


def crescent(g, cx=-0.40, cy=-0.58, r=0.205, ox=0.095, oy=0.075, r2=0.172,
             fill=GOLD_L):
    """Crisp lune: the outer disc with the cutting disc erased through a mask."""
    big = self_size = g.s
    # draw on a scratch layer so the cut is a real alpha hole, not a polygon
    layer = Image.new("RGBA", g.img.size, (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    cxp, cyp, rp = g.p((cx, cy))[0], g.p((cx, cy))[1], r * g.s
    ld.ellipse([cxp - rp, cyp - rp, cxp + rp, cyp + rp], fill=fill)
    cut = Image.new("L", g.img.size, 0)
    cd = ImageDraw.Draw(cut)
    c2 = g.p((cx + ox, cy + oy))
    r2p = r2 * g.s
    cd.ellipse([c2[0] - r2p, c2[1] - r2p, c2[0] + r2p, c2[1] + r2p], fill=255)
    a = layer.split()[3]
    a = Image.eval(cut, lambda v: 255 - v)
    from PIL import ImageChops
    layer.putalpha(ImageChops.multiply(layer.split()[3], a))
    g.img.alpha_composite(layer)
    g.d = ImageDraw.Draw(g.img)


def book(g, lines=True, rim=True):
    if rim:
        for side in (-1, 1):
            pts = page_path(side)
            g.poly([(x, y + 0.028) for (x, y) in pts], fill=GOLD_DD)
    for side in (-1, 1):
        g.poly(page_path(side), fill=GOLD_L if side > 0 else GOLD_M)
    # spine: a soft fold, not a hairline
    g.line([(0.0, 0.13), (0.0, 0.63)], GOLD_D, 0.020)
    if lines:
        for side in (-1, 1):
            for seg in page_lines(side):
                g.line(seg, GOLD_D, 0.013)


def quill(g, blade=False):
    tip = (0.40, -0.74)
    lead = cubic((0.07, 0.10), (-0.05, -0.24), (0.10, -0.56), tip)
    trail = cubic(tip, (0.42, -0.34), (0.31, -0.02), (0.07, 0.10))
    g.poly(lead + trail[1:], fill=GOLD_L)
    if not blade:
        g.line([(0.07, 0.10), (0.20, -0.20), (0.30, -0.48), tip], GOLD_D, 0.015)
        for t in (0.18, 0.38, 0.58, 0.78):
            a = (0.07 + t * 0.33, 0.10 - t * 0.84)
            g.line([a, (a[0] - 0.075 * (1 - t) - 0.02, a[1] - 0.055)], GOLD_D, 0.009)
    # nib below the feather
    g.poly([(0.052, 0.10), (0.092, 0.10), (0.072, 0.30)], fill=GOLD_D)


def background(size, glow=True):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        c = tuple(int(BG_TOP[i] + (BG_BOT[i] - BG_TOP[i]) * t) for i in range(3))
        d.line([(0, y), (size, y)], fill=c + (255,))
    if glow:
        g = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        gd = ImageDraw.Draw(g)
        cxp, cyp = size * 0.5, size * 0.48
        rr = size * 0.34
        for i in range(30, 0, -1):
            f = i / 30
            r = rr * f
            a = int(24 * (1 - f) ** 1.7)
            gd.ellipse([cxp - r, cyp - r, cxp + r, cyp + r], fill=(255, 228, 160, a))
        img.alpha_composite(g.filter(ImageFilter.GaussianBlur(size * 0.02)))
    return img


def draw_glyph(img, cx, cy, s, lines=True, glow=True):
    if glow:
        g = Image.new("RGBA", img.size, (0, 0, 0, 0))
        gd = ImageDraw.Draw(g)
        r = s * 0.9
        for i in range(22, 0, -1):
            f = i / 22
            a = int(30 * (1 - f) ** 1.9)
            gd.ellipse([cx - r * f, cy + s * 0.05 - r * f,
                        cx + r * f, cy + s * 0.05 + r * f], fill=(255, 226, 155, a))
        img.alpha_composite(g.filter(ImageFilter.GaussianBlur(s * 0.11)))
    g = G(img, cx, cy, s)
    book(g, lines=lines)
    quill(g)
    crescent(g)


def app_icon(size=512, content=0.74, lines=True):
    big = size * SS
    img = background(big)
    draw_glyph(img, big * 0.5, big * 0.50, big * content * 0.5, lines=lines)
    return img.resize((size, size), Image.LANCZOS)


def adaptive_fg(size=512, content=0.60):
    big = size * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    draw_glyph(img, big * 0.5, big * 0.5, big * content * 0.5, glow=False)
    return img.resize((size, size), Image.LANCZOS)


def notif(size=96, with_quill=False):
    """White silhouette for the status bar: an open book, nothing else.

    Two solid pages with a wide, full-height spine gap so the shape still
    reads as a book at 24px. No crescent, no quill.
    """
    big = size * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    g = G(img, big * 0.5, big * 0.44, big)
    W = (255, 255, 255, 255)
    it, ot = 0.065, 0.455
    for s in (-1, 1):
        top = quad((it * s, -0.22), (0.26 * s, -0.37), (ot * s, -0.33))
        bot = quad((ot * s, 0.29), (0.26 * s, 0.34), (it * s, 0.38))
        g.poly(top + bot + [(it * s, -0.22)], fill=W)
    return img.resize((size, size), Image.LANCZOS)


if __name__ == "__main__":
    app_icon(512).save(OUT + "app-512.png")
    adaptive_fg(512).save(OUT + "adaptive-fg.png")
    background(512, glow=False).save(OUT + "adaptive-bg.png")
    notif(96, False).save(OUT + "notif-96.png")
    notif(96, False).save(OUT + "notif-96-plain.png")
    print("ok")
