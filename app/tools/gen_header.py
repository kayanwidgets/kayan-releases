#!/usr/bin/env python3
"""Draw the illustrated home header: violet starry sky, gold crescent, domed
mosque with minarets, two hanging lanterns, inside a scalloped gold arch that
bleeds into the ivory page below. Vector-style drawing, rendered at 2x and
downsampled, so it stays crisp at 1080 px wide."""
import math
import os

from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = [os.path.join(HERE, "..", "src", "main", "res", "drawable-nodpi"),
       os.path.join(HERE, "..", "src", "main", "res", "drawable-night-nodpi")]

W, H = 540, 450          # final size in dp-ish pixels; drawn at 2x
S = 2                    # supersample factor
GOLD = (201, 162, 39)
GOLD_LIGHT = (240, 214, 138)
GOLD_DEEP = (150, 116, 22)
CREAM = (250, 243, 229)
IVORY = (251, 248, 243)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def sky(w, h, dark):
    top = (24, 16, 48) if dark else (43, 23, 69)
    mid = (60, 34, 96) if dark else (94, 58, 140)
    low = (120, 74, 150) if dark else (196, 148, 196)
    img = Image.new("RGB", (1, h))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.55:
            c = lerp(top, mid, t / 0.55)
        else:
            c = lerp(mid, low, (t - 0.55) / 0.45)
        d.point((0, y), c)
    return img.resize((w, h), Image.BILINEAR)


def arch_mask(w, h, shoulder):
    """Interior of a pointed ogee arch: full width at the shoulders, curving in
    to a point at the top, straight sides below the shoulders."""
    m = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(m)
    cx = w / 2.0
    d.rectangle([0, shoulder, w, h], fill=255)
    # two mirrored quadratic curves from the shoulders up to the apex
    apex = (cx, 30)
    for side in (-1, 1):
        p0 = (cx + side * (w / 2.0 - 4), shoulder)
        p1 = (cx + side * (w / 2.0 - 2), shoulder * 0.42)
        p2 = apex
        pts = []
        for i in range(61):
            t = i / 60.0
            x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
            y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
            pts.append((x, y))
        d.polygon(pts + [(cx, h), (p0[0], h)], fill=255)
    return m


def scallop(draw, mask_pts, r, fill):
    for x, y in mask_pts:
        draw.ellipse([x - r, y - r, x + r, y + r], fill=fill)


def crescent(size, color):
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    r = size * 0.46
    d.ellipse([size / 2 - r, size / 2 - r, size / 2 + r, size / 2 + r], fill=color)
    off = size * 0.30
    d.ellipse([size / 2 - r + off, size / 2 - r - off * 0.35,
               size / 2 + r + off, size / 2 + r - off * 0.35], fill=(0, 0, 0, 0))
    return im


def dome(d, cx, base_y, w, h, body, cap, cap_dark):
    d.rectangle([cx - w / 2, base_y - h, cx + w / 2, base_y], fill=body)
    d.pieslice([cx - w / 2, base_y - h - w * 0.55, cx + w / 2, base_y - h + w * 0.55],
               180, 360, fill=cap)
    d.pieslice([cx - w / 2 + 3, base_y - h - w * 0.42, cx + w / 2 - 3, base_y - h + w * 0.30],
               190, 350, fill=cap_dark)
    # finial
    d.line([cx, base_y - h - w * 0.55, cx, base_y - h - w * 0.78], fill=GOLD, width=2)
    d.ellipse([cx - 3, base_y - h - w * 0.86, cx + 3, base_y - h - w * 0.74], fill=GOLD)


def minaret(d, cx, base_y, top_y, w, body, cap):
    d.rectangle([cx - w / 2, top_y, cx + w / 2, base_y], fill=body)
    d.rectangle([cx - w / 2 - 2, top_y + (base_y - top_y) * 0.28,
                 cx + w / 2 + 2, top_y + (base_y - top_y) * 0.34], fill=cap)
    d.rectangle([cx - w / 2 - 2, top_y + (base_y - top_y) * 0.62,
                 cx + w / 2 + 2, top_y + (base_y - top_y) * 0.68], fill=cap)
    d.polygon([(cx - w / 2 - 2, top_y), (cx + w / 2 + 2, top_y), (cx, top_y - w * 1.5)],
              fill=GOLD)


