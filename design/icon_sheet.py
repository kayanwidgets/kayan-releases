#!/usr/bin/env python3
"""Contact sheet for the app icon: sizes, adaptive masks and the notification twin."""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

OUT = "/workspace/hadith/design/iconout/"
BG = (251, 248, 243)
INK = (43, 23, 69)
MUTED = (112, 98, 130)
CARD = (255, 255, 255)
LINE = (226, 216, 200)
GOLD = (201, 162, 39)
DARK = (28, 17, 44)

FONT = "/workspace/hadith/app/src/main/res/font/noto_naskh.ttf"
TITLE_FONT = "/workspace/hadith/app/src/main/res/font/amiri_bold.ttf"


def ft(sz):
    return ImageFont.truetype(FONT, sz)


def txt(d, xy, s, size, fill=INK, anchor="ra", font=None):
    d.text(xy, s, font=ImageFont.truetype(font or FONT, size), fill=fill,
           anchor=anchor, direction="rtl", language="ar")


def mask_round(size, ratio=0.225):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1],
                                        radius=int(size * ratio), fill=255)
    return m


def mask_circle(size):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse([0, 0, size - 1, size - 1], fill=255)
    return m


def paste_masked(canvas, icon, box, mask):
    w, h = box[2] - box[0], box[3] - box[1]
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    layer.paste(icon.resize((w, h), Image.LANCZOS), (0, 0),
                mask.resize((w, h), Image.LANCZOS))
    canvas.alpha_composite(layer, (box[0], box[1]))


def main():
    W, H = 1400, 1500
    sheet = Image.new("RGBA", (W, H), BG + (255,))
    d = ImageDraw.Draw(sheet)

    icon = Image.open(OUT + "app-512.png").convert("RGBA")
    fg = Image.open(OUT + "adaptive-fg.png").convert("RGBA")
    bg = Image.open(OUT + "adaptive-bg.png").convert("RGBA")
    notif = Image.open(OUT + "notif-96.png").convert("RGBA")

    txt(d, (W - 60, 46), "هدي النبي ﷺ — أيقونة التطبيق", 42, font=TITLE_FONT)
    txt(d, (W - 60, 104), "كتاب مفتوح وقلم وهلال، من غير اسم ومن غير إطار ذهبي", 24, MUTED)

    # --- the 512
    d.rounded_rectangle([60, 170, 560, 670], radius=28, fill=CARD, outline=LINE, width=2)
    paste_masked(sheet, icon, (85, 195, 535, 645), mask_round(450))
    txt(d, (310, 690), "٥١٢ × ٥١٢", 22, MUTED, anchor="mm")

    # --- size ladder
    txt(d, (1360, 186), "نفس الأيقونة بالمقاس اللي بتظهر بيه فعلاً", 24)
    x = 700
    for sz, label in ((96, "٩٦"), (48, "٤٨"), (24, "٢٤")):
        layer = Image.new("RGBA", (sz, sz), (0, 0, 0, 0))
        layer.paste(icon.resize((sz, sz), Image.LANCZOS), (0, 0),
                    mask_round(sz).resize((sz, sz), Image.LANCZOS))
        sheet.alpha_composite(layer, (x, 240))
        txt(d, (x + sz // 2, 240 + sz + 26), label, 20, MUTED, anchor="mm")
        x += sz + 78
    txt(d, (1360, 330), "٤٨ و٢٤ هما الاختبار الحقيقي", 20, MUTED)

    # --- adaptive, two masks
    txt(d, (1360, 726), "الأدابتيف: المحتوى جوه الدايرة الآمنة (٦٦٪)", 24)
    comp = Image.alpha_composite(bg.resize((512, 512), Image.LANCZOS), fg)
    for i, (mk, lbl) in enumerate(((mask_circle(512), "قناع دايرة"),
                                   (mask_round(512, 0.225), "قناع سكويركل"))):
        bx = 60 + i * 270
        d.rounded_rectangle([bx, 754, bx + 250, 1014], radius=22, fill=CARD,
                            outline=LINE, width=2)
        paste_masked(sheet, comp, (bx + 12, 762, bx + 238, 960), mk)
        txt(d, (bx + 125, 986), lbl, 20, MUTED, anchor="mm")

    # --- notification twin on dark
    txt(d, (1360, 866), "أيقونة الإشعار", 24)
    chip = [900, 700, 1360, 1000]
    d.rounded_rectangle(chip, radius=22, fill=DARK)
    for sz, ox, lbl in ((48, 40, "٤٨"), (24, 150, "٢٤")):
        n = notif.resize((sz, sz), Image.LANCZOS)
        sheet.alpha_composite(n, (chip[0] + ox, chip[1] + 34))
        txt(d, (chip[0] + ox + sz // 2, chip[1] + 34 + 48 + 26), lbl, 18,
            (196, 186, 216), anchor="mm")
    bar_y = chip[1] + 176
    d.rounded_rectangle([chip[0] + 24, bar_y, chip[2] - 24, bar_y + 56], radius=12,
                        fill=(16, 9, 26))
    sheet.alpha_composite(notif.resize((24, 24), Image.LANCZOS),
                          (chip[2] - 64, bar_y + 16))
    txt(d, (chip[2] - 76, bar_y + 28), "٣:٤٥", 20, (232, 226, 242), anchor="rm")
    txt(d, (chip[0] + 40, bar_y + 28), "على شريط الحالة", 18, (168, 158, 190), anchor="lm")

    # --- magnified notification, so the shape itself can be judged
    txt(d, (1360, 1064), "أيقونة الإشعار مكبّرة ٦× (٢٤ و٤٨)", 24)
    zx = 640
    for sz, lbl in ((24, "٢٤"), (48, "٤٨")):
        z = notif.resize((sz, sz), Image.LANCZOS).resize((sz * 6, sz * 6), Image.NEAREST)
        chip2 = [zx - 8, 1096, zx + z.width + 8, 1096 + z.height + 8]
        d.rounded_rectangle(chip2, radius=14, fill=DARK)
        sheet.alpha_composite(z, (zx, 1104))
        txt(d, (zx + z.width // 2, chip2[3] + 18), lbl, 18, MUTED, anchor="mm")
        zx += z.width + 90

    sheet.convert("RGB").save("/downloads/shots/icon-sheet-app.png")
    print("wrote")


if __name__ == "__main__":
    main()
