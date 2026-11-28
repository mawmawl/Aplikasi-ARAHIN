#!/usr/bin/env python3
"""Checks for the Maps-style search flow (map search bar → search screen → place rows → map pin).

    python3 tools/mapsearch_test.py
"""
import os
import re
import subprocess
import sys
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OCR = os.path.join(ROOT, "tools", "ocr")
OUT = os.path.join(ROOT, "build", "mapsearch")
PKG = "com.example.arahin"
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")

results = []


def sh(args):
    return subprocess.run(args, capture_output=True, text=True).stdout


def launch(screen):
    sh([ADB, "shell", "am", "force-stop", PKG])
    sh([ADB, "shell", "am", "start", "-n", "%s/.MainActivity" % PKG, "--es", "screen", screen])
    for _ in range(40):
        out = sh([ADB, "shell", "dumpsys", "gfxinfo", PKG])
        m = re.search(r"Total frames rendered:\s*(\d+)", out)
        if m and int(m.group(1)) >= 1:
            break
        time.sleep(0.3)
    wait_for_marker(screen)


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
    rows = []
    for line in subprocess.run([OCR, path], capture_output=True, text=True).stdout.splitlines():
        m = OCR_RE.match(line)
        if m:
            rows.append((int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)), m.group(5)))
    return sorted(rows, key=lambda r: r[1])


def text_of(path):
    # OCR renders the middle dot as "•" as often as "·": normalise so asserts are stable
    return " ".join(r[4] for r in ocr(path)).replace("•", "·")


def tap(needle, nth=0, pause=1.0):
    path = shot("_probe")
    hits = sorted((r for r in ocr(path) if needle.lower() in r[4].lower()), key=lambda r: r[1])
    if len(hits) <= nth:
        return False
    x, y, w, h, _ = hits[nth]
    sh([ADB, "shell", "input", "tap", str(x + w // 2), str(y + h // 2)])
    time.sleep(pause)
    return True


def tap_edit_text():
    """Focus the search field via the accessibility tree (its placeholder is not always present)."""
    sh([ADB, "shell", "uiautomator", "dump", "/sdcard/ui.xml"])
    xml = sh([ADB, "shell", "cat", "/sdcard/ui.xml"])
    m = re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
    if not m:
        return False
    xa, ya, xb, yb = (int(m.group(i)) for i in range(1, 5))
    sh([ADB, "shell", "input", "tap", str((xa + xb) // 2), str((ya + yb) // 2)])
    time.sleep(0.9)
    return True


def keyboard_shown():
    return "mInputShown=true" in sh([ADB, "shell", "dumpsys", "input_method"])


def type_text(text):
    sh([ADB, "shell", "input", "text", text])
    time.sleep(1.0)
    if keyboard_shown():
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])  # hide the keyboard
        time.sleep(0.6)


def clear_field():
    tap_edit_text()
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(28):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    time.sleep(1.8)
    if keyboard_shown():
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])
        time.sleep(0.6)


def check(name, ok, detail=""):
    results.append((name, bool(ok), detail))
    print("%s  %s%s" % ("PASS" if ok else "FAIL", name, ("  <- " + str(detail)) if detail else ""))


def main():
    sh([ADB, "shell", "pm", "clear", PKG])
    time.sleep(1.0)

    # 1 ── the map's search bar opens the search screen
    launch("12")
    check("map screen shows the search bar", "Telusuri di sini" in text_of(shot("map")))
    tap("Telusuri di sini")
    search = text_of(shot("search_open"))
    check("map search bar opens the search screen", "Rumah" in search and "Kantor" in search,
          search[:80])

    # 2 ── shortcut tiles open a picker and remember the answer
    tap("Setel lokasi")
    check("Rumah tile opens an address picker", "Setel alamat Rumah" in text_of(shot("picker")))
    tap("Baturraden")
    check("picked address shows on the tile", "Baturraden" in text_of(shot("after_pick")))

    # 3 ── browsing shows the "Terbaru" history
    clear_field()
    recent = text_of(shot("recents"))
    check("empty query lists recent places", "Terbaru" in recent)
    check("history rows carry address + hours",
          "Buka" in recent and "Tutup pukul" in recent, recent[:120])

    # 4 ── typing searches, and the "search on the map" row is offered
    tap_edit_text()
    type_text("kebun")
    typed = text_of(shot("typed"))
    check("typing finds a place", "Kebun Raya Baturraden" in typed, typed[:120])
    check("map-scoped search row is offered", "Telusuri di peta" in typed)

    # 5 ── a result opens the place detail and lands in the history
    tap("Kebun Raya", pause=1.4)
    detail = text_of(shot("detail"))
    check("result row opens the place detail", "Facilities" in detail, detail[:120])
    launch("06")
    clear_field()
    after = text_of(shot("recents_after"))
    check("opened place is remembered as recent", "Kebun Raya Baturraden" in after, after[:120])

    # 6 ── select a pin on the map, then save it from the card
    launch("12")
    tap("Society", pause=1.2)
    card = text_of(shot("map_pin_card"))
    check("tapping a pin shows that place on the map",
          "Society Coffee House" in card and "Rute" in card, card[:120])
    before_label = "Tersimpan" if "Tersimpan" in card else "Simpan"
    tap(before_label)
    saved = text_of(shot("map_pin_saved"))
    other_label = "Simpan" if before_label == "Tersimpan" else "Tersimpan"
    check("card can save / unsave the place", other_label in saved, saved[:120])

    ok = sum(1 for _, passed, _ in results if passed)
    print("\n%d/%d map-search checks passed -> %s" % (ok, len(results), OUT))
    return 0 if ok == len(results) else 1


if __name__ == "__main__":
    sys.exit(main())