def lantern(size, gold, glow):
    w, h = size
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = w / 2
    d.line([cx, 0, cx, h * 0.10], fill=gold, width=2)
    d.polygon([(cx - w * 0.20, h * 0.10), (cx + w * 0.20, h * 0.10), (cx, h * 0.20)], fill=gold)
    d.rounded_rectangle([w * 0.14, h * 0.20, w * 0.86, h * 0.72], radius=w * 0.16, fill=gold)
    d.rounded_rectangle([w * 0.24, h * 0.26, w * 0.76, h * 0.66], radius=w * 0.12, fill=glow)
    d.polygon([(w * 0.14, h * 0.72), (w * 0.86, h * 0.72), (cx, h * 0.86)], fill=gold)
    d.ellipse([cx - w * 0.06, h * 0.86, cx + w * 0.06, h * 0.94], fill=gold)
    return im


def fade_bottom(img, colour, start=0.90, end=1.0):
    w, h = img.size
    a = img.split()[3]
    px = img.load()
    ap = a.load()
    for y in range(int(h * start), h):
        t = (y - h * start) / max(1.0, (h * end - h * start))
        t = min(1.0, max(0.0, t))
        for x in range(w):
            r, g, b, al = px[x, y]
            px[x, y] = (int(r + (colour[0] - r) * t), int(g + (colour[1] - g) * t),
                        int(b + (colour[2] - b) * t), al)
    return img


def arch_path(w, h, left, right, apex_y, shoulder_y):
    """Points of the ogee arch outline: up the left side, over the apex, down
    the right side."""
    cx = (left + right) / 2.0
    pts = [(left, h)]
    for side in (-1, 1):
        if side == 1:
            continue
        p0 = (left, shoulder_y)
        p1 = (left + 6, apex_y + (shoulder_y - apex_y) * 0.30)
        p2 = (cx, apex_y)
        seg = []
        for i in range(81):
            t = i / 80.0
            x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
            y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
            seg.append((x, y))
        pts += seg
        mirror = [(2 * cx - x, y) for (x, y) in reversed(seg)]
        pts += mirror
    pts.append((right, h))
    return pts


def arch_mask_from(pts, w, h):
    m = Image.new("L", (w, h), 0)
    ImageDraw.Draw(m).polygon(pts + [(right_dummy(pts, w), h)], fill=255)
    return m


def right_dummy(pts, w):
    return w


