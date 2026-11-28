#!/usr/bin/env python3
"""Build design-vs-device comparison sheets for the Arahin port.

    python3 tools/compare.py [theme ...]

Left of each pair: the FigCraft board render (390x844). Right: the emulator capture of the Compose
screen. Sheets of 6 screens each land in build/compare/<theme>_<n>.png.
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DESIGN = os.path.expanduser("~/.hermes/cache/scratch/uupm/png")
DEVICE = os.path.join(ROOT, "build", "shots")
OUT = os.path.join(ROOT, "build", "compare")

SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C"]

CELL_H = 470
PAD = 16


def pair(theme, sid):
    d1 = Image.open(os.path.join(DESIGN, theme, sid + ".png")).convert("RGB")
    d2 = Image.open(os.path.join(DEVICE, theme, sid + ".png")).convert("RGB")
    def fit(im):
        w = int(im.width * CELL_H / im.height)
        return im.resize((w, CELL_H))
    return fit(d1), fit(d2)


def main():
    themes = sys.argv[1:] or ["daylight"]
    os.makedirs(OUT, exist_ok=True)
    for theme in themes:
        for chunk in range(0, len(SCREENS), 6):
            group = SCREENS[chunk:chunk + 6]
            rows = (len(group) + 2) // 3
            cells = [(sid,) + pair(theme, sid) for sid in group]
            cell_w = max(a.width + b.width + PAD for _, a, b in cells) + PAD
            sheet = Image.new("RGB", (3 * cell_w + PAD, rows * (CELL_H + 46) + PAD),
                              (18, 24, 19) if theme == "smoked" else (233, 229, 221))
            dr = ImageDraw.Draw(sheet)
            ink = (250, 250, 247) if theme == "smoked" else (32, 36, 32)
            for i, (sid, a, b) in enumerate(cells):
                x = PAD + (i % 3) * cell_w
                y = PAD + (i // 3) * (CELL_H + 46)
                dr.text((x, y), "%s   design" % sid, fill=ink)
                dr.text((x + a.width + 8, y), "device", fill=ink)
                sheet.paste(a, (x, y + 18))
                sheet.paste(b, (x + a.width + 8, y + 18))
            path = os.path.join(OUT, "%s_%d.png" % (theme, chunk // 6 + 1))
            sheet.save(path)
            print(path, sheet.size)


if __name__ == "__main__":
    main()