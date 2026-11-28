#!/usr/bin/env python3
"""Objective theme/backdrop parity: mean colour of matching bands, design vs device.

    python3 tools/pixel_parity.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DESIGN = os.path.expanduser("~/.hermes/cache/scratch/uupm/png")
DEVICE = os.path.join(ROOT, "build", "shots")
SCREENS = ["01", "03", "04", "05", "07", "10", "15", "18A"]
BANDS = {"status": (0, 20), "headline": (60, 120), "body": (200, 300), "lower": (400, 520), "bottom": (760, 820)}


def band_mean(im, y0, y1):
    w, h = im.size
    band = im.crop((0, int(h * y0 / 844), w, int(h * y1 / 844))).resize((40, 12))
    px = list(band.getdata())
    n = len(px)
    return tuple(sum(c[i] for c in px) // n for i in range(3))


def main():
    print("%-6s %-9s %-10s %-16s %-16s" % ("screen", "theme", "band", "design", "device"))
    worst = []
    for theme in ("smoked", "daylight"):
        for sid in SCREENS:
            p1 = os.path.join(DESIGN, theme, sid + ".png")
            p2 = os.path.join(DEVICE, theme, sid + ".png")
            if not (os.path.exists(p1) and os.path.exists(p2)):
                continue
            a, b = Image.open(p1).convert("RGB"), Image.open(p2).convert("RGB")
            for name, (y0, y1) in BANDS.items():
                ma, mb = band_mean(a, y0, y1), band_mean(b, y0, y1)
                d = max(abs(ma[i] - mb[i]) for i in range(3))
                worst.append((d, sid, theme, name, ma, mb))
    worst.sort(reverse=True)
    for d, sid, theme, name, ma, mb in worst[:14]:
        print("%-6s %-9s %-10s %-16s %-16s  maxΔ=%d" % (sid, theme, name, ma, mb, d))
    print("\nbest-matched bands:", sum(1 for w in worst if w[0] < 18), "/", len(worst))


if __name__ == "__main__":
    main()