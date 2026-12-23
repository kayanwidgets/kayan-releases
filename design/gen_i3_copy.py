#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""The copy icon in the same 3D language as the rest of the i3 set:
two overlapping pages, glossy purple, gold rim light, soft drop shadow."""
import os
from PIL import Image, ImageDraw, ImageFilter

SS = 4
SIZE = 320
C = SIZE * SS
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")

PAL = {
    "light": dict(
        body=(0x50, 0x10, 0xB4), body_dark=(0x22, 0x00, 0x58), body_hi=(0x9A, 0x62, 0xE8),
        gold=(0xDD, 0xAE, 0x3F), gold_hi=(0xF9, 0xE7, 0xAE), shadow=(0, 0, 0),
    ),
    "dark": dict(
        body=(0x6B, 0x2E, 0xC8), body_dark=(0x2C, 0x06, 0x62), body_hi=(0xBE, 0x96, 0xF2),
        gold=(0xF5, 0xD9, 0x82), gold_hi=(0xFF, 0xF6, 0xD6), shadow=(0, 0, 0),
    ),
}


def sheet(size, pal, radius=0.13):
    w, h = size
    s = 4
    W, H = w * s, h * s
    body = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(body)
    r = int(min(W, H) * radius)
    for y in range(H):
        t = y / max(1, H - 1)
        c = tuple(int(pal["body_hi"][k] + (pal["body_dark"][k] - pal["body_hi"][k]) * (t ** 0.85))
                  for k in range(3))
        d.line([(0, y), (W, y)], fill=c + (255,))
    m = Image.new("L", (W, H), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, W - 1, H - 1], r, fill=255)
    body.putalpha(m)
    rim = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(rim).rounded_rectangle([0, 0, W - 1, H - 1], r, outline=pal["gold"] + (235,),
                                          width=max(2, int(W * 0.022)))
    rim.putalpha(Image.composite(rim.split()[3], Image.new("L", (W, H), 0), m))
    body = Image.alpha_composite(body, rim)
    gloss = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(gloss).rounded_rectangle(
        [int(W * 0.06), int(H * 0.05), int(W * 0.94), int(H * 0.34)], r,
        fill=pal["body_hi"] + (52,))
    gloss = gloss.filter(ImageFilter.GaussianBlur(W * 0.02))
    gloss.putalpha(Image.composite(gloss.split()[3], Image.new("L", (W, H), 0), m))
    body = Image.alpha_composite(body, gloss)
    return body.resize((w, h), Image.LANCZOS)


def page(w, h, pal, lines=3, rotate=0.0):
    pad = 8
    s = 3
    img = sheet((w * s, h * s), pal)
    d = ImageDraw.Draw(img)
    lw = max(2, int(w * s * 0.045))
    x0, x1 = int(w * s * 0.24), int(w * s * 0.76)
    for i in range(lines):
        y = int(h * s * (0.36 + i * 0.19))
        d.line([(x0, y), (x1, y)], fill=pal["gold"] + (255,), width=lw)
    img = img.resize((w, h), Image.LANCZOS)
    big = Image.new("RGBA", (w + pad * 2, h + pad * 2), (0, 0, 0, 0))
    big.paste(img, (pad, pad), img)
    if rotate:
        big = big.rotate(rotate, resample=Image.BICUBIC, expand=False)
    return big


def build(variant):
    pal = PAL[variant]
    img = Image.new("RGBA", (C, C), (0, 0, 0, 0))
    pw, ph = int(C * 0.46), int(C * 0.58)
    back = page(pw, ph, pal, lines=0, rotate=13)
    front = page(pw, ph, pal, lines=3, rotate=0)
    bx, by = int(C * 0.11), int(C * 0.07)
    fx, fy = int(C * 0.29), int(C * 0.24)
    sh = Image.new("RGBA", (C, C), (0, 0, 0, 0))
    sh.paste(Image.new("RGBA", back.size, pal["shadow"] + (110,)), (bx, by + int(C * 0.02)), back)
    sh.paste(Image.new("RGBA", front.size, pal["shadow"] + (125,)), (fx, fy + int(C * 0.025)), front)
    sh = sh.filter(ImageFilter.GaussianBlur(C * 0.022))
    img = Image.alpha_composite(img, sh)
    img.alpha_composite(back, (bx, by))
    img.alpha_composite(front, (fx, fy))
    return img.resize((SIZE, SIZE), Image.LANCZOS)


def main():
    for variant, folder in (("light", "drawable-nodpi"), ("dark", "drawable-night-nodpi")):
        out = os.path.join(RES, folder, "i3_copy.png")
        build(variant).save(out)
        print("wrote", out)


if __name__ == "__main__":
    main()
