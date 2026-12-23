#!/usr/bin/env python3
"""Install the approved icon set into the Android resources.

Legacy launcher icon: square full-bleed (the launcher masks it).
Adaptive icon: separate foreground (content inside the 66% safe circle) and a
flat background layer.
Notification small icon: white silhouette, no gradients.
"""
import os
import shutil

from PIL import Image

SRC = "/workspace/hadith/design/iconout/"
RES = "/workspace/hadith/app/src/main/res/"

DENSITIES = {
    "mdpi": 1.0,
    "hdpi": 1.5,
    "xhdpi": 2.0,
    "xxhdpi": 3.0,
    "xxxhdpi": 4.0,
}


def put(img, path, size):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(path)
    print("wrote", path, size)


def main():
    icon = Image.open(SRC + "app-512.png").convert("RGBA")
    fg = Image.open(SRC + "adaptive-fg.png").convert("RGBA")
    bg = Image.open(SRC + "adaptive-bg.png").convert("RGBA")
    notif = Image.open(SRC + "notif-96.png").convert("RGBA")

    for name, factor in DENSITIES.items():
        d = RES + f"mipmap-{name}"
        put(icon, f"{d}/ic_launcher.png", int(48 * factor))
        put(fg, f"{d}/ic_launcher_fg.png", int(108 * factor))
        put(bg, f"{d}/ic_launcher_bg.png", int(108 * factor))

    # notification small icon: 24dp, so keep one crisp 96px asset
    old = RES + "drawable-nodpi/ic_notif.webp"
    if os.path.exists(old):
        os.remove(old)
        print("removed", old)
    put(notif, RES + "drawable-nodpi/ic_notif.png", 96)
    put(notif, RES + "drawable-xxhdpi/ic_notif.png", 72)


if __name__ == "__main__":
    main()
