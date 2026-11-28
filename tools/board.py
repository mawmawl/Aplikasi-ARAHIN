#!/usr/bin/env python3
"""Compose the device captures into one board per theme, mirroring the FigCraft board layout.

    python3 tools/board.py
"""
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, "build", "shots")
OUT = os.path.join(ROOT, "build")
SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19"]
COLS = 6
THUMB_H = 360
PAD = 14
LABEL = 26


def main():
    for theme, page in (("daylight", (232, 228, 220)),):
        thumbs = []
        for sid in SCREENS:
            p = os.path.join(SHOTS, theme, sid + ".png")
            if not os.path.exists(p):
                continue
            im = Image.open(p).convert("RGB")
            thumbs.append((sid, im.resize((int(im.width * THUMB_H / im.height), THUMB_H))))
        rows = (len(thumbs) + COLS - 1) // COLS
        cw = max(t.width for _, t in thumbs) + PAD
        board = Image.new("RGB", (COLS * cw + PAD, rows * (THUMB_H + LABEL + PAD) + PAD), page)
        dr = ImageDraw.Draw(board)
        ink = (250, 250, 247) if theme == "smoked" else (32, 36, 32)
        for i, (sid, t) in enumerate(thumbs):
            x = PAD + (i % COLS) * cw
            y = PAD + (i // COLS) * (THUMB_H + LABEL + PAD)
            board.paste(t, (x, y + LABEL))
            dr.text((x, y + 6), sid, fill=ink)
        path = os.path.join(OUT, "board_%s_device.png" % theme)
        board.save(path)
        print(path, board.size)


if __name__ == "__main__":
    main()