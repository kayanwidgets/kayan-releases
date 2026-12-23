#!/usr/bin/env python3
"""The floating tasbih as a real misbaha, drawn over a phone screen at real size."""
import math
from PIL import Image, ImageDraw, ImageFont, ImageFilter

import misbaha as M

W, H = 1080, 2340
DENS = 2.75          # his screen: 1080 px wide over 393 dp
OUT = "/downloads/shots/"


def dp(v):
    return v * DENS


def ar_text(d, xy, s, f, fill, anchor="mm"):
    d.text(xy, s, font=f, fill=fill, anchor=anchor, direction="rtl", language="ar")


def app_screen(night=False):
    """A plain chat app underneath, so the bubble is seen over another app."""
    top = (250, 250, 252) if not night else (18, 18, 22)
    bot = (255, 255, 255) if not night else (10, 10, 13)
    img = Image.new("RGB", (W, H), top)
    d = ImageDraw.Draw(img)
    for y in range(H):
        d.line([(0, y), (W, y)], fill=M.lerp(top, bot, y / (H - 1.0)))
    d = ImageDraw.Draw(img)
    d._image = img

    bar = (255, 255, 255) if not night else (28, 28, 34)
    line = (232, 232, 236) if not night else (38, 38, 46)
    txt = (28, 28, 32) if not night else (235, 235, 240)
    sub = (150, 150, 158) if not night else (140, 140, 150)

    # status bar
    d.text((60, 62), "٩:٤١", font=M.font(M.CAIRO, 34, "Bold"), fill=txt, anchor="lm", direction="ltr")
    d.rounded_rectangle([W - 150, 46, W - 60, 80], radius=8, outline=sub, width=4)
    d.rounded_rectangle([W - 144, 52, W - 96, 74], radius=4, fill=sub)

    # header
    d.rectangle([0, 110, W, 300], fill=bar)
    d.rounded_rectangle([60, 170, 560, 240], radius=35, fill=line)
    d.ellipse([W - 150, 165, W - 70, 245], fill=(90, 170, 130) if not night else (46, 110, 84))
    ar_text(d, (W - 176, 205), "المحادثات", M.font(M.CAIRO, 52, "Black"), txt, anchor="rm")

    # rows
    y = 340
    names = ["أحمد", "منى", "الشغل", "محمود", "الأسرة", "سارة", "محمد"]
    for i, n in enumerate(names):
        d.ellipse([70, y + 10, 190, y + 130], fill=[(210, 200, 240), (200, 225, 210),
                                                   (240, 215, 200), (205, 215, 240),
                                                   (235, 205, 215), (215, 230, 235),
                                                   (225, 220, 205)][i])
        ar_text(d, (W - 230, y + 45), n, M.font(M.CAIRO, 44, "Bold"), txt, anchor="rm")
        d.rounded_rectangle([W - 700, y + 95, W - 320, y + 125], radius=14, fill=line)
        d.rounded_rectangle([W - 160, y + 45, W - 90, y + 75], radius=12, fill=line)
        d.line([(70, y + 165), (W - 70, y + 165)], fill=line, width=3)
        y += 190

    # bottom bar
    d.rectangle([0, H - 170, W, H], fill=bar)
    for i in range(4):
        cx = 150 + i * 260
        d.rounded_rectangle([cx - 34, H - 118, cx + 34, H - 60], radius=14,
                            fill=(120, 120, 130) if i else (95, 65, 190))
    return img


