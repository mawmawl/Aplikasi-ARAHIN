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

DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
# adb selalu diberi -s: kalau HP fisik ikut tersambung, tanpa -s adb menolak dengan
# "more than one device/emulator" dan semua langkah skrip ini gagal.
ADB = [os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"), "-s", DEVICE]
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
        out = sh(ADB + ["shell", "dumpsys", "gfxinfo", PKG]).stdout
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


# Only the dialog's own sentence counts. An earlier version also matched "Wait"/"Close app" and flagged
# every screen as broken, because those words appear in ordinary UI text.
ANR_MARKERS = ("isn't responding", "isn\u2019t responding", "tidak merespons", "isn't responding.")


def anr_on_screen(path):
    """True when a system ANR dialog covers the app.

    A long-lived emulator starts throwing "System UI isn't responding"; the dialog then sits on top of
    every screenshot and the screens look empty. Capture that fact instead of blaming the app.
    """
    text = _ocr(path).lower()
    return any(m.lower() in text for m in ANR_MARKERS)


def dismiss_anr():
    """Tap the ANR dialog's "Wait" so the app keeps running (Close app would kill it)."""
    sh(ADB + ["shell", "input", "keyevent", "KEYCODE_BACK"])
    time.sleep(1.0)
    sh(ADB + ["shell", "input", "tap", "320", "1330"])   # "Wait" button of the system dialog
    time.sleep(1.5)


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
            subprocess.run(ADB + ["exec-out", "screencap", "-p"], stdout=f)
        if anr_on_screen(png):
            # SystemUI stalls when the script cycles 23 screens quickly. Dismiss its dialog and retry
            # rather than losing the screen (and rather than reporting the app as broken).
            print("  .. %s: dialog ANR, ditutup lalu ulangi" % screen)
            dismiss_anr()
            time.sleep(2.0)
            continue
        text = _ocr(png)
        if any(m.lower() in text.lower() for m in wanted):
            return True
        time.sleep(2.0)
    print("  !! %s: konten (%r) tidak muncul dalam %.0fs" % (screen, wanted[:2], timeout))
    return False


anr_seen = []


def capture(screen, theme):
    d = os.path.join(OUT, theme)
    os.makedirs(d, exist_ok=True)
    sh(ADB + ["shell", "am", "force-stop", PKG])
    sh(ADB + ["shell", "am", "start", "-n", "%s/.MainActivity" % PKG,
        "--es", "screen", screen, "--es", "theme", theme])
    ok = wait_for_frames()
    png = os.path.join(d, screen + ".png")
    drawn = wait_for_content(screen, png)
    with open(png, "wb") as f:
        subprocess.run(ADB + ["exec-out", "screencap", "-p"], stdout=f)
    size = os.path.getsize(png) if os.path.exists(png) else 0
    print("%-5s %-9s %7d bytes  drawn=%s content=%s" % (screen, theme, size, ok, drawn))
    if anr_on_screen(png):
        anr_seen.append(screen)


def main():
    only = set(sys.argv[1:]) or set(SCREENS)
    for theme in THEMES:
        for screen in SCREENS:
            if screen in only:
                capture(screen, theme)
    print("done ->", OUT)
    if anr_seen:
        print("!! dialog ANR pada layar: %s — restart emulator lalu ulangi" % ", ".join(anr_seen))
        return 1
    return 0


if __name__ == "__main__":
    main()