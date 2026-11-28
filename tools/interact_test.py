#!/usr/bin/env python3
"""Drive the running app through real taps and verify that the UI state actually changes.

    python3 tools/interact_test.py

Tap targets are located by OCR of the live screenshot (macOS Vision via /tmp/ocr), so the test needs
no layout coordinates and breaks loudly if a control disappears. Every step saves before/after
screenshots into build/interact/ for eyeballing.
"""
import os
import re
import subprocess
import sys
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
OCR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "tools", "ocr")
PKG = "com.example.arahin"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "interact")
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")

results = []


def sh(args):
    return subprocess.run(args, capture_output=True, text=True).stdout


def launch(screen):
    sh([ADB, "shell", "am", "force-stop", PKG])
    sh([ADB, "shell", "am", "start", "-n", "%s/.MainActivity" % PKG, "--es", "screen", screen])
    # wait for drawn frames (a fresh process shows the splash first)
    for _ in range(60):
        out = sh([ADB, "shell", "dumpsys", "gfxinfo", PKG])
        m = re.search(r"Total frames rendered:\s*(\d+)", out)
        if m and int(m.group(1)) >= 1:
            break
        time.sleep(0.4)
    time.sleep(0.6)


SCREEN_MARKERS = {'01': 'ARAHIN', '02A': 'Plan your journey', '02B': 'Discover places', '02C': 'Let Arahin guide', '03': 'Selamat datang di Arahin', '04': 'Mau ke mana', '05': 'Tempat yang layak disinggahi', '06': 'Rumah', '07': 'Facilities', '08': 'Fastest corridor', '09': 'Akhiri navigasi', '10': 'Journey Window', '11': 'Rencana perjalananmu', '12': 'Telusuri di sini', '13': 'Available Areas', '14': 'Favorites', '15': 'YOUR ARAHIN', '16': 'Riwayat perjalanan', '17': 'NAVIGATION', '18A': 'offline', '18B': 'Belum ada tempat tersimpan', '18C': 'No trip planned'}


def wait_for_marker(screen, timeout=25.0):
    """Poll until the requested screen actually paints: a cold start on a slow emulator takes ~15s."""
    needle = SCREEN_MARKERS.get(screen)
    if needle is None:
        time.sleep(2.0)
        return True
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            if needle.lower() in text_of(shot("_wait")).lower():
                return True
        except Exception:
            pass
        time.sleep(0.9)
    return False


