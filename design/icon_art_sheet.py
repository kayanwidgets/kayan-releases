import numpy as np
from PIL import Image, ImageDraw, ImageFont

SRC = '/tmp/icon_final_1024.png'
NOTIF = '/workspace/hadith/app/src/main/res/drawable-nodpi/ic_notif.png'
NASKH = '/workspace/hadith/app/src/main/res/font/noto_naskh.ttf'
OUT = '/downloads/shots/icon-art-sheet.png'
BG = (48, 35, 74)

art = Image.open(SRC).convert('RGBA')


def f(sz):
    return ImageFont.truetype(NASKH, sz)


def circle_mask(size):
    m = Image.new('L', (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def squircle_mask(size):
    m = Image.new('L', (size * 4, size * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size * 4 - 1, size * 4 - 1),
                                        radius=int(size * 4 * 0.33), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def canvas(size, scale):
    c = Image.new('RGBA', (size, size), BG + (255,))
    s = int(size * scale)
    ic = art.resize((s, s), Image.LANCZOS)
    c.alpha_composite(ic, ((size - s) // 2, (size - s) // 2))
    return c


def masked(img, m):
    out = img.copy()
    out.putalpha(Image.composite(img.getchannel('A'), Image.new('L', img.size, 0), m))
    return out


W, H = 1560, 1500
sheet = Image.new('RGB', (W, H), (250, 248, 252))
d = ImageDraw.Draw(sheet)


def rtl(xy, text, size, fill, anchor='ra'):
    d.text(xy, text, font=f(size), fill=fill, anchor=anchor, direction='rtl', language='ar')


rtl((W - 40, 34), 'أيقونة التطبيق — من رسمة محمد، من غير الاسم', 40, (44, 32, 68))
rtl((W - 40, 86), 'الاسم اتشال بـ inpainting، والإطار الذهبي والكتاب والقلم والهلال زي ما هم', 24, (110, 96, 138))

# --- block A: 512 + real sizes
d.rounded_rectangle((40, 130, W - 40, 700), radius=26, fill=(255, 255, 255), outline=(226, 220, 236), width=2)
big = art.resize((420, 420), Image.LANCZOS)
sheet.paste(big, (80, 165), big)
rtl((560, 180), '٥١٢ × ٥١٢', 34, (44, 32, 68), anchor='la')
rtl((560, 228), 'ده اللي بيتبعت للمتجر', 22, (120, 106, 148), anchor='la')
strip = Image.new('RGB', (940, 260), (244, 242, 248))
sheet.paste(strip, (540, 270))
x = 600
for sz, lab in ((96, '٩٦'), (48, '٤٨'), (24, '٢٤')):
    ic = art.resize((sz, sz), Image.LANCZOS)
    sheet.paste(ic, (x, 300), ic)
    rtl((x + sz // 2, 414), lab, 24, (90, 78, 118), anchor='ma')
    x += sz + 110
rtl((1520, 306), 'على مقاساتها الحقيقية', 23, (120, 106, 148))
rtl((1520, 344), 'من غير خلفية — شفافة', 23, (120, 106, 148))

# --- block B: masks
d.rounded_rectangle((40, 730, W - 40, 1210), radius=26, fill=(255, 255, 255), outline=(226, 220, 236), width=2)
rtl((W - 70, 760), 'الأدابتيف — الشكل اللي بيتقص فعلاً على الجهاز', 32, (44, 32, 68))
rtl((W - 70, 806), 'الماسك بيقص بره الدايرة الآمنة، فالإطار الذهبي بيتأثر', 22, (120, 106, 148))
items = [(1.0, circle_mask, 'دائرة'), (1.0, squircle_mask, 'مربع مدوّر'),
         (0.80, circle_mask, 'دائرة'), (0.80, squircle_mask, 'مربع مدوّر')]
x = 90
for scale, mk, name in items:
    c = canvas(220, scale)
    m = mk(220)
    out = masked(c, m)
    tile = Image.new('RGB', (220, 220), (238, 235, 244))
    tile.paste(out, (0, 0), out)
    sheet.paste(tile, (x, 850))
    rtl((x + 110, 1084), name, 24, (70, 58, 96), anchor='ma')
    rtl((x + 110, 1118), 'مقاس كامل' if scale == 1.0 else 'مصغّر ٨٠٪', 22, (120, 106, 148), anchor='ma')
    x += 300
rtl((W - 70, 1152), 'مقاس كامل: الإطار بيتقص من بره.   مصغّر ٨٠٪: الإطار سليم كامل.', 24, (70, 58, 96))

# --- block C: notification icon unchanged
d.rounded_rectangle((40, 1240, W - 40, H - 40), radius=26, fill=(255, 255, 255), outline=(226, 220, 236), width=2)
rtl((W - 70, 1268), 'أيقونة الإشعار — زي ما هي، ما اتغيرتش', 30, (44, 32, 68))
n = Image.open(NOTIF).convert('RGBA')
x = 90
for sz, bgc in ((48, (26, 20, 34)), (24, (26, 20, 34)), (48, (255, 255, 255)), (24, (255, 255, 255))):
    tile = Image.new('RGB', (90, 90), bgc)
    ic = n.resize((sz, sz), Image.LANCZOS)
    if bgc == (255, 255, 255):
        tint = Image.new('RGBA', ic.size, (58, 42, 85, 255))
        tint.putalpha(ic.getchannel('A'))
        ic = tint
    tile.paste(ic, ((90 - sz) // 2, (90 - sz) // 2), ic)
    sheet.paste(tile, (x, 1330))
    x += 110
rtl((W - 70, 1440), 'الكتاب لوحده على ٤٨ و٢٤، غامق وفاتح', 22, (120, 106, 148))

sheet.save(OUT)
print('saved', OUT, sheet.size)
