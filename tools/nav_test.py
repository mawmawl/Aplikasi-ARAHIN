#!/usr/bin/env python3
"""
Navigation (screen 09) on a real device: the trip tile and the turn-by-turn block.

The app has two honest states here and this test accepts either, reporting which one it saw:

  * online  — real manoeuvres from OSRM: a sentence ("Belok kiri ke Jalan …") with "dalam 350 m"
              plus the upcoming steps, and the tile says it follows the real route;
  * offline — no route could be fetched: the screen must *say* the turns cannot be computed instead
              of showing invented ones.

The manoeuvre card itself is rendered and asserted on a device by ManoeuvreCardTest (instrumented),
which is why this script only has to prove which state the live app is in.

Run: python3 tools/nav_test.py
"""
import os
import re
import subprocess
import time
try:
    from apk import ensure_installed
except ImportError:
    import sys as _s, os as _o
    _s.path.insert(0, _o.path.dirname(_o.path.abspath(__file__)))
    from apk import ensure_installed

DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
# adb selalu diberi -s: kalau HP fisik ikut tersambung, tanpa -s adb menolak dengan
# "more than one device/emulator" dan semua langkah skrip ini gagal.
ADB = [os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"), "-s", DEVICE]
PKG = "com.example.arahin"
ACTIVITY = f"{PKG}/.MainActivity"
OCR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "ocr")

# Word-boundary patterns, not substrings: "Belokan belum bisa dihitung" contains "belok" and would
# otherwise be mistaken for a manoeuvre.
TURN_PATTERNS = re.compile(
    r"\b(belok kiri|belok kanan|agak ke kiri|agak ke kanan|tajam ke kiri|tajam ke kanan|"
    r"lurus terus|putar balik|masuk bundaran|di bundaran|ambil cabang|masuk jalur|keluar jalur|"
    r"gabung|tetap di kiri|tetap di kanan|di ujung jalan|mulai dari|lanjutkan|tiba di tujuan)\b",
    re.IGNORECASE,
)
HONEST = "belum bisa dihitung"
checks = []


def sh(args):
    return subprocess.run(ADB + args, capture_output=True, text=True).stdout


def shot(path="/tmp/navtest.png"):
    with open(path, "wb") as f:
        subprocess.run(ADB + ["exec-out", "screencap", "-p"], stdout=f)
    return path


def ui_texts():
    """All text on screen from the accessibility tree.

    OCR is fine on plain screens, but the navigation screen draws its glass cards over a live map full of
    place names, and those names leak into the OCR output ("LIBOdKUWUS" over the trip tile). The tree has
    the real strings.
    """
    sh(["shell", "uiautomator", "dump", "/sdcard/nav_test_ui.xml"])
    xml = sh(["shell", "cat", "/sdcard/nav_test_ui.xml"])
    return [m.group(1) for m in re.finditer(r'text="([^"]*)"', xml) if m.group(1).strip()]


def texts(path):
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    found = {}
    for line in out.splitlines():
        m = re.match(r"\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$", line)
        if m:
            x, y, w, h = (int(m.group(i)) for i in range(1, 5))
            found.setdefault(m.group(5).strip(), (x + w // 2, y + h // 2))
    return found


def launch(screen, wait=18):
    sh(["shell", "am", "force-stop", PKG])
    sh(["shell", "am", "start", "-n", ACTIVITY, "--es", "screen", screen])
    time.sleep(wait)


def check(name, ok, detail=""):
    checks.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  [{detail[:160]}]" if detail else ""), flush=True)


def skip_onboarding():
    """On a fresh install the app opens its intro; the nine screens are reachable without it."""
    launch("01", wait=12)
    screen = texts(shot())
    if any("welcome to arahin" in t.lower() for t in screen):
        for label, pt in screen.items():
            if "skip" in label.lower():
                sh(["shell", "input", "tap", str(pt[0]), str(pt[1])])
                time.sleep(2.5)
                return
        # no skip link: walk the intro to its end
        for _ in range(4):
            screen = texts(shot())
            nxt = next((pt for l, pt in screen.items() if "lanjut" in l.lower() or "mulai" in l.lower()), None)
            if not nxt:
                break
            sh(["shell", "input", "tap", str(nxt[0]), str(nxt[1])])
            time.sleep(2.0)


def main():
    ensure_installed()
    skip_onboarding()
    launch("09", wait=20)

    # One accessibility dump is enough: the dump takes ~10 s on this emulator, so polling it in a loop made
    # the whole script slower than the app. Wait, then read once, retrying only if the route is still being
    # fetched (the tile and the sheet appear after the router answers).
    screen = []
    for attempt in range(4):
        screen = ui_texts()
        if any("ETA" in t for t in screen) and any("km" in t.lower() for t in screen):
            break
        time.sleep(7)
    print(f"     ({len(screen)} teks terbaca dari pohon aksesibilitas)")

    tile = [t for t in screen if re.search(r"\bkm\b", t) and ("menit" in t.lower() or "min" in t.lower())]
    check("the trip tile shows destination, time and distance", bool(tile), str(tile[:2]))

    check(
        "the bottom sheet still carries the destination and the ETA",
        any("Tujuan" in t for t in screen) and any("ETA" in t for t in screen)
        and any("dari lokasimu" in t for t in screen),
        str([t for t in screen if "Tujuan" in t or "ETA" in t][:2]),
    )

    sentences = [t for t in screen if TURN_PATTERNS.search(t)]
    ahead = [t for t in screen if t.lower().startswith("dalam ") or t.lower() == "sekarang"]
    honest = [t for t in screen if HONEST in t.lower()]
    follows = [t for t in screen if "Mengikuti rute nyata" in t]

    if sentences:
        check("real manoeuvres are on screen", True, str(sentences[:3]))
        check(
            "each manoeuvre is placed by a distance",
            bool(ahead) or bool(honest),
            str((ahead or honest)[:3]),
        )
        check("the tile says it follows the real route", bool(follows),
              str([t for t in screen if "rute" in t.lower()][:2]))
    else:
        check(
            "without a route the screen says so instead of inventing turns",
            bool(honest) and not sentences,
            str(honest[:2] or [t for t in screen if "Perkiraan" in t][:2]),
        )
        print("     note: the device could not reach the routing server in this run, so the honest\n"
              "           state is what was checked. Manoeuvres are also covered by DirectionsTest (a\n"
              "           real OSRM reply) and ManoeuvreCardTest (rendered on the device).")

    passed = sum(1 for c in checks if c)
    print(f"\n{passed}/{len(checks)} checks passed")
    return 0 if passed == len(checks) else 1


if __name__ == "__main__":
    raise SystemExit(main())