def shot(name):
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name + ".png")
    with open(path, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    return path


def ocr(path):
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    lines = []
    for line in out.splitlines():
        m = OCR_RE.match(line)
        if m:
            x, y, w, h = (int(m.group(i)) for i in range(1, 5))
            lines.append((x, y, w, h, m.group(5)))
    return lines


def find(lines, needle, nth=0):
    """Top-most match first: OCR rows come back bottom-up, and the same word can appear twice
    (e.g. a filter chip and a card badge), so always prefer the one nearest the top of the screen."""
    hits = sorted((ln for ln in lines if needle.lower() in ln[4].lower()), key=lambda ln: ln[1])
    return hits[nth] if len(hits) > nth else None


def tap(box, dy=0):
    x, y, w, h, _ = box
    sh([ADB, "shell", "input", "tap", str(x + w // 2), str(y + h // 2 + dy)])
    time.sleep(0.9)


def tap_text(needle, nth=0, dy=0):
    box = find(ocr(shot("_tmp")), needle, nth)
    if box is None:
        return None
    tap(box, dy)
    return box


def check(name, condition, detail=""):
    results.append((name, bool(condition), detail))
    print("%s  %s%s" % ("PASS" if condition else "FAIL", name, ("  <- " + detail) if detail else ""))


def seed_color(path, box):
    """Average colour inside a text box (to detect an 'active' green pill vs a plain chip)."""
    from PIL import Image
    im = Image.open(path).convert("RGB")
    x, y, w, h, _ = box
    pad = 6
    crop = im.crop((max(0, x - pad), max(0, y - pad), min(im.width, x + w + pad), min(im.height, y + h + pad)))
    px = list(crop.getdata())
    return tuple(sum(c[i] for c in px) // len(px) for i in range(3))


def main():
    # start from a clean install state so the assertions below do not depend on a previous run
    sh([ADB, "shell", "pm", "clear", PKG])
    time.sleep(1.0)

    # ---- 04 Home: corridor pill toggles
    launch("04")
    after = shot("04_before")
    lines = ocr(after)
    check("04 home renders", find(lines, "Mau ke mana?") is not None)
    all_box, bat_box = find(lines, "All"), find(lines, "Baturraden")
    check("04 corridor pills visible", all_box and bat_box)
    tap(bat_box)
    shot_path = shot("04_after_pill")
    lines2 = ocr(shot_path)
    bat2 = find(lines2, "Baturraden")
    col = seed_color(shot_path, bat2)
    check("04 tapping Baturraden makes it the active pill", col[1] > col[0] + 20 and col[1] > col[2] + 20,
          "avg rgb %s" % (col,))

    # ---- dock navigation
    tap_text("Explore")
    lines = ocr(shot("05_after_dock"))
    check("dock Explore opens 05", find(lines, "Tempat yang layak disinggahi") is not None)

    # ---- 05 category filter
    tap_text("Wisata")
    lines = ocr(shot("05_filter_wisata"))
    check("05 Wisata filter hides the café", find(lines, "Society Coffee House") is None)
    check("05 Wisata filter keeps the wisata card", find(lines, "Menara Pandang") is not None)

    tap_text("Home")
    lines = ocr(shot("04_back_from_dock"))
    check("dock Home returns to 04", find(lines, "Mau ke mana?") is not None)

    # ---- search: tap the field, type, results filter
    tap_text("Search destination")
    lines = ocr(shot("06_opened"))
    check("tapping the search bar opens the search screen",
          find(lines, "Rumah") is not None or find(lines, "Terbaru") is not None)
    tap_text("Baturaden")  # the field itself
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(12):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    sh([ADB, "shell", "input", "text", "kebun"])
    time.sleep(1.2)
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])  # hide the on-screen keyboard
    time.sleep(1.8)
    lines = ocr(shot("06_typed"))
    check("typing filters the results", find(lines, "Kebun") is not None and find(lines, "Lokawisata") is None,
          "query=kebun")

    # ---- 08 route preview: mode tile changes the numbers
    launch("08")
    lines = ocr(shot("08_car"))
    check("08 starts on Car", find(lines, "32 min") is not None)
    tap_text("Walking")
    lines = ocr(shot("08_walking"))
    check("08 Walking updates ETA to 3h 40m", find(lines, "3h 40m") is not None)
    check("08 Walking updates distance to 17.2 km", find(lines, "17.2 km") is not None)

    # ---- 11 trip plan: Save toggles
    launch("11")
    tap_text("Save")
    lines = ocr(shot("11_saved"))
    check("11 Save switches to Saved", find(lines, "Saved") is not None)

    # ---- 13 offline: download animates
    launch("13")
    tap_text("Download Map")
    time.sleep(0.6)
    first = [ln[4].strip() for ln in ocr(shot("13_downloading_early")) if ln[4].strip().endswith("%")]
    time.sleep(1.6)
    second = [ln[4].strip() for ln in ocr(shot("13_downloading_late")) if ln[4].strip().endswith("%")]
    early = int(first[0].rstrip("%")) if first else -1
    late = int(second[0].rstrip("%")) if second else -1
    check("13 download percentage advances", 0 <= early < late <= 100, "%s then %s" % (early, late))

    ok = sum(1 for _, passed, _ in results if passed)
    print("\n%d/%d checks passed -> %s" % (ok, len(results), OUT))
    return 0 if ok == len(results) else 1


if __name__ == "__main__":
    sys.exit(main())
