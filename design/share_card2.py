#!/usr/bin/env python3
"""Share card v2: illustrated sky, ornate frame, app badge, source bar and footer.

Layout follows the reference the user sent: purple night sky with mosque and
lanterns, a gold frame around the hadith, the app name plate on top, a gold
bar with the source and number, and a footer line with flourishes.
"""
import math
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

RES = "/workspace/hadith/app/src/main/res/"
FONT = RES + "font/"
APP_NAME = "هدي النبي ﷺ"
NAME_MAIN = "هدي النبي"
NAME_SAL = "\ufdfa"
OUT = "/downloads/shots/"

CAIRO = FONT + "cairo.ttf"
NASKH = FONT + "noto_naskh.ttf"

GOLD_HI = (240, 208, 122)
GOLD = (201, 162, 39)
GOLD_DEEP = (150, 112, 20)
CREAM = (251, 246, 235)
BRAND_DEEP = (43, 23, 69)

AR_DIGITS = "٠١٢٣٤٥٦٧٨٩"


def ar_num(s):
    return "".join(AR_DIGITS[int(c)] if c.isdigit() else c for c in str(s))


def font(path, size, weight=None):
    f = ImageFont.truetype(path, int(size))
    if weight:
        try:
            f.set_variation_by_name(weight)
        except Exception:
            pass
    return f


def ar(d, xy, s, f, fill, anchor="mm"):
    d.text(xy, s, font=f, fill=fill, anchor=anchor, direction="rtl", language="ar")


def wrap(d, text, f, maxw):
    words = text.split()
    lines, cur = [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if d.textlength(t, font=f, direction="rtl", language="ar") <= maxw or not cur:
            cur = t
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def fit_body(d, text, maxw, maxh, start=132, low=26):
    size = start
    while size > low:
        f = font(NASKH, size)
        lines = wrap(d, text, f, maxw)
        lh = size * 1.55
        if lh * len(lines) <= maxh:
            if len(lines) > 1 and len(lines[-1].split()) == 1:
                size -= 2
                continue
            return f, lines, lh
        size -= 2
    f = font(NASKH, low)
    return f, wrap(d, text, f, maxw), low * 1.55


def vgrad(W, H, stops):
    """stops: list of (pos 0..1, (r,g,b))"""
    img = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1.0)
        for i in range(len(stops) - 1):
            p0, c0 = stops[i]
            p1, c1 = stops[i + 1]
            if p0 <= t <= p1:
                k = (t - p0) / max(1e-6, (p1 - p0))
                c = tuple(int(c0[j] + (c1[j] - c0[j]) * k) for j in range(3))
                break
        else:
            c = stops[-1][1]
        d.line([(0, y), (W, y)], fill=c)
    return img


def gold_grad(W, H, top=(233, 199, 110), bot=(176, 137, 34)):
    return vgrad(W, H, [(0.0, top), (0.5, (222, 184, 88)), (1.0, bot)])


def rounded_mask(W, H, r):
    m = Image.new("L", (W, H), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, W - 1, H - 1], radius=r, fill=255)
    return m


def gold_plate(img, box, r, top=(233, 199, 110), bot=(176, 137, 34), edge=None):
    x0, y0, x1, y1 = box
    w, h = int(x1 - x0), int(y1 - y0)
    g = gold_grad(w, h, top, bot).convert("RGBA")
    m = rounded_mask(w, h, r)
    img.paste(g, (int(x0), int(y0)), m)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle(box, radius=r, outline=edge or GOLD_DEEP, width=3)


def crescent(img, cx, cy, r, color, glow=(255, 236, 178)):
    """A true crescent: a disc with a second disc taken out of its upper right."""
    S = 4
    pad = int(r * 1.5)
    size = int(2 * r + 2 * pad)
    m = Image.new("L", (size * S, size * S), 0)
    d = ImageDraw.Draw(m)
    o = size * S / 2.0
    rr = r * S
    d.ellipse([o - rr, o - rr, o + rr, o + rr], fill=255)
    d.ellipse([o - rr * 0.35, o - rr * 1.35, o + rr * 1.45, o + rr * 0.45], fill=0)
    m = m.resize((size, size), Image.LANCZOS)

    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gl = Image.new("RGBA", (size, size), glow + (0,))
    gl.putalpha(m.filter(ImageFilter.GaussianBlur(r * 0.30)).point(lambda v: int(v * 0.60)))
    layer.paste(gl, (int(cx - size / 2), int(cy - size / 2)), gl)
    img.alpha_composite(layer)

    core = Image.new("RGBA", (size, size), color + (0,))
    core.putalpha(m)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    layer.paste(core, (int(cx - size / 2), int(cy - size / 2)), core)
    img.alpha_composite(layer)


