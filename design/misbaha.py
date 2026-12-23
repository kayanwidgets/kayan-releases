#!/usr/bin/env python3
"""Mockups of the tasbih screen drawn as a real misbaha, in the app's palette."""
import math
from PIL import Image, ImageDraw, ImageFont, ImageFilter

W, H = 1080, 2340
FONT_DIR = "/workspace/hadith/app/src/main/res/font/"
OUT = "/downloads/shots/"

CAIRO = FONT_DIR + "cairo.ttf"
NASKH = FONT_DIR + "noto_naskh.ttf"


def font(path, size, weight=None):
    f = ImageFont.truetype(path, size)
    if weight:
        try:
            names = [n.decode() if isinstance(n, bytes) else n
                     for n in f.get_variation_names()]
            for n in names:
                if weight.lower() in n.lower():
                    f.set_variation_by_name(n)
                    break
        except Exception:
            pass
    return f


def text(d, xy, s, f, fill, anchor="mm", stroke=0, stroke_fill=None):
    d.text(xy, s, font=f, fill=fill, anchor=anchor, direction="rtl", language="ar",
           stroke_width=stroke, stroke_fill=stroke_fill)


def lerp(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(3))


def bead_sprite(r, night=False):
    """A gold sphere: body gradient, dark rim, one specular highlight."""
    ss = 3
    d = int(2 * r * ss)
    img = Image.new("RGBA", (d, d), (0, 0, 0, 0))
    px = img.load()
    cx = cy = d / 2.0
    hi = (255, 249, 219) if not night else (255, 244, 200)
    mid = (232, 196, 92) if not night else (222, 184, 78)
    edge = (150, 108, 26) if not night else (140, 100, 24)
    rim = (94, 66, 16) if not night else (86, 58, 14)
    for y in range(d):
        for x in range(d):
            dx = (x - cx) / (r * ss)
            dy = (y - cy) / (r * ss)
            dist = math.hypot(dx, dy)
            if dist > 1.0:
                continue
            lx = (x - cx + 0.38 * r * ss) / (r * ss)
            ly = (y - cy + 0.42 * r * ss) / (r * ss)
            ld = math.hypot(lx, ly)
            t = min(1.0, ld * 0.92)
            if t < 0.55:
                col = lerp(hi, mid, t / 0.55)
            else:
                col = lerp(mid, edge, (t - 0.55) / 0.45)
            # darken towards the very rim for roundness
            if dist > 0.90:
                col = lerp(col, rim, (dist - 0.90) / 0.10)
            a = 255
            if dist > 0.965:
                a = int(255 * (1 - (dist - 0.965) / 0.035))
            px[x, y] = (col[0], col[1], col[2], a)
    img = img.resize((int(2 * r), int(2 * r)), Image.LANCZOS)
    return img


def add_highlight(img, r):
    ss = 4
    d = int(2 * r * ss)
    h = Image.new("RGBA", (d, d), (0, 0, 0, 0))
    hd = ImageDraw.Draw(h)
    hx = d * 0.5 - r * ss * 0.34
    hy = d * 0.5 - r * ss * 0.40
    rw = r * ss * 0.17
    rh = r * ss * 0.13
    hd.ellipse([hx - rw, hy - rh, hx + rw, hy + rh], fill=(255, 255, 255, 165))
    h = h.filter(ImageFilter.GaussianBlur(r * 0.055 * ss))
    h = h.resize((int(2 * r), int(2 * r)), Image.LANCZOS)
    img.alpha_composite(h)


def bead(r, night=False):
    img = bead_sprite(r, night)
    add_highlight(img, r)
    return img


def cord(d, pts, width, night=False):
    col = (75, 30, 140) if not night else (58, 31, 99)
    dark = (40, 14, 84) if not night else (28, 14, 52)
    for i in range(len(pts) - 1):
        d.line([pts[i], pts[i + 1]], fill=dark, width=int(width * 1.45))
    for i in range(len(pts) - 1):
        d.line([pts[i], pts[i + 1]], fill=col, width=int(width))


