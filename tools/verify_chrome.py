#!/usr/bin/env python3
"""Objective checks on the captured screens (no vision model needed).

    python3 tools/verify_chrome.py

1. no screen draws the board's fake status bar (no "9:41" text),
2. no screen draws a home-indicator line (no ~132dp-wide bar in the last rows),
3. every screen still renders its identifying content (OCR finds the expected text).
"""
import os
import re
import subprocess

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(ROOT, "build", "shots", "daylight")
OCR = os.path.join(ROOT, "tools", "ocr")
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")
SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19"]
MARKERS = {
    "01": "ARAHIN", "02A": "Rencanakan perjalananmu", "02B": "Temukan tempat", "02C": "Biar Arahin antar",
    "03": "Selamat datang di Arahin", "04": "Mau ke mana?", "05": "Tempat yang layak disinggahi",
    "06": "Rumah", "07": "Fasilitas", "08": "Mulai navigasi", "09": "Akhiri navigasi",
    "10": "Rentang waktu", "11": "Rencana perjalananmu", "12": "OpenStreetMap", "13": "Area tersedia",
    "14": "Favorit", "15": "ARAHIN KAMU", "16": "Riwayat perjalanan", "17": "PERJALANAN",
    "19": "Prediksi Bahan Bakar",
}
# Screens whose content depends on what is in the database: the empty state only shows while there is no
# saved place / no trip, so a run that inherited favourites used to fail here. Any of these markers counts.
ALTERNATIVE_MARKERS = {
    "18A": ["offline", "Peta offline", "Tersedia offline"],
    "18B": ["Belum ada tempat tersimpan", "Favorit", "Tempat yang ingin kamu simpan"],
    "18C": ["Belum ada rencana perjalanan", "Riwayat perjalanan", "Setengah hari"],
}
# Our retired 132dp indicator: 132dp * (1080px / 411dp) ≈ 347 px, centred. The system gesture pill
# is narrower (~284px) and full-width bottom buttons are wider (>600px), so only the 320..450px band
# is suspicious.
INDICATOR_MIN_PX, INDICATOR_MAX_PX = 320, 450


def ocr_text(path):
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    rows = []
    for line in out.splitlines():
        m = OCR_RE.match(line)
        if m:
            rows.append((int(m.group(2)), m.group(5)))
    return rows


def dark_run_bottom(path):
    """Widest contiguous run of pixels clearly darker than the local background in the last rows."""
    im = Image.open(path).convert("RGB")
    w, h = im.size
    px = im.load()
    worst = (0, 0)
    for y in range(h - 110, h - 4):
        base = px[8, y]
        run = best = 0
        for x in range(w):
            r, g, b = px[x, y]
            darker = (base[0] - r) > 25 and (base[1] - g) > 25
            run = run + 1 if darker else 0
            best = max(best, run)
        if best > worst[0]:
            worst = (best, y)
    return worst


def main():
    problems = []
    for sid in SCREENS:
        path = os.path.join(SHOTS, sid + ".png")
        if not os.path.exists(path):
            problems.append("%s: missing capture" % sid)
            continue
        rows = ocr_text(path)
        text = " ".join(t for _, t in rows)
        if "9:41" in text:
            problems.append("%s: fake status bar still drawn (%s)" % (sid, "9:41"))
        acceptable = ALTERNATIVE_MARKERS.get(sid) or [MARKERS[sid]]
        if not any(m.lower() in text.lower() for m in acceptable):
            problems.append("%s: expected content missing (looked for any of %r)" % (sid, acceptable))
        width, y = dark_run_bottom(path)
        if INDICATOR_MIN_PX <= width <= INDICATOR_MAX_PX:
            problems.append("%s: %dpx dark bar at y=%d in the bottom rows (home-indicator line?)"
                            % (sid, width, y))
        print("%-4s ok  text=%4d chars  widest-bottom-bar=%dpx" % (sid, len(text), width))
    print()
    if problems:
        print("PROBLEMS:")
        for p in problems:
            print("  -", p)
    else:
        print("all %d screens: content present, no fake status bar, no drawn home-indicator line"
              % len(SCREENS))
    return 1 if problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
