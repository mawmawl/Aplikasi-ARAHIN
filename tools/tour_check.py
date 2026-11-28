#!/usr/bin/env python3
"""Walk the interactive tour without recording, printing which screen each tap lands on.

    python3 tools/tour_check.py

Used to keep tools/demo.py honest: a tap that silently misses leaves the tour on the wrong screen,
which is exactly what this prints.
"""
import os
import re
import subprocess
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OCR = os.path.join(ROOT, "tools", "ocr")
PKG = "com.example.arahin"
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")

MARKERS = [
    ("04", "Mau ke mana?"), ("05", "Tempat yang layak disinggahi"), ("06", "Results"),
    ("07", "Facilities"), ("08", "Fastest corridor"), ("09", "Akhiri navigasi"),
    ("10", "Journey Window"), ("11", "Rencana perjalananmu"), ("12", "Explore the map"),
    ("13", "Available Areas"), ("14", "Places you want to keep close."), ("15", "YOUR JOURNEY"),
    ("17", "NAVIGATION"), ("18A", "Kamu sedang offline"),
]


def sh(args):
    return subprocess.run(args, capture_output=True, text=True).stdout


def lines():
    tmp = "/tmp/tour_frame.png"
    with open(tmp, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    out = subprocess.run([OCR, tmp], capture_output=True, text=True).stdout
    rows = []
    for line in out.splitlines():
        m = OCR_RE.match(line)
        if m:
            x, y, w, h = (int(m.group(i)) for i in range(1, 5))
            rows.append((x, y, w, h, m.group(5)))
    return sorted(rows, key=lambda r: r[1])


def where(rows):
    for sid, marker in MARKERS:
        if any(marker.lower() in r[4].lower() for r in rows):
            return sid
    return "?"


def tap(needle, rows=None):
    rows = rows or lines()
    hit = next((r for r in rows if needle.lower() in r[4].lower()), None)
    if hit is None:
        print("   MISS  %-18s (still on %s)" % (needle, where(rows)))
        return False
    x, y, w, h, _ = hit
    sh([ADB, "shell", "input", "tap", str(x + w // 2), str(y + h // 2)])
    time.sleep(1.0)
    rows2 = lines()
    print("   tap   %-18s -> %s" % (needle, where(rows2)))
    return True


def main():
    sh([ADB, "shell", "am", "force-stop", PKG])
    sh([ADB, "shell", "am", "start", "-n", "%s/.MainActivity" % PKG, "--es", "screen", "04"])
    time.sleep(3.5)
    print("start ->", where(lines()))
    for step in ["Baturraden", "Purwokerto", "Explore", "Café", "Nearby", "Home",
                 "Search destination", "Baturaden"]:
        tap(step)
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(12):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    sh([ADB, "shell", "input", "text", "kebun"])
    time.sleep(1.0)
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])
    time.sleep(0.8)
    print("   typed -> %s" % where(lines()))
    for step in ["Navigate", "Walking", "Motorcycle", "Mulai navigasi", "Akhiri navigasi",
                 "Plan Trip", "Generate Plan", "Save", "Start Trip", "Akhiri navigasi",
                 "Offline", "Download Map"]:
        tap(step)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
