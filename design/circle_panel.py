#!/usr/bin/env python3
"""His first shape, made a perfect circle: the count, «من ١٠٠٠٠», the gold bead ring
that lights up at the goal, and the two buttons inside the circle."""
import math
from PIL import Image, ImageDraw, ImageFilter

import misbaha as M
import float_misbaha as F

OUT = "/downloads/shots/"
DENS = F.DENS
dp = F.dp


def sphere(r, hi, mid, edge, rim, gloss_a=165):
    """A glossy sphere sprite in any palette, same light direction as the gold bead."""
    ss = 2
    d = int(2 * r * ss)
    img = Image.new("RGBA", (d, d), (0, 0, 0, 0))
    px = img.load()
    cx = cy = d / 2.0
    for y in range(d):
        for x in range(d):
            dx = (x - cx) / (r * ss)
            dy = (y - cy) / (r * ss)
            dist = math.hypot(dx, dy)
            if dist > 1.0:
                continue
            lx = (x - cx + 0.38 * r * ss) / (r * ss)
            ly = (y - cy + 0.42 * r * ss) / (r * ss)
            t = min(1.0, math.hypot(lx, ly) * 0.92)
            col = M.lerp(hi, mid, t / 0.55) if t < 0.55 else M.lerp(mid, edge, (t - 0.55) / 0.45)
            if dist > 0.90:
                col = M.lerp(col, rim, (dist - 0.90) / 0.10)
            a = 255 if dist <= 0.965 else int(255 * (1 - (dist - 0.965) / 0.035))
            px[x, y] = (col[0], col[1], col[2], a)
    img = img.resize((int(2 * r), int(2 * r)), Image.LANCZOS)
    h = Image.new("RGBA", (d, d), (0, 0, 0, 0))
    hd = ImageDraw.Draw(h)
    hx = d * 0.5 - r * ss * 0.34
    hy = d * 0.5 - r * ss * 0.40
    hd.ellipse([hx - r * ss * 0.17, hy - r * ss * 0.13,
                hx + r * ss * 0.17, hy + r * ss * 0.13], fill=(255, 255, 255, gloss_a))
    h = h.filter(ImageFilter.GaussianBlur(r * 0.055 * ss)).resize((int(2 * r), int(2 * r)), Image.LANCZOS)
    img.alpha_composite(h)
    return img


def bead_ring(img, d, cx, cy, R, beadR, lit, night):
    """33 beads on the rim, the first `lit` bright, the rest pale: the ring fills as he counts."""
    n = 33
    dim_a = 0.42 if not night else 0.55
    for i in range(n):
        a = math.radians(-90 + 360.0 * i / n)
        x = cx + math.cos(a) * R
        y = cy + math.sin(a) * R
        if i >= lit:
            if night:
                sprite = sphere(int(beadR), (150, 120, 220), (108, 74, 176), (58, 32, 104), (34, 18, 62), 120)
            else:
                sprite = sphere(int(beadR), (252, 246, 226), (238, 224, 186), (206, 182, 132), (170, 142, 92), 150)
        else:
            sprite = M.bead(int(beadR), night)
        img.paste(sprite, (int(x - beadR), int(y - beadR)), sprite)


def circle(img, cx, cy, D, count, target, lit, night, name_top=True):
    d = ImageDraw.Draw(img)
    d._image = img
    R = D / 2.0
    face = (255, 250, 238) if not night else (38, 20, 64)
    ink = (43, 23, 69) if not night else (245, 217, 143)
    gold = (201, 162, 39) if not night else (242, 203, 85)

    # soft shadow, then the disc
    sh = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.ellipse([cx - R, cy - R + 10, cx + R, cy + R + 10], fill=(0, 0, 0, 95))
    sh = sh.filter(ImageFilter.GaussianBlur(20))
    img.paste(Image.alpha_composite(img.convert("RGBA"), sh).convert("RGB"), (0, 0))
    d = ImageDraw.Draw(img)
    d._image = img
    d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=face)

    # beads on the rim, sized so neighbours touch
    beadR = math.pi * R / 33.0 * 0.96
    beadR = math.pi * (R - beadR * 1.02) / 33.0 * 0.96
    bead_ring(img, d, cx, cy, R - beadR * 1.02, beadR, lit, night)

    # the dhikr name, small, at the top inside the ring
    if name_top:
        f = M.font(M.CAIRO, int(D * 0.048), "Bold")
        t = "سبحان الله وبحمده"
        while d.textlength(t, font=f) > R * 1.05 and f.size > 10:
            f = M.font(M.CAIRO, f.size - 2, "Bold")
        F.ar_text(d, (cx, cy - R * 0.60), t, f, ink)

    # the count, then «من ١٠٠٠٠»
    size = int(D * 0.27)
    f = M.font(M.CAIRO, size, "Black")
    while d.textlength(count, font=f) > R * 1.30 and size > 12:
        size -= 2
        f = M.font(M.CAIRO, size, "Black")
    bb = d.textbbox((0, 0), count, font=f, direction="ltr")
    ch = bb[3] - bb[1]
    ft = M.font(M.CAIRO, int(D * 0.055), "Bold")
    target_text = "من " + target
    tb = d.textbbox((0, 0), target_text, font=ft, direction="rtl", language="ar")
    th = tb[3] - tb[1]
    gap = D * 0.02
    block = ch + gap + th
    top = cy + R * 0.02 - block / 2.0
    d.text((cx, top + ch / 2.0), count, font=f, fill=ink, anchor="mm", direction="ltr")
    F.ar_text(d, (cx, top + ch + gap + th / 2.0), target_text, ft, ink, anchor="mm")

    # the two buttons, inside the circle so the bubble stays a perfect disc
    fw = M.font(M.CAIRO, int(D * 0.040), "Bold")
    ph = D * 0.094
    padx = D * 0.035
    w_change = max(D * 0.17, d.textlength("تغيير الذكر", font=fw) + 2 * padx)
    w_cancel = max(D * 0.135, d.textlength("إلغاء", font=fw) + 2 * padx)
    g = D * 0.024
    total = w_change + g + w_cancel
    bar_top = cy + R * 0.46
    x = cx + total / 2.0
    for lab, w in (("تغيير الذكر", w_change), ("إلغاء", w_cancel)):
        d.rounded_rectangle([x - w, bar_top, x, bar_top + ph], radius=ph / 2,
                            fill=face, outline=gold, width=max(2, int(dp(1.6))))
        F.ar_text(d, (x - w / 2.0, bar_top + ph / 2.0), lab, fw, ink)
        x -= w + g
    return img


def scene(night, D_dp, cx_frac, cy_frac, name):
    img = F.app_screen(night)
    D = dp(D_dp)
    circle(img, F.W * cx_frac, F.H * cy_frac, D, "٤٧", "١٠٠٠٠", 12, night)
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png", D_dp, "dp")


def detail(name, D_dp=340):
    img = Image.new("RGB", (1300, 1300), (251, 243, 226))
    d = ImageDraw.Draw(img)
    for y in range(1300):
        d.line([(0, y), (1300, y)], fill=M.lerp((255, 252, 244), (240, 226, 200), y / 1299.0))
    circle(img, 650, 650, 1140, "٤٧", "١٠٠٠٠", 12, False)
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png")


if __name__ == "__main__":
    scene(False, 340, 0.50, 0.34, "circle-panel-light")
    scene(True, 340, 0.50, 0.34, "circle-panel-dark")
    scene(False, 280, 0.52, 0.36, "circle-panel-280-light")
    scene(True, 280, 0.52, 0.36, "circle-panel-280-dark")
    detail("circle-panel-detail")