def imam(d, cx, top, w, h, night=False):
    """The elongated separator bead with its ribs, gold like the beads."""
    hi = (255, 246, 205)
    mid = (226, 188, 84)
    edge = (146, 104, 24)
    w = int(round(w)); h = int(round(h))
    body = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = body.load()
    for y in range(h):
        for x in range(w):
            nx = (x - w / 2.0) / (w / 2.0)
            dist = abs(nx)
            if dist > 1:
                continue
            # rounded ends
            cap = h * 0.16
            if y < cap:
                yy = (cap - y) / cap
                if nx * nx + yy * yy > 1:
                    continue
            if y > h - cap:
                yy = (y - (h - cap)) / cap
                if nx * nx + yy * yy > 1:
                    continue
            t = min(1.0, dist * 0.95)
            col = lerp(hi, mid, min(1.0, t / 0.6)) if t < 0.6 else lerp(mid, edge, (t - 0.6) / 0.4)
            if dist > 0.88:
                col = lerp(col, (92, 64, 14), (dist - 0.88) / 0.12)
            a = 255 if dist < 0.95 else int(255 * (1 - (dist - 0.95) / 0.05))
            px[x, y] = (col[0], col[1], col[2], a)
    d._image.paste(body, (int(cx - w / 2), int(top)), body)
    # ribs
    for k in (0.34, 0.50, 0.66):
        y = top + h * k
        d.line([(cx - w * 0.40, y), (cx + w * 0.40, y)], fill=(112, 78, 20), width=max(2, int(w * 0.045)))
    return top + h


def tassel(d, cx, top, width, length, night=False):
    """A gold cap, then the skirt of threads."""
    cap_h = length * 0.16
    d.rounded_rectangle([cx - width * 0.26, top, cx + width * 0.26, top + cap_h],
                        radius=width * 0.10, fill=(214, 174, 74), outline=(112, 78, 20), width=3)
    band = top + cap_h
    d.rounded_rectangle([cx - width * 0.30, band, cx + width * 0.30, band + cap_h * 0.34],
                        radius=width * 0.06, fill=(198, 156, 62), outline=(112, 78, 20), width=3)
    top_threads = band + cap_h * 0.34
    n = 34
    for i in range(n):
        f = i / (n - 1.0)
        x0 = cx - width * 0.24 + width * 0.48 * f
        x1 = cx - width * 0.42 + width * 0.84 * f
        col = (109, 40, 217) if i % 2 == 0 else (75, 30, 140)
        d.line([(x0, top_threads), (x1, top + length)], fill=col, width=max(3, int(width * 0.040)))
    # a gold ring where the threads leave the cap
    d.line([(cx - width * 0.26, top_threads), (cx + width * 0.26, top_threads)],
           fill=(150, 108, 26), width=max(2, int(width * 0.05)))


