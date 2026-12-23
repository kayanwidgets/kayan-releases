#!/usr/bin/env python3
"""Mockups: the real icon on a Samsung-style home screen and in the status bar.

Not a device screenshot: the wallpaper, the neighbouring apps and the shade are
drawn here at the real pixel sizes of a 1080x2340 phone, and the app's own icon
and notification mark are the shipped assets.
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 1080, 2340
OUT = "/downloads/shots/"
ICON = "/workspace/hadith/design/iconout/app-512.png"
NOTIF = "/workspace/hadith/design/iconout/notif-96.png"
FONT = "/workspace/hadith/app/src/main/res/font/cairo.ttf"
NASKH = "/workspace/hadith/app/src/main/res/font/noto_naskh.ttf"

STATUS_H = 74
WHITE = (255, 255, 255)


def ft(size, path=FONT, weight=None):
    f = ImageFont.truetype(path, size)
    if weight:
        try:
            f.set_variation_by_name(weight)
        except Exception:
            pass
    return f


def txt(d, xy, s, size, fill=WHITE, anchor="mm", path=FONT, weight=None):
    d.text(xy, s, font=ft(size, path, weight), fill=fill, anchor=anchor,
           direction="rtl", language="ar")


def squircle_mask(size, ratio=0.235):
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1],
                                        radius=int(size * 4 * ratio), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def circle_mask(size):
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse([0, 0, size * 4 - 1, size * 4 - 1], fill=255)
    return m.resize((size, size), Image.LANCZOS)


def paste_icon(canvas, path, size, xy, mask=None):
    ic = Image.open(path).convert("RGBA").resize((size, size), Image.LANCZOS)
    if mask is not None:
        ic.putalpha(mask)
    canvas.alpha_composite(ic, xy)


# ------------------------------------------------------------------ wallpaper
def wallpaper():
    img = Image.new("RGBA", (W, H), (12, 10, 24, 255))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        r = int(34 + 26 * t)
        g = int(40 + 24 * t)
        b = int(52 + 26 * t)
        d.line([(0, y), (W, y)], fill=(r, g, b, 255))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for (cx, cy, rr, col, a) in ((250, 480, 640, (92, 104, 126), 120),
                                 (900, 1500, 720, (60, 70, 92), 130),
                                 (500, 2050, 520, (150, 122, 88), 55)):
        gd.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=col + (a,))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(180)))
    # faint arabesque arcs
    lines = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ld = ImageDraw.Draw(lines)
    for i in range(9):
        r = 300 + i * 130
        ld.arc([W // 2 - r, 760 - r, W // 2 + r, 760 + r], 200, 340,
               fill=(214, 178, 110, 26), width=2)
    img.alpha_composite(lines.filter(ImageFilter.GaussianBlur(1)))
    return img


# ------------------------------------------------------------- neighbour icons
def glyph(size, bg, fg, kind, radius=0.235):
    """A plain, generic app tile: rounded square + one simple white glyph."""
    s = size * 4
    tile = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(tile)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * radius), fill=bg)
    u = s / 100.0
    cx = cy = s / 2

    def L(pts, w=7, col=fg):
        d.line([(cx + (x - 50) * u, cy + (y - 50) * u) for x, y in pts],
               fill=col, width=int(w * u), joint="curve")

    if kind == "phone":
        d.rounded_rectangle([cx - 22 * u, cy - 30 * u, cx + 22 * u, cy + 30 * u],
                            radius=int(9 * u), outline=fg, width=int(6 * u))
        d.ellipse([cx - 3 * u, cy + 20 * u, cx + 3 * u, cy + 26 * u], fill=fg)
    elif kind == "chat":
        d.rounded_rectangle([cx - 27 * u, cy - 22 * u, cx + 27 * u, cy + 16 * u],
                            radius=int(12 * u), fill=fg)
        d.polygon([(cx - 12 * u, cy + 14 * u), (cx - 2 * u, cy + 14 * u),
                   (cx - 12 * u, cy + 28 * u)], fill=fg)
    elif kind == "camera":
        d.rounded_rectangle([cx - 27 * u, cy - 18 * u, cx + 27 * u, cy + 20 * u],
                            radius=int(8 * u), outline=fg, width=int(6 * u))
        d.ellipse([cx - 10 * u, cy - 8 * u, cx + 10 * u, cy + 12 * u],
                  outline=fg, width=int(6 * u))
    elif kind == "gear":
        for i in range(8):
            a = math.radians(i * 45)
            d.line([(cx + math.cos(a) * 14 * u, cy + math.sin(a) * 14 * u),
                    (cx + math.cos(a) * 27 * u, cy + math.sin(a) * 27 * u)],
                   fill=fg, width=int(7 * u))
        d.ellipse([cx - 17 * u, cy - 17 * u, cx + 17 * u, cy + 17 * u],
                  outline=fg, width=int(7 * u))
    elif kind == "globe":
        d.ellipse([cx - 25 * u, cy - 25 * u, cx + 25 * u, cy + 25 * u],
                  outline=fg, width=int(6 * u))
        d.ellipse([cx - 11 * u, cy - 25 * u, cx + 11 * u, cy + 25 * u],
                  outline=fg, width=int(5 * u))
        d.line([(cx - 25 * u, cy), (cx + 25 * u, cy)], fill=fg, width=int(5 * u))
    elif kind == "photo":
        d.rounded_rectangle([cx - 26 * u, cy - 22 * u, cx + 26 * u, cy + 22 * u],
                            radius=int(7 * u), outline=fg, width=int(6 * u))
        d.ellipse([cx - 14 * u, cy - 10 * u, cx - 2 * u, cy + 2 * u], fill=fg)
        d.polygon([(cx - 18 * u, cy + 16 * u), (cx + 2 * u, cy - 4 * u),
                   (cx + 20 * u, cy + 16 * u)], fill=fg)
    elif kind == "clock":
        d.ellipse([cx - 25 * u, cy - 25 * u, cx + 25 * u, cy + 25 * u],
                  outline=fg, width=int(6 * u))
        L([(50, 50), (50, 32)], 6)
        L([(50, 50), (64, 58)], 6)
    elif kind == "calc":
        d.rounded_rectangle([cx - 22 * u, cy - 26 * u, cx + 22 * u, cy + 26 * u],
                            radius=int(6 * u), outline=fg, width=int(5 * u))
        d.rectangle([cx - 15 * u, cy - 19 * u, cx + 15 * u, cy - 6 * u], fill=fg)
        for i in range(3):
            for j in range(3):
                d.ellipse([cx - 15 * u + j * 11 * u, cy + 1 * u + i * 8 * u,
                           cx - 11 * u + j * 11 * u, cy + 5 * u + i * 8 * u], fill=fg)
    elif kind == "play":
        d.polygon([(cx - 18 * u, cy - 24 * u), (cx - 18 * u, cy + 24 * u),
                   (cx + 24 * u, cy)], fill=fg)
    elif kind == "mail":
        d.rounded_rectangle([cx - 26 * u, cy - 18 * u, cx + 26 * u, cy + 18 * u],
                            radius=int(6 * u), outline=fg, width=int(6 * u))
        L([(26, 33), (50, 55), (74, 33)], 6)
    elif kind == "bag":
        d.rounded_rectangle([cx - 24 * u, cy - 10 * u, cx + 24 * u, cy + 26 * u],
                            radius=int(6 * u), outline=fg, width=int(6 * u))
        d.arc([cx - 12 * u, cy - 28 * u, cx + 12 * u, cy - 4 * u], 180, 360,
              fill=fg, width=int(6 * u))
    elif kind == "folder":
        d.rounded_rectangle([cx - 28 * u, cy - 18 * u, cx + 28 * u, cy + 20 * u],
                            radius=int(6 * u), outline=fg, width=int(6 * u))
        d.line([(cx - 28 * u, cy - 18 * u), (cx - 28 * u, cy - 26 * u),
                (cx - 10 * u, cy - 26 * u), (cx - 6 * u, cy - 18 * u)],
               fill=fg, width=int(6 * u), joint="curve")
    elif kind == "cloud":
        d.ellipse([cx - 26 * u, cy - 6 * u, cx + 2 * u, cy + 22 * u], fill=fg)
        d.ellipse([cx - 6 * u, cy - 20 * u, cx + 24 * u, cy + 12 * u], fill=fg)
        d.ellipse([cx + 2 * u, cy - 2 * u, cx + 28 * u, cy + 22 * u], fill=fg)
        d.rectangle([cx - 24 * u, cy + 4 * u, cx + 26 * u, cy + 22 * u], fill=fg)
    elif kind == "music":
        d.ellipse([cx - 20 * u, cy + 6 * u, cx - 4 * u, cy + 20 * u], fill=fg)
        d.line([(cx - 4 * u, cy + 13 * u), (cx - 4 * u, cy - 22 * u)],
               fill=fg, width=int(6 * u))
        d.line([(cx - 4 * u, cy - 22 * u), (cx + 18 * u, cy - 16 * u)],
               fill=fg, width=int(6 * u))
    return tile.resize((size, size), Image.LANCZOS)


def status_bar(img, d, dark_icons=False, notif_mark=False):
    """Arabic locale mirrors the bar: clock on the right, system icons left."""
    col = (20, 20, 26) if dark_icons else WHITE
    d.text((W - 44, STATUS_H // 2 + 2), "3:45", font=ft(34, FONT, "Bold"), fill=col,
           anchor="rm", direction="ltr")
    x = 60
    # battery
    d.rounded_rectangle([x, STATUS_H // 2 - 13, x + 44, STATUS_H // 2 + 13],
                        radius=6, outline=col, width=3)
    d.rounded_rectangle([x + 4, STATUS_H // 2 - 9, x + 32, STATUS_H // 2 + 9],
                        radius=3, fill=col)
    d.rounded_rectangle([x - 8, STATUS_H // 2 - 6, x - 4, STATUS_H // 2 + 6],
                        radius=2, fill=col)
    x += 74
    for i, hgt in enumerate((10, 16, 22, 28)):
        d.rounded_rectangle([x + i * 9, STATUS_H // 2 + 14 - hgt,
                             x + 6 + i * 9, STATUS_H // 2 + 14], radius=2, fill=col)
    x += 56
    d.arc([x - 26, STATUS_H // 2 - 14, x + 26, STATUS_H // 2 + 30], 200, 340,
          fill=col, width=4)
    d.arc([x - 15, STATUS_H // 2 - 4, x + 15, STATUS_H // 2 + 26], 200, 340,
          fill=col, width=4)
    d.ellipse([x - 4, STATUS_H // 2 + 8, x + 4, STATUS_H // 2 + 16], fill=col)
    if notif_mark:
        x += 56
        m = Image.open(NOTIF).convert("RGBA").resize((24, 24), Image.LANCZOS)
        img.alpha_composite(m, (x, STATUS_H // 2 - 12))
        return ImageDraw.Draw(img)


# ------------------------------------------------------------------- home screen
NEIGHBOURS = [
    ("الهاتف", (52, 168, 108), "phone"),
    ("الرسائل", (58, 122, 214), "chat"),
    ("الكاميرا", (56, 56, 66), "camera"),
    ("الإعدادات", (108, 112, 124), "gear"),
    ("المتصفح", (214, 92, 78), "globe"),
    ("الصور", (198, 120, 62), "photo"),
    ("الساعة", (38, 46, 66), "clock"),
    ("الحاسبة", (66, 70, 84), "calc"),
    ("الفيديو", (196, 62, 72), "play"),
    ("البريد", (74, 108, 190), "mail"),
    ("الخرائط", (66, 148, 96), "globe"),
    ("الملاحظات", (208, 176, 68), "mail"),
    ("المتجر", (86, 100, 210), "bag"),
    ("الملفات", (72, 132, 196), "folder"),
    ("الطقس", (74, 150, 210), "cloud"),
    ("التقويم", (208, 88, 88), "calc"),
    ("الترجمة", (66, 120, 180), "globe"),
    ("الموسيقى", (168, 78, 150), "music"),
    ("التسجيل", (196, 84, 84), "phone"),
]


def home_screen():
    img = wallpaper()
    d = ImageDraw.Draw(img)
    status_bar(img, d)

    cols, cell = 5, W // 5
    icon = 132
    label_dy = icon + 34
    grid = [("هدي النبي ﷺ", None, "app")]
    for name, col, kind in NEIGHBOURS:
        grid.append((name, (col, kind), None))

    top = 220
    for idx, (name, spec, special) in enumerate(grid[:20]):
        r, c = divmod(idx, cols)
        cx = W - (c * cell + cell // 2) - 8
        cy = top + r * 330
        if special == "app":
            paste_icon(img, ICON, icon, (cx - icon // 2, cy), squircle_mask(icon))
        else:
            col, kind = spec
            img.alpha_composite(glyph(icon, col, (255, 255, 255), kind),
                                (cx - icon // 2, cy))
        d = ImageDraw.Draw(img)
        txt(d, (cx, cy + label_dy), name, 26 if special else 28,
            (238, 234, 245), anchor="ma", path=NASKH if special else FONT)

    # page dots
    dots = Image.new("RGBA", (W, 40), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dots)
    for i in range(4):
        x = W // 2 - 60 + i * 40
        dd.ellipse([x, 6, x + 12, 18],
                   fill=(255, 255, 255, 235) if i == 1 else (255, 255, 255, 90))
    img.alpha_composite(dots, (0, 1500))
    d = ImageDraw.Draw(img)
    dock = [("الهاتف", (52, 168, 108), "phone"), ("الرسائل", (58, 122, 214), "chat"),
            ("المتصفح", (214, 92, 78), "globe"), ("الكاميرا", (56, 56, 66), "camera")]
    for i, (name, col, kind) in enumerate(dock):
        cx = W - 160 - i * 253
        img.alpha_composite(glyph(120, col, (255, 255, 255), kind), (cx - 60, 1790))

    # nav bar
    d = ImageDraw.Draw(img)
    d.line([(W // 2 - 140, 2290), (W // 2 + 140, 2290)], fill=(255, 255, 255, 210), width=6)
    return img


# --------------------------------------------------------------- shade + notif
def shade():
    img = Image.new("RGBA", (W, H), (18, 16, 24, 255))
    d = ImageDraw.Draw(img)
    status_bar(img, d, notif_mark=True)

    # quick settings
    txt(d, (W - 56, 128), "الثلاثاء ٢٢ ديسمبر", 30, (206, 198, 220), anchor="ra")
    d.text((W - 56, 176), "3:45", font=ft(44, FONT, "Bold"), fill=WHITE, anchor="ra",
           direction="ltr")
    toggles = ["واي فاي", "بلوتوث", "بيانات", "طيران", "صوت", "سطوع", "وضع الليل", "فلاش"]
    for i, name in enumerate(toggles):
        r, c = divmod(i, 4)
        cx = W - 140 - c * 240
        cy = 290 + r * 230
        on = i in (0, 4, 5)
        d.ellipse([cx - 62, cy - 62, cx + 62, cy + 62],
                  fill=(96, 72, 150) if on else (46, 42, 58))
        if on:
            d.ellipse([cx - 30, cy - 30, cx + 30, cy + 30], fill=(238, 226, 255))
        txt(d, (cx, cy + 88), name, 24, (208, 200, 222), anchor="ma")

    # notification card
    cy = 830
    card = [56, cy, W - 56, cy + 392]
    d.rounded_rectangle(card, radius=44, fill=(34, 30, 44))
    # app row
    paste_icon(img, ICON, 44, (W - 116, cy + 34), squircle_mask(44))
    txt(d, (W - 140, cy + 56), "هدي النبي ﷺ", 30, (222, 214, 236), anchor="rm", path=NASKH)
    txt(d, (88, cy + 56), "الآن", 26, (156, 148, 172), anchor="lm")
    txt(d, (W - 84, cy + 128), "حديث اليوم", 34, WHITE, anchor="ra", weight="Bold")
    body = ("إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى، فمن كانت هجرته "
            "إلى دنيا يصيبها أو إلى امرأة ينكحها فهجرته إلى ما هاجر إليه")
    yy = cy + 182
    line, words = "", body.split()
    for wd in words:
        trial = (line + " " + wd).strip()
        if d.textlength(trial, font=ft(27, NASKH)) > card[2] - card[0] - 110:
            txt(d, (W - 84, yy), line, 27, (226, 220, 236), anchor="ra", path=NASKH)
            yy += 44
            line = wd
        else:
            line = trial
    txt(d, (W - 84, yy), line, 27, (226, 220, 236), anchor="ra", path=NASKH)
    txt(d, (W - 84, cy + 344), "صحيح البخاري، رقم ١", 27, (186, 176, 206), anchor="ra")

    # a second card, to look like a real shade
    cy2 = 1270
    d.rounded_rectangle([56, cy2, W - 56, cy2 + 190], radius=44, fill=(34, 30, 44))
    img.alpha_composite(glyph(44, (58, 122, 214), (255, 255, 255), "chat"),
                        (W - 116, cy2 + 34))
    txt(d, (W - 140, cy2 + 56), "الرسائل", 30, (222, 214, 236), anchor="rm")
    txt(d, (88, cy2 + 56), "٩ د", 26, (156, 148, 172), anchor="lm")
    txt(d, (W - 84, cy2 + 124), "وصلت رسالة جديدة", 30, WHITE, anchor="ra")

    txt(d, (W // 2, 2260), "اسحب لتحت عشان تقفل", 24, (140, 132, 158), anchor="ma")
    return img


def frame(img, caption=None):
    out = Image.new("RGBA", (img.width, img.height), (0, 0, 0, 0))
    mask = Image.new("L", (img.width * 4, img.height * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        [0, 0, img.width * 4 - 1, img.height * 4 - 1],
        radius=int(img.width * 4 * 0.10), fill=255)
    mask = mask.resize((img.width, img.height), Image.LANCZOS)
    out.paste(img, (0, 0), mask)
    return out


def statusbar_zoom():
    src = shade()
    crop = src.crop((0, 0, 420, STATUS_H)).resize((420 * 3, STATUS_H * 3), Image.NEAREST)
    pad = 40
    out = Image.new("RGBA", (crop.width + pad * 2, crop.height + pad * 2 + 70),
                    (18, 16, 24, 255))
    out.alpha_composite(crop, (pad, pad))
    d = ImageDraw.Draw(out)
    d.text((out.width - pad, crop.height + pad + 40), "الشكل ده على شريط الحالة مكبّر ٣×",
           font=ft(30, NASKH), fill=(220, 212, 236), anchor="rm",
           direction="rtl", language="ar")
    out.convert("RGB").save(OUT + "mock-statusbar-zoom.png")
    print("wrote mock-statusbar-zoom.png")


def main():
    home = frame(home_screen())
    sh = frame(shade())
    gap = 90
    canvas = Image.new("RGBA", (W * 2 + gap * 3, H + 200), (240, 238, 244, 255))
    canvas.alpha_composite(home, (gap, 100))
    canvas.alpha_composite(sh, (gap * 2 + W, 100))
    d = ImageDraw.Draw(canvas)
    d.text((gap * 2 + W // 2, 46), "هدي النبي ﷺ — الأيقونة على الشاشة الرئيسية",
           font=ft(40, NASKH), fill=(43, 23, 69), anchor="mm",
           direction="rtl", language="ar")
    d.text((gap * 3 + W + W // 2, 46), "الإشعار في شريط الحالة والدرج مفتوح",
           font=ft(40, NASKH), fill=(43, 23, 69), anchor="mm",
           direction="rtl", language="ar")
    canvas.convert("RGB").save(OUT + "mock-home-shade.png")
    home.convert("RGB").save(OUT + "mock-home.png")
    sh.convert("RGB").save(OUT + "mock-shade.png")
    print("wrote mock-home-shade.png")
    statusbar_zoom()


if __name__ == "__main__":
    main()
