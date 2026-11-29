#!/usr/bin/env python3
"""Capture every Arahin screen from the emulator, in both glass themes.

    python3 tools/shots.py                # all 22 screens x 2 themes
    python3 tools/shots.py 04 07          # a subset

Waits until our activity is the resumed activity (plus one more frame) instead of a fixed sleep, so a
slow first frame cannot produce a splash-screen capture, then screencaps at native resolution into
build/shots/<theme>/<id>.png.
"""
import os
import subprocess
import sys
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
PKG = "com.example.arahin"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "shots")

SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19"]
THEMES = ["daylight"]  # dark glass is parked; the app ships light only


def sh(args):
    return subprocess.run(args, capture_output=True, text=True)


def wait_for_frames(timeout=12.0, minimum=1):
    """Wait until the app process has actually drawn frames (splash screen has no gfxinfo frames)."""
    deadline = time.time() + timeout
    while time.time() < deadline:
        out = sh([ADB, "shell", "dumpsys", "gfxinfo", PKG]).stdout
        for line in out.splitlines():
            if "Total frames rendered:" in line:
                try:
                    if int(line.split(":")[1].strip()) >= minimum:
                        time.sleep(6.5)
                        return True
                except ValueError:
                    pass
        time.sleep(0.5)
    return False


try:
    from screen_markers import acceptable
except ImportError:  # running from another cwd
    import sys as _sys
    _sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from screen_markers import acceptable


def _ocr(path):
    return sh([os.path.join(os.path.dirname(os.path.abspath(__file__)), "ocr"), path]).stdout


def wait_for_content(screen, png, timeout=20.0):
    """Shoot the screen only once its own content is on screen.

    Both the route screens (they fetch a real route) and the plain ones need this: a screenshot taken
    during a transition frame is blank, and a blank board cell reads as a broken screen.
    """
    wanted = acceptable(screen)
    if not wanted:
        time.sleep(1.5)
        return True
    deadline = time.time() + timeout
    while time.time() < deadline:
        with open(png, "wb") as f:
            subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
        text = _ocr(png)
        if any(m.lower() in text.lower() for m in wanted):
            return True
        time.sleep(2.0)
    print("  !! %s: konten (%r) tidak muncul dalam %.0fs" % (screen, wanted[:2], timeout))
    return False


def capture(screen, theme):
    d = os.path.join(OUT, theme)
    os.makedirs(d, exist_ok=True)
    sh([ADB, "shell", "am", "force-stop", PKG])
    sh([ADB, "shell", "am", "start", "-n", "%s/.MainActivity" % PKG,
        "--es", "screen", screen, "--es", "theme", theme])
    ok = wait_for_frames()
    png = os.path.join(d, screen + ".png")
    drawn = wait_for_content(screen, png)
    with open(png, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    size = os.path.getsize(png) if os.path.exists(png) else 0
    print("%-5s %-9s %7d bytes  drawn=%s content=%s" % (screen, theme, size, ok, drawn))


def main():
    only = set(sys.argv[1:]) or set(SCREENS)
    for theme in THEMES:
        for screen in SCREENS:
            if screen in only:
                capture(screen, theme)
    print("done ->", OUT)


if __name__ == "__main__":
    main()