def screen(night, tilt, sag, name):
    bg_top = (255, 252, 244) if not night else (27, 15, 51)
    bg_bot = (243, 230, 206) if not night else (14, 8, 30)
    img = Image.new("RGB", (W, H), bg_top)
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1.0)
        d.line([(0, y), (W, y)], fill=lerp(bg_top, bg_bot, t))
    d = ImageDraw.Draw(img)
    d._image = img

    gold = (201, 162, 39) if not night else (242, 203, 85)
    ink = (43, 23, 69) if not night else (245, 217, 143)
    purple = (58, 31, 99) if not night else (42, 21, 71)
    cream = (255, 246, 226) if not night else (42, 21, 71)

    # the frame
    d.rounded_rectangle([26, 26, W - 26, H - 26], radius=54, outline=gold, width=6)

    # header
    d.rounded_rectangle([250, 70, 830, 186], radius=58, fill=purple, outline=gold, width=4)
    text(d, (540, 130), "السبحة الإلكترونية", font(CAIRO, 56, "Black"), (255, 255, 255))
    # back, on the right
    d.ellipse([W - 186, 78, W - 74, 190], fill=purple, outline=gold, width=4)
    d.line([(W - 156, 134), (W - 104, 134)], fill=(255, 255, 255), width=6)
    d.line([(W - 140, 118), (W - 156, 134), (W - 140, 150)], fill=(255, 255, 255), width=6)

    # dhikr chip
    d.rounded_rectangle([190, 220, 890, 330], radius=56, fill=cream, outline=gold, width=4)
    text(d, (540, 274), "سبحان الله وبحمده", font(NASKH, 52), ink)

    cx, cy = 540, 950
    rx, ry = 352, 322
    R = 40

    def pos(a_deg):
        a = math.radians(a_deg + tilt)
        x = cx + rx * math.cos(a)
        y = cy + ry * math.sin(a)
        # a natural sag along the lower half
        if math.sin(a) > 0:
            y += sag * math.sin(a)
        return x, y

    # the strand: 33 beads, with the gap at the bottom where the imam sits
    gap = 21.0
    start, end = 90 + gap, 90 + 360 - gap
    angles = [start + (end - start) * i / 32.0 for i in range(33)]
    pts = [pos(a) for a in angles]

    # cord first, so the beads sit on it
    cord_pts = pts + [pos(end + 3)]
    cord(d, cord_pts, R * 0.30, night)
    # the two ends running into the imam
    a_imam = (end + (start + 360)) / 2.0
    imam_x, imam_y = pos(a_imam)
    imam_top_pt = (imam_x, imam_y + 40)
    cord(d, [pts[0], ((pts[0][0] + imam_x) / 2.0, pts[0][1] + 26), imam_top_pt], R * 0.30, night)
    cord(d, [pts[-1], ((pts[-1][0] + imam_x) / 2.0, pts[-1][1] + 26), imam_top_pt], R * 0.30, night)

    sprite = bead(R, night)

    # shadows under the beads
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    for (x, y) in pts:
        sd.ellipse([x - R * 0.92, y - R * 0.80 + R * 0.34, x + R * 0.92, y + R * 0.86 + R * 0.34],
                   fill=(60, 40, 10, 70))
    shadow = shadow.filter(ImageFilter.GaussianBlur(R * 0.34))
    img.paste(Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB"), (0, 0))
    d = ImageDraw.Draw(img)
    d._image = img

    for i in range(len(pts) - 1):
        kx = (pts[i][0] + pts[i + 1][0]) / 2.0
        ky = (pts[i][1] + pts[i + 1][1]) / 2.0
        d.ellipse([kx - R * 0.13, ky - R * 0.13, kx + R * 0.13, ky + R * 0.13],
                  fill=(120, 84, 22))
    for (x, y) in pts:
        img.paste(sprite, (int(x - R), int(y - R)), sprite)
    d = ImageDraw.Draw(img)
    d._image = img

    # the imam and its tassel, hanging straight down from the gap
    imam_w, imam_h = R * 1.45, R * 3.2
    imam_top = imam_y + 34
    imam_bottom = imam(d, imam_x, imam_top, imam_w, imam_h, night)
    tassel(d, imam_x, imam_bottom - 8, imam_w * 1.85, 150, night)

    # the count inside the loop
    d.text((cx, cy - 40), "٣٣", font=font(CAIRO, 230, "Black"), fill=ink, anchor="mm", direction="ltr")
    text(d, (cx, cy + 120), "من ١٠٠", font(NASKH, 62), ink)

    # the bar
    bar_y = 1650
    d.rounded_rectangle([150, bar_y, 810, bar_y + 46], radius=23, fill=(236, 226, 204) if not night else (52, 30, 88))
    d.rounded_rectangle([150, bar_y, 150 + 660 * 0.33, bar_y + 46], radius=23, fill=(109, 40, 217) if not night else (168, 120, 255))
    d.text((890, bar_y + 24), "٣٣٪", font=font(CAIRO, 46, "Bold"), fill=ink, anchor="mm", direction="ltr")

    # three controls
    labels = ["تصفير", "هدف", "ذكر جديد"]
    xs = [200, 540, 880]
    for lab, x in zip(labels, xs):
        d.rounded_rectangle([x - 140, 1745, x + 140, 1861], radius=52, fill=cream, outline=gold, width=4)
        text(d, (x, 1803), lab, font(CAIRO, 44, "Bold"), ink)

    # the stats strip
    d.rounded_rectangle([110, 1925, W - 110, 2165], radius=44, fill=cream, outline=gold, width=4)
    text(d, (540, 2000), "إجمالي التسبيحات", font(CAIRO, 40, "Bold"), ink)
    d.text((540, 2080), "١٢٥٦", font=font(CAIRO, 66, "Black"), fill=ink, anchor="mm", direction="ltr")

    path = OUT + name + ".png"
    img.save(path)
    print("wrote", path)


if __name__ == "__main__":
    screen(False, 0, 0, "misbaha-light")
    screen(True, 0, 0, "misbaha-dark")
    screen(False, -16, 70, "misbaha-draped")


def bez(p0, p1, p2, t):
    x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
    y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
    return x, y


def strand_pts(p0, p1, p2, n, r0=0.0, r1=1.0):
    """n points, evenly spaced by arc length, between r0 and r1 of the curve."""
    samples = [bez(p0, p1, p2, r0 + (r1 - r0) * i / 400.0) for i in range(401)]
    dist = [0.0]
    for i in range(1, len(samples)):
        dist.append(dist[-1] + math.hypot(samples[i][0] - samples[i - 1][0],
                                          samples[i][1] - samples[i - 1][1]))
    total = dist[-1]
    out = []
    for k in range(n):
        want = total * k / (n - 1.0)
        j = 0
        while j < len(dist) - 1 and dist[j] < want:
            j += 1
        out.append(samples[j])
    return out


def screen_hanging(night, name):
    bg_top = (255, 252, 244) if not night else (27, 15, 51)
    bg_bot = (243, 230, 206) if not night else (14, 8, 30)
    img = Image.new("RGB", (W, H), bg_top)
    d = ImageDraw.Draw(img)
    for y in range(H):
        d.line([(0, y), (W, y)], fill=lerp(bg_top, bg_bot, y / (H - 1.0)))
    d = ImageDraw.Draw(img)
    d._image = img

    gold = (201, 162, 39) if not night else (242, 203, 85)
    ink = (43, 23, 69) if not night else (245, 217, 143)
    purple = (58, 31, 99) if not night else (42, 21, 71)
    cream = (255, 246, 226) if not night else (42, 21, 71)

    d.rounded_rectangle([26, 26, W - 26, H - 26], radius=54, outline=gold, width=6)
    d.rounded_rectangle([250, 70, 830, 186], radius=58, fill=purple, outline=gold, width=4)
    text(d, (540, 130), "السبحة الإلكترونية", font(CAIRO, 56, "Black"), (255, 255, 255))
    d.ellipse([W - 186, 78, W - 74, 190], fill=purple, outline=gold, width=4)
    d.line([(W - 156, 134), (W - 104, 134)], fill=(255, 255, 255), width=6)
    d.line([(W - 140, 118), (W - 156, 134), (W - 140, 150)], fill=(255, 255, 255), width=6)
    d.rounded_rectangle([190, 220, 890, 330], radius=56, fill=cream, outline=gold, width=4)
    text(d, (540, 274), "سبحان الله وبحمده", font(NASKH, 52), ink)

    R = 38
    top = (540, 500)
    bot = (540, 1480)
    left = strand_pts(top, (96, 1000), bot, 17, 0.04, 0.985)
    right = strand_pts(top, (984, 1000), bot, 16, 0.04, 0.985)
    pts = left + right

    # the ring it hangs from
    d.ellipse([540 - 32, 452, 540 + 32, 516], outline=gold, width=8)
    cord(d, left, R * 0.30, night)
    cord(d, right, R * 0.30, night)

    sprite = bead(R, night)
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    for (x, y) in pts:
        sd.ellipse([x - R * 0.92, y - R * 0.62, x + R * 0.92, y + R * 1.05], fill=(60, 40, 10, 70))
    shadow = shadow.filter(ImageFilter.GaussianBlur(R * 0.34))
    img.paste(Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB"), (0, 0))
    d = ImageDraw.Draw(img)
    d._image = img
    for (x, y) in pts:
        img.paste(sprite, (int(x - R), int(y - R)), sprite)
    d = ImageDraw.Draw(img)
    d._image = img

    imam_w, imam_h = R * 1.45, R * 3.0
    imam_bottom = imam(d, 540, bot[1] + 6, imam_w, imam_h, night)
    tassel(d, 540, imam_bottom - 8, imam_w * 1.85, 150, night)

    d.text((540, 930), "٣٣", font=font(CAIRO, 168, "Black"), fill=ink, anchor="mm", direction="ltr")
    text(d, (540, 1040), "من ١٠٠", font(NASKH, 56), ink)

    bar_y = 1760
    d.rounded_rectangle([150, bar_y, 810, bar_y + 46], radius=23,
                        fill=(236, 226, 204) if not night else (52, 30, 88))
    d.rounded_rectangle([150, bar_y, 150 + 660 * 0.33, bar_y + 46], radius=23,
                        fill=(109, 40, 217) if not night else (168, 120, 255))
    d.text((890, bar_y + 24), "٣٣٪", font=font(CAIRO, 46, "Bold"), fill=ink, anchor="mm", direction="ltr")
    for lab, x in zip(["تصفير", "هدف", "ذكر جديد"], [200, 540, 880]):
        d.rounded_rectangle([x - 140, 1845, x + 140, 1961], radius=52, fill=cream, outline=gold, width=4)
        text(d, (x, 1903), lab, font(CAIRO, 44, "Bold"), ink)
    d.rounded_rectangle([110, 2020, W - 110, 2210], radius=44, fill=cream, outline=gold, width=4)
    text(d, (540, 2085), "إجمالي التسبيحات", font(CAIRO, 40, "Bold"), ink)
    d.text((540, 2160), "١٢٥٦", font=font(CAIRO, 62, "Black"), fill=ink, anchor="mm", direction="ltr")

    path = OUT + name + ".png"
    img.save(path)
    print("wrote", path)
