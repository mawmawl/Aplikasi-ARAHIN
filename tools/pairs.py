#!/usr/bin/env python3
"""One design-vs-device pair image per screen (small enough for a vision check)."""
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DESIGN = os.path.expanduser("~/.hermes/cache/scratch/uupm/png")
DEVICE = os.path.join(ROOT, "build", "shots")
OUT = os.path.join(ROOT, "build", "compare", "pairs")

SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C"]
H = 640
PAD = 14


def fit(im):
    return im.resize((int(im.width * H / im.height), H))


def main():
    os.makedirs(OUT, exist_ok=True)
    for theme in ("daylight",):
        for sid in SCREENS:
            p1 = os.path.join(DESIGN, theme, sid + ".png")
            p2 = os.path.join(DEVICE, theme, sid + ".png")
            if not (os.path.exists(p1) and os.path.exists(p2)):
                continue
            a, b = fit(Image.open(p1).convert("RGB")), fit(Image.open(p2).convert("RGB"))
            sheet = Image.new("RGB", (a.width + b.width + 3 * PAD, H + 40),
                              (18, 24, 19) if theme == "smoked" else (233, 229, 221))
            dr = ImageDraw.Draw(sheet)
            ink = (250, 250, 247) if theme == "smoked" else (32, 36, 32)
            dr.text((PAD, 6), "%s %s — design" % (theme, sid), fill=ink)
            dr.text((PAD + a.width + PAD, 6), "device", fill=ink)
            sheet.paste(a, (PAD, 28))
            sheet.paste(b, (PAD + a.width + PAD, 28))
            sheet.save(os.path.join(OUT, "%s_%s.png" % (theme, sid)))
    print("pairs ->", OUT)


if __name__ == "__main__":
    main()