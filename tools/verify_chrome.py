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
try:
    from screen_markers import SCREENS, MARKERS, acceptable
except ImportError:  # running from another cwd
    import sys as _sys, os as _os
    _sys.path.insert(0, _os.path.dirname(_os.path.abspath(__file__)))
    from screen_markers import SCREENS, MARKERS, acceptable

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
        wanted = acceptable(sid)
        if wanted and not any(m.lower() in text.lower() for m in wanted):
            problems.append("%s: expected content missing (looked for any of %r)" % (sid, wanted))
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