def stars(img, n, top, seed=7):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(n):
        x = rnd.uniform(0, img.width)
        y = rnd.uniform(0, top)
        r = rnd.uniform(1.1, 2.8)
        a = rnd.randint(70, 190)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 248, 226, a))


def cloud(img, cx, cy, w, h, color, alpha=70):
    lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    for k, (dx, dy, rw, rh) in enumerate([(0, 0, 1.0, 0.62), (-0.42, 0.12, 0.62, 0.5),
                                          (0.44, 0.1, 0.58, 0.46), (0.1, -0.2, 0.5, 0.5)]):
        d.ellipse([cx + dx * w - rw * w / 2, cy + dy * h - rh * h / 2,
                   cx + dx * w + rw * w / 2, cy + dy * h + rh * h / 2],
                  fill=color + (alpha,))
    lay = lay.filter(ImageFilter.GaussianBlur(w * 0.05))
    img.alpha_composite(lay)


def dome(d, cx, base, w, h, fill):
    """A dome: half ellipse on a short drum, with a finial."""
    d.ellipse([cx - w / 2, base - h, cx + w / 2, base + h * 0.55], fill=fill)
    d.rectangle([cx - w * 0.54, base - h * 0.02, cx + w * 0.54, base + h * 0.5], fill=fill)
    # finial
    d.line([(cx, base - h * 0.98), (cx, base - h * 1.24)], fill=fill, width=max(2, int(w * 0.03)))
    fr = max(2.4, w * 0.055)
    d.ellipse([cx - fr, base - h * 1.24 - fr, cx + fr, base - h * 1.24 + fr], fill=fill)


def minaret(d, cx, base, w, h, fill):
    d.rectangle([cx - w / 2, base - h, cx + w / 2, base], fill=fill)
    d.ellipse([cx - w * 0.95, base - h - w * 0.75, cx + w * 0.95, base - h + w * 0.75], fill=fill)
    d.line([(cx, base - h - w * 0.6), (cx, base - h - w * 1.55)], fill=fill, width=max(2, int(w * 0.18)))
    d.ellipse([cx - w * 0.11, base - h - w * 1.72, cx + w * 0.11, base - h - w * 1.50], fill=fill)
    # balcony
    d.rectangle([cx - w * 0.95, base - h * 0.62, cx + w * 0.95, base - h * 0.52], fill=fill)


def skyline(img, base, fill, W):
    d = ImageDraw.Draw(img)
    lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(lay).rectangle([0, base, W, base + int(img.height * 0.07)],
                                  fill=fill + (255,))
    lay = lay.filter(ImageFilter.GaussianBlur(26))
    img.alpha_composite(lay)
    d = ImageDraw.Draw(img)
    # main dome cluster
    dome(d, W * 0.50, base + 2, W * 0.40, W * 0.24, fill)
    dome(d, W * 0.20, base + 2, W * 0.22, W * 0.13, fill)
    dome(d, W * 0.80, base + 2, W * 0.24, W * 0.14, fill)
    dome(d, W * 0.04, base + 2, W * 0.13, W * 0.08, fill)
    dome(d, W * 0.96, base + 2, W * 0.13, W * 0.08, fill)
    for cx, w, h in [(0.115, 0.030, 0.30), (0.335, 0.026, 0.26),
                     (0.665, 0.026, 0.26), (0.885, 0.030, 0.30)]:
        minaret(d, W * cx, base + 2, W * w, W * h, fill)


def lantern(img, path, cx, top_y, h, chain_from=0):
    lan = Image.open(path).convert("RGBA")
    s = h / lan.height
    lan = lan.resize((int(lan.width * s), int(lan.height * s)), Image.LANCZOS)
    d = ImageDraw.Draw(img)
    # chain
    d.line([(cx, chain_from), (cx, top_y + 4)], fill=(214, 176, 84), width=5)
    for k in range(3):
        yy = chain_from + (top_y - chain_from) * (k + 1) / 4.0
        d.ellipse([cx - 9, yy - 9, cx + 9, yy + 9], outline=(214, 176, 84), width=3)
    img.alpha_composite(lan, (int(cx - lan.width / 2), int(top_y)))


def ornament_diamond(d, cx, cy, r, fill, outline=None):
    d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)],
              fill=fill, outline=outline)


