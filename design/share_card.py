#!/usr/bin/env python3
"""The hadith as a shareable image, in the app's own colours, type and artwork."""
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter

RES = "/workspace/hadith/app/src/main/res/"
FONT = RES + "font/"
OUT = "/downloads/shots/"

CAIRO = FONT + "cairo.ttf"
NASKH = FONT + "noto_naskh.ttf"

CREAM = (251, 248, 243)
SURFACE = (255, 255, 255)
BRAND = (74, 43, 122)
BRAND_DEEP = (43, 23, 69)
BRAND_LIGHT = (124, 91, 166)
GOLD = (201, 162, 39)
GOLD_DEEP = (165, 129, 26)
GOLD_SOFT = (239, 223, 176)
MUTED = (154, 143, 174)


def font(path, size, weight=None):
    f = ImageFont.truetype(path, size)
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


def fit_body(d, text, maxw, maxh, start=196, low=30):
    size = start
    while size > low:
        f = font(NASKH, size)
        lines = wrap(d, text, f, maxw)
        lh = size * 1.62
        if lh * len(lines) <= maxh:
            # never leave a single word alone on the last line
            if len(lines) > 1 and len(lines[-1].split()) == 1:
                size -= 2
                continue
            return f, lines, lh
        size -= 2
    f = font(NASKH, low)
    return f, wrap(d, text, f, maxw), low * 1.62


def card(name, text, source, number, night=False, W=1080, H=1620):
    img = Image.new("RGB", (W, H), CREAM)
    d = ImageDraw.Draw(img)
    if night:
        top, bot = BRAND, (110, 74, 158)
        for y in range(H):
            t = y / (H - 1.0)
            d.line([(0, y), (W, y)], fill=tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)))
        d = ImageDraw.Draw(img)
        ink = CREAM
        sub = GOLD_SOFT
        line_col = GOLD
    else:
        ink = BRAND_DEEP
        sub = GOLD_DEEP
        line_col = GOLD

    # the app's own frame artwork, stretched to the card's margin
    m = int(W * 0.055)
    frame = Image.open(RES + "drawable-nodpi/art_frame.png").convert("RGBA")
    fr = frame.resize((W - 2 * m, H - 2 * m), Image.LANCZOS)
    if night:
        # keep the frame gold on the purple ground: lift its alpha only
        img.paste(fr, (m, m), fr)
    else:
        img.paste(fr, (m, m), fr)
    d = ImageDraw.Draw(img)

    # logo, wordmark, divider
    logo = Image.open(RES + "drawable-nodpi/ic_logo.webp").convert("RGBA")
    ls = int(W * 0.115)
    logo = logo.resize((ls, ls), Image.LANCZOS)
    img.paste(logo, ((W - ls) // 2, int(H * 0.085)), logo)
    d = ImageDraw.Draw(img)

    f_name = font(CAIRO, int(W * 0.030), "Black")
    ar(d, (W // 2, int(H * 0.085) + ls + int(W * 0.030)), "الأحاديث", f_name, line_col)

    div = Image.open(RES + "drawable-nodpi/art_divider.png").convert("RGBA")
    dw = int(W * 0.56)
    dh = int(div.height * dw / div.width)
    dy = int(H * 0.085) + ls + int(W * 0.072)
    divr = div.resize((dw, dh), Image.LANCZOS)
    img.paste(divr, ((W - dw) // 2, dy), divr)
    d = ImageDraw.Draw(img)

    # the hadith itself
    body_top = dy + dh + int(H * 0.035)
    body_bottom = H - int(H * 0.215)
    maxw = W - 2 * int(W * 0.145)
    f_body, lines, lh = fit_body(d, text, maxw, body_bottom - body_top)
    y = body_top + ((body_bottom - body_top) - lh * len(lines)) / 2.0
    for ln in lines:
        ar(d, (W - int(W * 0.135), y + lh / 2.0), ln, f_body, ink, anchor="rm")
        y += lh

    # source line
    f_src = font(CAIRO, int(W * 0.026), "Bold")
    src = source + " · رقم " + number
    ar(d, (W // 2, H - int(H * 0.165)), src, f_src, sub)

    div2 = div.resize((int(dw * 0.55), int(dh * 0.55)), Image.LANCZOS)
    img.paste(div2, ((W - div2.width) // 2, H - int(H * 0.128)), div2)
    d = ImageDraw.Draw(img)

    f_foot = font(CAIRO, int(W * 0.019), "Bold")
    ar(d, (W // 2, H - int(H * 0.088)), "صحيح البخاري وصحيح مسلم", f_foot,
       sub if not night else GOLD_SOFT)

    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png", W, "x", H)


if __name__ == "__main__":
    NAWAWI = ("«إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى، فمن كانت هجرته إلى دنيا يصيبها، "
              "أو إلى امرأة ينكحها، فهجرته إلى ما هاجر إليه».")
    SHORT = "«لا تكذبوا علي فإنه من يكذب علي يلج النار»."
    LONG = ("«ثلاث من كن فيه وجد حلاوة الإيمان: أن يكون الله ورسوله أحب إليه مما سواهما، "
            "وأن يحب المرء لا يحبه إلا لله، وأن يكره أن يعود في الكفر كما يكره أن يقذف في النار».")
    card("share-card-light", NAWAWI, "صحيح البخاري", "١", False)
    card("share-card-night", NAWAWI, "صحيح البخاري", "١", True)
    card("share-card-short", SHORT, "صحيح مسلم", "١", False)
    card("share-card-long", LONG, "صحيح البخاري", "١٦", True)
    card("share-card-story", NAWAWI, "صحيح البخاري", "١", True, 1080, 1920)