def build(dark):
    w, h = W * S, H * S
    page_bg = (11, 16, 32) if dark else (251, 248, 243)
    M = 46 * S
    left, right = M, w - M
    apex_y, shoulder_y = 22 * S, 250 * S
    path = arch_path(w, h, left, right, apex_y, shoulder_y)

    # ---- the cream page, with a faint gold ornament behind the arch
    page = Image.new("RGBA", (w, h), page_bg + (255,))
    orn = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    od = ImageDraw.Draw(orn)
    for i in range(7):
        r = (60 + i * 26) * S
        od.arc([-r, h - r, r, h + r], 270, 360, fill=GOLD + (26,), width=2 * S)
        od.arc([w - r, h - r, w + r, h + r], 180, 270, fill=GOLD + (26,), width=2 * S)
    page.alpha_composite(orn)

    # ---- sky, only inside the arch
    skyimg = sky(w, h, dark)
    sk = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sk.paste(skyimg, (0, 0))
    # sky fades to the page colour at the horizon, so the ground melts into it
    px = sk.load()
    horizon = int(h * 0.62)
    for y in range(horizon, h):
        t = min(1.0, (y - horizon) / float(int(h * 0.86) - horizon))
        t = t * t * (3 - 2 * t)
        for x in range(w):
            r, g, b, a = px[x, y]
            px[x, y] = (int(r + (page_bg[0] - r) * t), int(g + (page_bg[1] - g) * t),
                        int(b + (page_bg[2] - b) * t), a)
    am = Image.new("L", (w, h), 0)
    ImageDraw.Draw(am).polygon(path + [(right, h), (left, h)], fill=255)
    page.paste(sk, (0, 0), am)

    art = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(art)

    # stars
    import random
    random.seed(7 if not dark else 11)
    for _ in range(150 if dark else 90):
        x = random.uniform(left + 12 * S, right - 12 * S)
        y = random.uniform(apex_y + 10 * S, h * 0.55)
        if am.getpixel((int(x), int(y))) == 0:
            continue
        r = random.uniform(0.7, 1.9) * S
        a = random.randint(120, 235)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))

    # crescent, upper centre of the arch
    cw = int(w * 0.22)
    cr = crescent(cw, GOLD_LIGHT + (255,))
    art.alpha_composite(cr, (int((left + right) / 2 - cw / 2), int(apex_y + 26 * S)))

    # warm glow on the horizon
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([left - w * 0.1, h * 0.52, right + w * 0.1, h * 1.02],
               fill=(255, 214, 140, 105 if not dark else 60))
    art.alpha_composite(glow.filter(ImageFilter.GaussianBlur(30 * S)))

    body = (250, 243, 229) if not dark else (226, 220, 208)
    body_dark = (232, 223, 205) if not dark else (198, 192, 182)
    cap = (58, 44, 92) if not dark else (34, 26, 58)
    cap_dark = (40, 30, 68) if not dark else (22, 16, 40)

    cx = (left + right) / 2.0
    AW = right - left
    base_y = h * 0.86

    # side buildings
    for sx in (-0.40, 0.40):
        x = cx + AW * sx
        d.rectangle([x - AW * 0.085, base_y - h * 0.15, x + AW * 0.085, base_y], fill=body_dark)
        dome(d, x, base_y - h * 0.15, AW * 0.15, h * 0.055, body_dark, cap, cap_dark)
    # minarets
    for sx in (-0.235, 0.235):
        minaret(d, cx + AW * sx, base_y, h * 0.40, w * 0.026, body, body_dark)
    # main block and dome
    d.rectangle([cx - AW * 0.175, base_y - h * 0.19, cx + AW * 0.175, base_y], fill=body)
    dome(d, cx, base_y - h * 0.19, AW * 0.30, h * 0.11, body, cap, cap_dark)
    # doors and windows, lit from inside
    for sx in (-0.075, 0.0, 0.075):
        x = cx + AW * sx
        d.rounded_rectangle([x - AW * 0.026, base_y - h * 0.085, x + AW * 0.026, base_y],
                            radius=AW * 0.026, fill=(255, 226, 170, 255))
    # trees
    for sx in (-0.315, 0.315):
        x = cx + AW * sx
        d.ellipse([x - AW * 0.04, base_y - h * 0.06, x + AW * 0.04, base_y],
                  fill=(44, 70, 58, 255))

    page.alpha_composite(art)

    # ---- lanterns hanging outside the arch, one each side
    lw = int(w * 0.095)
    lt = lantern((lw, int(h * 0.38)), GOLD, (255, 226, 158, 255))
    lx = int((left - lw) / 2.0) + 2 * S
    page.alpha_composite(lt, (lx, int(-h * 0.05)))
    page.alpha_composite(lt, (w - lx - lw, int(-h * 0.05)))

    # ---- gold frame: a deep band with a light inner line and a fine outer line
    fl = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    fd = ImageDraw.Draw(fl)
    for width_px, colour in ((9 * S, GOLD_DEEP), (3 * S, GOLD_LIGHT)):
        fd.line(path, fill=colour + (255,), width=width_px, joint="curve")
    outer = [(x - (6 * S if x < cx else -6 * S), y) for (x, y) in path]
    fd.line(outer, fill=GOLD + (200,), width=2 * S, joint="curve")
    # taper the frame away at the foot of the page
    fa = fl.split()[3]
    fp = fl.load()
    for y in range(int(h * 0.88), h):
        t = 1.0 - (y - h * 0.88) / (h * 0.12)
        for x in range(w):
            r, g, b, al = fp[x, y]
            if al:
                fp[x, y] = (r, g, b, int(al * max(0.0, t)))
    page.alpha_composite(fl)

    page = page.resize((W, H), Image.LANCZOS)
    # melt the last centimetre of the art into the page colour, so the image
    # edge is invisible on both themes
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    op = ov.load()
    for y in range(int(H * 0.84), H):
        t = (y - H * 0.84) / (H * 0.16)
        a = int(255 * (t * t * (3 - 2 * t)))
        for x in range(W):
            op[x, y] = page_bg + (a,)
    page.alpha_composite(ov)
    return page


def main():
    for out, dark in ((OUT[0], False), (OUT[1], True)):
        os.makedirs(out, exist_ok=True)
        img = build(dark)
        img.save(os.path.join(out, "art_header.png"))
        print("art_header.png", out, img.size)


if __name__ == "__main__":
    main()
