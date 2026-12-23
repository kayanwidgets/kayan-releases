#!/usr/bin/env python3
"""Crop the 16 3D icons out of the user's mockup sheet into 512x512 RGBA PNGs.

Per-icon bands are measured on the 1254px original (light panel background
RGB(240,225,216), dark panel RGB(12,20,42)).  The alpha key is a distance key
with the panel colour, flood filled from the tile border so light areas inside
the artwork (the book's cream pages) stay opaque; the caption sits below the
measured band and never enters the tile.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

SRC = "/downloads/93826-4ab52266-6b6c767b.jpg"
HERE = os.path.dirname(os.path.abspath(__file__))
OUT_L = os.path.join(HERE, "..", "src", "main", "res", "drawable-nodpi")
OUT_D = os.path.join(HERE, "..", "src", "main", "res", "drawable-night-nodpi")

BG_LIGHT = (240, 225, 216)
BG_DARK = (12, 20, 42)

# (slot, x centre, y top, y bottom, panel)  y inclusive
SLOTS = [
    ("L1", 96, 968, 1071, "light"),
    ("L2", 247, 984, 1072, "light"),
    ("L3", 391, 976, 1069, "light"),
    ("L4", 541, 971, 1097, "light"),
    ("L5", 96, 1104, 1223, "light"),
    ("L6", 247, 1104, 1223, "light"),
    ("L7", 391, 1110, 1222, "light"),
    ("L8", 541, 1109, 1198, "light"),
    ("D1", 704, 975, 1095, "dark"),
    ("D2", 852, 942, 1068, "dark"),
    ("D3", 1002, 968, 1094, "dark"),
    ("D4", 1153, 967, 1067, "dark"),
    ("D5", 704, 1106, 1189, "dark"),
    ("D6", 852, 1104, 1188, "dark"),
    ("D7", 1002, 1106, 1191, "dark"),
    ("D8", 1153, 1107, 1176, "dark"),
]
HALF_W = 64
SIZE = 512


def _fg(tile, panel):
    a = tile.astype(np.float32)
    if panel == "light":
        bg = np.array(BG_LIGHT, dtype=np.float32)
        d = np.sqrt(((a - bg) ** 2).sum(axis=2))
        return d > 16
    mx = a.max(axis=2)
    mn = a.min(axis=2)
    sat = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1), 0)
    luma = 0.299 * a[:, :, 0] + 0.587 * a[:, :, 1] + 0.114 * a[:, :, 2]
    # the dark panel is deep navy (luma ~20); the artwork is bright gold/purple
    return luma > 62


def _runs(flags, gap=3, min_len=26):
    runs, start, last = [], None, None
    for i, v in enumerate(flags):
        if v:
            if start is None:
                start = i
            elif i - last > gap:
                runs.append((start, last))
                start = i
            last = i
    if start is not None:
        runs.append((start, last))
    return [(a, b) for a, b in runs if b - a >= min_len]


def key(im, slot, cx, ytop, ybot, panel):
    x0, x1 = cx - HALF_W, cx + HALF_W
    tile = np.asarray(im.crop((x0, ytop, x1, ybot + 1)).convert("RGB"))
    fg = _fg(tile, panel)
    rows = fg.sum(axis=1)
    runs = _runs(rows >= max(4, rows.max() * 0.10))
    if not runs:
        return None
    top, bot = max(runs, key=lambda r: r[1] - r[0])
    # Cut off the caption: it is a separate, much smaller blob below the
    # artwork with empty rows between. Take the topmost gap in the lower half
    # whose content below it is small compared with the artwork itself.
    band = fg[top:bot + 1]
    widths = band.sum(axis=1)
    n = len(widths)
    total = widths.sum()
    gaps = []
    i = 0
    while i < n:
        if widths[i] < 3:
            j = i
            while j < n and widths[j] < 3:
                j += 1
            gaps.append((i, j))
            i = j
        else:
            i += 1
    for a, b in gaps:
        if a > n * 0.45 and widths[b:].sum() < total * 0.35:
            bot = top + a - 1
            break
    sub = fg[top:bot + 1]
    ys, xs = np.where(sub)
    if len(xs) < 200:
        return None
    ix0, ix1 = xs.min(), xs.max()
    iy0, iy1 = top + ys.min(), top + ys.max()
    cxm, cym = (ix0 + ix1) / 2.0, (iy0 + iy1) / 2.0
    half = max(ix1 - ix0, iy1 - iy0) / 2.0 + 6
    sx0, sy0 = int(round(cxm - half)), int(round(cym - half))
    sx1, sy1 = int(round(cxm + half)), int(round(cym + half))

    def take(arr, fill):
        h, w = arr.shape[:2]
        out = np.full((sy1 - sy0, sx1 - sx0) + arr.shape[2:], fill, dtype=arr.dtype)
        dx0, dy0 = max(0, sx0), max(0, sy0)
        dx1, dy1 = min(w, sx1), min(h, sy1)
        out[dy0 - sy0:dy1 - sy0, dx0 - sx0:dx1 - sx0] = arr[dy0:dy1, dx0:dx1]
        return out

    fgt = take(fg, False)
    rgb = take(tile, 0)

    reach = np.zeros_like(fgt)
    reach[0, :] = ~fgt[0, :]
    reach[-1, :] = ~fgt[-1, :]
    reach[:, 0] |= ~fgt[:, 0]
    reach[:, -1] |= ~fgt[:, -1]
    for _ in range(900):
        new = reach.copy()
        new[1:, :] |= reach[:-1, :]
        new[:-1, :] |= reach[1:, :]
        new[:, 1:] |= reach[:, :-1]
        new[:, :-1] |= reach[:, 1:]
        new &= ~fgt
        if np.array_equal(new, reach):
            break
        reach = new

    # Keep only the artwork itself: the icon component (seeded from the rows
    # the caption trim left) plus the light areas it encloses. A caption that
    # fell inside the square is a separate component and drops out.
    comp = np.zeros_like(fgt)
    cy0 = max(0, top - sy0)
    cy1 = min(comp.shape[0], bot - sy0 + 1)
    comp[cy0:cy1, :] = fgt[cy0:cy1, :]
    for _ in range(900):
        new = comp.copy()
        new[1:, :] |= comp[:-1, :]
        new[:-1, :] |= comp[1:, :]
        new[:, 1:] |= comp[:, :-1]
        new[:, :-1] |= comp[:, 1:]
        new &= fgt
        if np.array_equal(new, comp):
            break
        comp = new

    alpha = np.where(comp | (~reach & ~fgt), 1.0, 0.0)
    al_img = Image.fromarray((alpha * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.8))
    rgba = Image.fromarray(np.dstack([rgb, np.asarray(al_img)]), "RGBA")
    return rgba.resize((SIZE, SIZE), Image.LANCZOS)


def main():
    im = Image.open(SRC).convert("RGB")
    print("sheet", im.size)
    outdir = "/downloads/shots/crops"
    os.makedirs(outdir, exist_ok=True)
    for slot, cx, y0, y1, panel in SLOTS:
        t = key(im, slot, cx, y0, y1, panel)
        if t is None:
            print("MISS", slot)
            continue
        t.save(os.path.join(outdir, slot + ".png"))
        print(slot, panel, t.size)


if __name__ == "__main__":
    main()
