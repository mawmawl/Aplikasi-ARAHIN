#!/usr/bin/env python3
"""Turn the brand PNG into every icon the app needs.

    python3 tools/gen_logo.py [path/to/LOGO_ARAHIN.png]

Produces (all reproducible, nothing hand-edited):
  res/drawable-nodpi/ic_launcher_foreground.png   adaptive-icon foreground (emblem, 62% of canvas)
  res/drawable-nodpi/ic_launcher_monochrome.png   Android 13 themed-icon silhouette
  res/mipmap-*/ic_launcher(_round).png            legacy icons, warm-white plate
  assets/logo/arahin_mark.png                     the mark used inside the app
"""
import os
import sys

from PIL import Image

SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.expanduser(
    "~/.hermes/attachments/LOGO_ARAHIN-2.png")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")

PLATE = (250, 250, 247, 255)   # the app's warm white (#FAFAF7)
SAFE = 0.62                    # emblem share of the adaptive-icon canvas


def trimmed(src_path):
    im = Image.open(src_path).convert("RGBA")
    bbox = im.getchannel("A").getbbox()
    if bbox:
        im = im.crop(bbox)
    # square it so scaling never distorts
    side = max(im.size)
    square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    square.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
    return square


def emblem(mark, size):
    return mark.resize((size, size), Image.LANCZOS)


def on_plate(mark, size, circle=False):
    plate = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    mask = Image.new("L", (size, size), 0)
    from PIL import ImageDraw
    draw = ImageDraw.Draw(mask)
    if circle:
        draw.ellipse((0, 0, size - 1, size - 1), fill=255)
    else:
        draw.rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * 0.22), fill=255)
    plate.paste(Image.new("RGBA", (size, size), PLATE), (0, 0), mask)
    inner = int(size * 0.68)
    art = emblem(mark, inner)
    plate.paste(art, ((size - inner) // 2, (size - inner) // 2), art)
    plate.putalpha(mask)
    return plate


def silhouette(mark, size):
    art = emblem(mark, size)
    white = Image.new("RGBA", art.size, (255, 255, 255, 0))
    white.putalpha(art.getchannel("A"))
    return white


def main():
    mark = trimmed(SRC)
    print("source mark:", mark.size)

    # adaptive icon foreground: emblem inside the 66dp safe circle of a 108dp canvas
    canvas = 432
    fg = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    inner = int(canvas * SAFE)
    art = emblem(mark, inner)
    fg.paste(art, ((canvas - inner) // 2, (canvas - inner) // 2), art)
    nodpi = os.path.join(RES, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    fg.save(os.path.join(nodpi, "ic_launcher_foreground.png"))
    silhouette(mark, int(canvas * SAFE)).save(os.path.join(nodpi, "ic_launcher_monochrome.png"))

    # legacy icons
    for dpi, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        folder = os.path.join(RES, "mipmap-%s" % dpi)
        os.makedirs(folder, exist_ok=True)
        on_plate(mark, px).save(os.path.join(folder, "ic_launcher.png"))
        on_plate(mark, px, circle=True).save(os.path.join(folder, "ic_launcher_round.png"))

    # in-app mark
    logo_dir = os.path.join(ASSETS, "logo")
    os.makedirs(logo_dir, exist_ok=True)
    emblem(mark, 512).save(os.path.join(logo_dir, "arahin_mark.png"), optimize=True)
    emblem(mark, 1024).save(os.path.join(logo_dir, "arahin_mark@2x.png"), optimize=True)
    print("written: adaptive foreground/monochrome, 5 legacy mipmaps, assets/logo/arahin_mark*.png")


if __name__ == "__main__":
    main()