def frame(img, box, fill, line, inner, r=34):
    lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    d.rounded_rectangle(box, radius=r, fill=fill)
    img.alpha_composite(lay)
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = box
    d.rounded_rectangle(box, radius=r, outline=line, width=5)
    d.rounded_rectangle([x0 + 13, y0 + 13, x1 - 13, y1 - 13], radius=r - 10,
                        outline=inner, width=2)
    # corner flourishes: an arc tucked into each corner
    corners = [(x0, y0, 0), (x1, y0, 90), (x1, y1, 180), (x0, y1, 270)]
    for (cx, cy, a0) in corners:
        ix = cx + (16 if cx == x0 else -16)
        iy = cy + (16 if cy == y0 else -16)
        for rad in (30, 44):
            d.arc([ix - rad, iy - rad, ix + rad, iy + rad], a0, a0 + 90,
                  fill=inner, width=2)
    for (sx, sy) in [(1, 1), (-1, 1), (1, -1), (-1, -1)]:
        ornament_diamond(d, (x0 if sx > 0 else x1) + sx * 20,
                         (y0 if sy > 0 else y1) + sy * 20, 7, line)
    # top and bottom centre ornaments
    for cy in (y0, y1):
        ornament_diamond(d, img.width / 2, cy, 13, line)
        ornament_diamond(d, img.width / 2, cy, 6, fill)


def footer(d, cy, W, text, col, line_col):
    f = font(CAIRO, 27, "Bold")
    tw = d.textlength(text, font=f, direction="rtl", language="ar")
    ar(d, (W / 2, cy), text, f, col)
    gap = 26
    inner = tw / 2 + gap
    outer = W * 0.40
    for sgn in (-1, 1):
        x_start = W / 2 + sgn * inner
        x_end = W / 2 + sgn * outer
        d.line([(x_start, cy), (x_end, cy)], fill=line_col, width=2)
        ornament_diamond(d, x_start + sgn * 16, cy, 6, line_col)


