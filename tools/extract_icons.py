from PIL import Image
import numpy as np

# sheet 1: 7 / 8 / 7 / 8  (light rows then dark rows)
R0 = ['home', 'mushaf', 'listen', 'review', 'achievements', 'stats', 'notifications']
R1 = ['tajweed', 'learn', 'recite', 'plan', 'schedule', 'levels', 'favorites', 'download']
# sheet 2: 6 / 8 / 6 / 8
R2 = ['play', 'pause', 'repeat', 'speed', 'search', 'share']
R3 = ['back', 'bookmark', 'calendar', 'profile', 'sync', 'lock', 'check', 'delete']

OUT = '/workspace/quran/app/assets/icons'


def erode(m, k=1):
    out = m.copy()
    for _ in range(k):
        e = out.copy()
        e[1:, :] &= out[:-1, :]
        e[:-1, :] &= out[1:, :]
        e[:, 1:] &= out[:, :-1]
        e[:, :-1] &= out[:, 1:]
        out = e
    return out


def runs_from(cols, minlen=60):
    out, s = [], None
    for x, b in enumerate(cols):
        if b and s is None:
            s = x
        elif not b and s is not None:
            if x - s >= minlen:
                out.append((s, x - 1))
            s = None
    if s is not None and len(cols) - s >= minlen:
        out.append((s, len(cols) - 1))
    return out


def key(im, box, pad=1):
    x0, y0, x1, y1 = box
    c = im.crop((max(0, x0 - pad), max(0, y0 - pad), x1 + pad, y1 + pad)).convert('RGB')
    a = np.asarray(c).astype(float)
    m = a.max(2)
    alpha = np.clip((m - 10) / 14.0, 0, 1)
    return Image.fromarray(np.dstack([a, alpha * 255]).astype(np.uint8), 'RGBA')


def do(path, bands, names_per_row):
    im = Image.open(path).convert('RGB')
    a = np.asarray(im).astype(int)
    for r, (y0, y1) in enumerate(bands):
        band = a[y0:y1 + 1]
        m = band.max(2) > 22
        rs = runs_from(erode(m, 1).any(0), 60)
        want = len(names_per_row[r % 2])
        guard = 0
        while len(rs) < want and guard < 10:
            guard += 1
            k = max(range(len(rs)), key=lambda j: rs[j][1] - rs[j][0])
            a0, a1 = rs[k]
            cut = (a0 + a1) // 2
            rs[k:k + 1] = [(a0, cut), (cut + 1, a1)]
        rs = rs[:want]
        print(path.split('/')[-1][:6], 'row', r, '->', len(rs), 'want', want)
        for i, (x0, x1) in enumerate(rs):
            sub = m[:, x0:x1 + 1]
            ys = np.where(sub.any(1))[0]
            if len(ys) == 0:
                continue
            box = (x0, y0 + int(ys[0]), x1, y0 + int(ys[-1]))
            mode = 'light' if r < 2 else 'dark'
            key(im, box).save(f'{OUT}/{names_per_row[r % 2][i]}-{mode}.png')


do('/downloads/94926-ff35117d-7747d16f.jpg',
   [(18, 239), (255, 466), (520, 744), (747, 973)], [R0, R1, R0, R1])
do('/downloads/94925-8b9bf51d-c17ff7f4.jpg',
   [(12, 271), (276, 494), (512, 756), (759, 979)], [R2, R3, R2, R3])

# the settings gear only exists on the earlier sheet — take it from there
old = Image.open('/downloads/94441-5a73db5e-f08ff34b.jpg').convert('RGB')
for mode, y0 in (('light', 141), ('dark', 645)):
    x0 = 38 + 6 * 192
    tile = old.crop((x0, y0, x0 + 152, y0 + 140)).convert('RGB')
    a = np.asarray(tile).astype(float)
    lum = a.mean(2)
    bg = np.percentile(lum, 92, axis=1)
    alpha = np.clip((bg[:, None] - lum) / 34.0, 0, 1)
    Image.fromarray(np.dstack([a, alpha * 255]).astype(np.uint8), 'RGBA').save(f'{OUT}/settings-{mode}.png')
print('done')