def bubble(img, cx, cy, loop_dp, count, night=False, mode="bar"):
    """Draws the floating misbaha centred at (cx, cy) with the loop at loop_dp."""
    d = ImageDraw.Draw(img)
    d._image = img
    D = dp(loop_dp)
    R = D / 2.0
    bead_r = math.pi * R / 33.0 * 0.88
    n = 33
    gap = 17.0                     # degrees left open at the bottom for the imam
    start, end = 90 + gap, 90 + 360 - gap
    angles = [start + (end - start) * i / (n - 1.0) for i in range(n)]
    pts = [(cx + R * math.cos(math.radians(a)), cy + R * math.sin(math.radians(a))) for a in angles]

    gold = (201, 162, 39) if not night else (242, 203, 85)
    ink = (43, 23, 69) if not night else (245, 217, 143)
    face = (255, 250, 238) if not night else (38, 20, 64)

    # the plate the beads sit on, so the count reads over any app
    pad = bead_r * 1.9
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.ellipse([cx - R - pad, cy - R - pad + 8, cx + R + pad, cy + R + pad + 8], fill=(0, 0, 0, 90))
    shadow = shadow.filter(ImageFilter.GaussianBlur(18))
    img.paste(Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB"), (0, 0))
    d = ImageDraw.Draw(img)
    d._image = img
    d.ellipse([cx - R - pad, cy - R - pad, cx + R + pad, cy + R + pad], fill=face)

    M.cord(d, pts, bead_r * 0.50, night)
    imam_pt = (cx, cy + R + bead_r * 0.5)
    M.cord(d, [pts[0], ((pts[0][0] + cx) / 2.0, pts[0][1] + bead_r), imam_pt], bead_r * 0.50, night)
    M.cord(d, [pts[-1], ((pts[-1][0] + cx) / 2.0, pts[-1][1] + bead_r), imam_pt], bead_r * 0.50, night)
    sprite = M.bead(int(bead_r), night)
    for (x, y) in pts:
        img.paste(sprite, (int(x - bead_r), int(y - bead_r)), sprite)
    d = ImageDraw.Draw(img)
    d._image = img

    # imam and tassel, hanging from the gap
    imam_x = cx
    imam_y = cy + R + bead_r * 0.4
    iw, ih = bead_r * 1.7, bead_r * 3.6
    bottom = M.imam(d, imam_x, imam_y, iw, ih, night)
    tassel_len = bead_r * 3.9
    M.tassel(d, imam_x, bottom - 2, iw * 1.7, tassel_len, night)
    tassel_bottom = bottom - 2 + tassel_len

    # the count inside the loop
    size = int(R * 0.92)
    f = M.font(M.CAIRO, size, "Black")
    while d.textlength(count, font=f) > R * 1.35 and size > 10:
        size -= 2
        f = M.font(M.CAIRO, size, "Black")
    d.text((cx, cy + R * 0.02), count, font=f, fill=ink, anchor="mm", direction="ltr")

    # the two controls the user asked for: إلغاء and تغيير الذكر
    if mode == "bar":
        fw = M.font(M.CAIRO, int(dp(11)), "Bold")

        def tw(t):
            b = d.textbbox((0, 0), t, font=fw, direction="rtl", language="ar")
            return b[2] - b[0]

        ph = dp(30)
        padx = dp(12)
        w_change = max(dp(58), tw("تغيير الذكر") + 2 * padx)
        w_cancel = max(dp(46), tw("إلغاء") + 2 * padx)
        g = dp(8)
        total = w_change + g + w_cancel
        bar_top = tassel_bottom + dp(14)      # the tassel ends clear above the buttons
        x = cx + total / 2.0
        for lab, w in (("تغيير الذكر", w_change), ("إلغاء", w_cancel)):
            d.rounded_rectangle([x - w, bar_top, x, bar_top + ph], radius=ph / 2,
                                fill=face, outline=gold, width=max(2, int(dp(1.6))))
            ar_text(d, (x - w / 2.0, bar_top + ph / 2.0), lab, fw, ink)
            x -= w + g
    elif mode == "side":
        r_btn = dp(17)
        for sign, kind in ((1, "close"), (-1, "change")):
            bx = cx + sign * (R * 0.72)
            by = cy + R * 0.80
            d.ellipse([bx - r_btn, by - r_btn, bx + r_btn, by + r_btn],
                      fill=face, outline=gold, width=max(2, int(dp(1.6))))
            if kind == "close":
                k = r_btn * 0.42
                d.line([(bx - k, by - k), (bx + k, by + k)], fill=ink, width=max(2, int(dp(1.8))))
                d.line([(bx + k, by - k), (bx - k, by + k)], fill=ink, width=max(2, int(dp(1.8))))
            else:
                rr = r_btn * 0.52
                d.arc([bx - rr, by - rr, bx + rr, by + rr], 40, 320, fill=ink,
                      width=max(2, int(dp(1.8))))
                d.polygon([(bx + rr * 0.95, by - rr * 0.30), (bx + rr * 1.45, by + rr * 0.10),
                           (bx + rr * 0.70, by + rr * 0.28)], fill=ink)
    return img


def scene(night, loop_dp, count, cx_frac, cy_frac, name, mode="bar"):
    img = app_screen(night)
    bubble(img, W * cx_frac, H * cy_frac, loop_dp, count, night, mode)
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png")


def detail(name, mode="bar"):
    """A close-up on a plain ground, to judge the craft of the shape."""
    bg = (251, 243, 226)
    img = Image.new("RGB", (1200, 1560), bg)
    d = ImageDraw.Draw(img)
    for y in range(1560):
        d.line([(0, y), (1200, y)], fill=M.lerp((255, 252, 244), (240, 226, 200), y / 1559.0))
    bubble(img, 600, 520, 300, "٤٧", False, mode)
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png")


if __name__ == "__main__":
    scene(False, 120, "٤٧", 0.74, 0.18, "float-misbaha-final-light", "bar")
    scene(True, 120, "٤٧", 0.26, 0.60, "float-misbaha-final-dark", "bar")
    scene(False, 120, "٤٧", 0.74, 0.18, "float-misbaha-side-light", "side")
    detail("float-misbaha-final-detail", "bar")