def card(name, text, source, number, night=True, W=1080, H=1620):
    if night:
        base = vgrad(W, H, [(0.0, (74, 30, 104)), (0.34, (108, 62, 158)),
                            (0.62, (78, 36, 112)), (1.0, (48, 20, 74))])
        ink = (255, 250, 238)
        plate_ink = (60, 26, 92)
        sky_fill = (58, 26, 88)
        frame_fill = (34, 13, 56, 208)
        frame_line = (231, 197, 110)
        frame_inner = (198, 160, 62)
        foot_col = (240, 216, 150)
        moon_col = (255, 243, 205)
        bar_ink = (60, 26, 92)
    else:
        base = vgrad(W, H, [(0.0, (253, 249, 240)), (0.34, (248, 238, 220)),
                            (0.66, (243, 231, 210)), (1.0, (233, 216, 190))])
        ink = (43, 23, 69)
        plate_ink = (60, 26, 92)
        sky_fill = (214, 192, 158)
        frame_fill = (255, 253, 247, 235)
        frame_line = (201, 162, 39)
        frame_inner = (176, 137, 34)
        foot_col = (150, 112, 20)
        moon_col = (233, 202, 130)
        bar_ink = (60, 26, 92)

    # ---- fixed anchors, measured from the bottom of the card
    bar_w, bar_h = int(W * 0.46), int(W * 0.082)
    bar_x, bar_y = (W - bar_w) // 2, int(H * 0.800)
    foot_y = int(H * 0.920)
    fx0, fx1 = int(W * 0.075), int(W * 0.925)
    frame_bottom = int(H * 0.762)
    frame_top = int(H * 0.225)
    pad_h = int(W * 0.085)
    pad_v = int(H * 0.045)
    max_frame_h = frame_bottom - frame_top

    img = base.convert("RGBA")
    d = ImageDraw.Draw(img)
    f_body, lines, lh = fit_body(d, text, (fx1 - fx0) - 2 * pad_h,
                                 max_frame_h - 2 * pad_v)
    fy0 = frame_top
    fy1 = frame_bottom

    # ---- sky
    cloud(img, W * 0.18, H * 0.13, W * 0.55, H * 0.10,
          (255, 255, 255) if not night else (150, 108, 200), 60 if night else 90)
    cloud(img, W * 0.84, H * 0.20, W * 0.5, H * 0.09,
          (255, 255, 255) if not night else (150, 108, 200), 46 if night else 70)
    if night:
        stars(img, 120, int(fy0 * 0.95))
    skyline(img, fy0 + int(H * 0.012), sky_fill, W)
    crescent(img, W * 0.245, H * 0.062, W * 0.046, moon_col)
    lantern(img, RES + "drawable-nodpi/i3_lantern.png", W * 0.080, H * 0.055, W * 0.165)
    lantern(img, RES + "drawable-nodpi/i3_lantern.png", W * 0.920, H * 0.045, W * 0.180)

    # ---- app badge
    logo = Image.open(RES + "drawable-nodpi/ic_logo.webp").convert("RGBA")
    ls = int(W * 0.115)
    logo = logo.resize((ls, ls), Image.LANCZOS)
    lx, ly = (W - ls) // 2, int(H * 0.035)
    ring = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse([lx - 7, ly - 7, lx + ls + 7, ly + ls + 7],
                                 outline=(240, 208, 122), width=5)
    img.alpha_composite(ring)
    img.alpha_composite(logo, (lx, ly))

    # ---- name plate
    d = ImageDraw.Draw(img)
    ph = int(W * 0.078)
    f_name = font(NASKH, int(W * 0.042))
    f_sal = font(NASKH, int(W * 0.056))
    tw1 = d.textlength(NAME_MAIN, font=f_name)
    tw2 = d.textlength(NAME_SAL, font=f_sal)
    gap = W * 0.016
    tw = tw1 + gap + tw2
    pw = int(max(W * 0.34, tw + W * 0.085))
    px, py = (W - pw) // 2, ly + ls + int(H * 0.010)
    if night:
        lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ImageDraw.Draw(lay).rounded_rectangle([px, py, px + pw, py + ph],
                                             radius=int(ph * 0.42), fill=(52, 22, 82, 235))
        img.alpha_composite(lay)
        d = ImageDraw.Draw(img)
        d.rounded_rectangle([px, py, px + pw, py + ph], radius=int(ph * 0.42),
                            outline=(240, 208, 122), width=3)
        d.rounded_rectangle([px + 7, py + 7, px + pw - 7, py + ph - 7],
                            radius=int(ph * 0.34), outline=(198, 160, 62), width=1)
        name_col = (247, 226, 160)
    else:
        gold_plate(img, [px, py, px + pw, py + ph], int(ph * 0.42))
        d = ImageDraw.Draw(img)
        name_col = (52, 22, 82)
    cx = W / 2.0
    ry = py + ph / 2
    ar(d, (cx + tw / 2.0, ry), NAME_MAIN, f_name, name_col, anchor="rm")
    ar(d, (cx + tw / 2.0 - tw1 - gap, ry - H * 0.004), NAME_SAL, f_sal, name_col, anchor="rm")

    # ---- the frame and the hadith
    frame(img, [fx0, fy0, fx1, fy1], frame_fill, frame_line, frame_inner)
    d = ImageDraw.Draw(img)
    body_top = fy0 + pad_v
    body_bottom = fy1 - pad_v
    y = body_top + ((body_bottom - body_top) - lh * len(lines)) / 2.0
    for ln in lines:
        ar(d, (fx1 - pad_h, y + lh / 2.0), ln, f_body, ink, anchor="rm")
        y += lh

    # ---- source bar
    gold_plate(img, [bar_x, bar_y, bar_x + bar_w, bar_y + bar_h], int(bar_h * 0.5))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([bar_x + 6, bar_y + 6, bar_x + bar_w - 6, bar_y + bar_h - 6],
                        radius=int(bar_h * 0.44), outline=(120, 88, 14), width=1)
    f_src = font(CAIRO, int(W * 0.031), "Bold")
    ar(d, (W / 2, bar_y + bar_h / 2 + 2), source + "، رقم " + ar_num(number),
       f_src, bar_ink)

    # ---- footer
    footer(d, foot_y, W, "صحيح البخاري وصحيح مسلم", foot_col, foot_col)

    img.convert("RGB").save(OUT + name + ".png")
    print("wrote", OUT + name + ".png", W, "x", H)


NAWAWI = ("«إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى، فمن كانت هجرته إلى دنيا يصيبها، "
          "أو إلى امرأة ينكحها، فهجرته إلى ما هاجر إليه».")
SHORT = "«لا تكذبوا علي فإنه من يكذب علي يلج النار»."
LONG = ("«ثلاث من كن فيه وجد حلاوة الإيمان: أن يكون الله ورسوله أحب إليه مما سواهما، "
        "وأن يحب المرء لا يحبه إلا لله، وأن يكره أن يعود في الكفر كما يكره أن يقذف في النار».")

if __name__ == "__main__":
    which = sys.argv[1] if len(sys.argv) > 1 else "all"
    if which in ("all", "night"):
        card("share-v2-night", NAWAWI, "صحيح البخاري", "1", True)
    if which in ("all", "light"):
        card("share-v2-light", NAWAWI, "صحيح البخاري", "1", False)
    if which in ("all", "short"):
        card("share-v2-short", SHORT, "صحيح مسلم", "1", False)
        card("share-v2-long", LONG, "صحيح البخاري", "16", True)
