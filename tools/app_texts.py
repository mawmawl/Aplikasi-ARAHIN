#!/usr/bin/env python3
"""Collect every on-screen string per app screen, with bounds — the copy the design must mirror.

Writes build/app_texts.json: {"08": [[text, x1, y1, x2, y2], ...], ...} sorted top-to-bottom, left-to-right.
The accessibility tree is used, not OCR: it carries the exact strings (OCR over live map tiles mangles
place names) and the bounds needed to match a design node by position.
"""
import json
import os
import re
import subprocess
import sys
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "app_texts.json")
SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19"]
sys.path.insert(0, os.path.join(ROOT, "tools"))
from apk import ensure_installed  # noqa: E402


def texts():
    subprocess.run([ADB, "shell", "uiautomator", "dump", "/sdcard/copy.xml"],
                   capture_output=True, text=True)
    xml = subprocess.run([ADB, "shell", "cat", "/sdcard/copy.xml"],
                         capture_output=True, text=True).stdout
    rows = []
    for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        t = m.group(1).replace("&#10;", "\n").strip()
        if not t:
            continue
        rows.append([t, int(m.group(2)), int(m.group(3)), int(m.group(4)), int(m.group(5))])
    # Skips the emulator status bar (clock/battery), which no design should copy.
    rows = [r for r in rows if r[2] > 60]
    return sorted(rows, key=lambda r: (r[2], r[1]))


def main():
    ensure_installed()
    result = {}
    for tag in SCREENS:
        subprocess.run([ADB, "shell", "am", "force-stop", "com.example.arahin"], capture_output=True)
        subprocess.run([ADB, "shell", "am", "start", "-n", "com.example.arahin/.MainActivity",
                        "--es", "screen", tag], capture_output=True)
        time.sleep(11)
        result[tag] = texts()
        print(f"{tag:4s} {len(result[tag]):3d} teks  {result[tag][0][0][:40] if result[tag] else '(kosong)'}")
    with open(OUT, "w") as f:
        json.dump(result, f, ensure_ascii=False, indent=1)
    print("tersimpan:", OUT)


if __name__ == "__main__":
    main()