#!/usr/bin/env python3
"""Feature-level checks on the finished screens (state, pickers, persistence, map controls, back).

    python3 tools/feature_test.py

Everything is asserted through the real UI: taps land on targets found by OCR (or by the
accessibility tree for icon-only buttons), then the result is read back from a new screenshot.
"""
import os
import re
import subprocess
import sys
import time

from PIL import Image

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OCR = os.path.join(ROOT, "tools", "ocr")
OUT = os.path.join(ROOT, "build", "features")
PKG = "com.example.arahin"
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")
NODE_RE = re.compile(r'clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')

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
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    rows = []
    for line in out.splitlines():
        m = OCR_RE.match(line)
        if m:
            rows.append((int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)), m.group(5)))
    return sorted(rows, key=lambda r: r[1])


def text_of(path):
    return " ".join(r[4] for r in ocr(path))


def tap(needle, nth=0):
    path = shot("_probe")
    hits = sorted((r for r in ocr(path) if needle.lower() in r[4].lower()), key=lambda r: r[1])
    if len(hits) <= nth:
        return False
    x, y, w, h, _ = hits[nth]
    sh([ADB, "shell", "input", "tap", str(x + w // 2), str(y + h // 2)])
    time.sleep(1.0)
    return True


def tap_desc(desc):
    """Tap a node by its accessibility label — the reliable way to hit icon-only buttons."""
    sh([ADB, "shell", "uiautomator", "dump", "/sdcard/ui.xml"])
    xml = sh([ADB, "shell", "cat", "/sdcard/ui.xml"])
    for m in re.finditer(r'content-desc="([^"]+)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        if desc.lower() in m.group(1).lower():
            xa, ya, xb, yb = (int(m.group(i)) for i in range(2, 6))
            sh([ADB, "shell", "input", "tap", str((xa + xb) // 2), str((ya + yb) // 2)])
            time.sleep(1.0)
            return True
    return False


def tap_node(x0, x1, y0, y1, nth=0):
    """Tap the nth clickable accessibility node inside a region (for icon-only buttons)."""
    sh([ADB, "shell", "uiautomator", "dump", "/sdcard/ui.xml"])
    xml = sh([ADB, "shell", "cat", "/sdcard/ui.xml"])
    nodes = []
    for match in NODE_RE.finditer(xml):
        xa, ya, xb, yb = (int(match.group(i)) for i in range(1, 5))
        if x0 <= (xa + xb) // 2 <= x1 and y0 <= (ya + yb) // 2 <= y1:
            nodes.append(((ya + yb) // 2, (xa + xb) // 2))
    nodes.sort()
    if len(nodes) <= nth:
        return False
    y, x = nodes[nth]
    sh([ADB, "shell", "input", "tap", str(x), str(y)])
    time.sleep(1.0)
    return True


def tap_edit_text():
    """Focus a text field through the accessibility tree (placeholder text may be absent)."""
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


def clear_field():
    tap_edit_text()
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(28):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    time.sleep(1.8)
    if keyboard_shown():
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])
        time.sleep(0.6)


def pixel(path, box):
    im = Image.open(path).convert("RGB")
    x, y, w, h, _ = box
    crop = im.crop((x - 6, y - 6, x + w + 6, y + h + 6))
    px = list(crop.getdata())
    return tuple(sum(c[i] for c in px) // len(px) for i in range(3))


def check(name, ok, detail=""):
    results.append((name, bool(ok), detail))
    print("%s  %s%s" % ("PASS" if ok else "FAIL", name, ("  <- " + str(detail)) if detail else ""))


def main():
    # 1 ── persistence: the chosen corridor survives a relaunch
    launch("04")
    tap("Baturraden")
    launch("04")  # force-stop + cold start in between
    path = shot("persist_after_relaunch")
    box = next((r for r in ocr(path) if "Baturraden" in r[4]), None)
    if box:
        col = pixel(path, box)
        check("choice survives relaunch (corridor pill still active)",
              col[1] > col[0] + 20 and col[1] > col[2] + 20, "avg rgb %s" % (col,))
    else:
        check("choice survives relaunch (corridor pill still active)", False, "pill not found")

    # 2 ── settings picker changes a stored preference
    launch("17")
    tap("Route Preferences")
    sheet = shot("settings_sheet")
    check("settings row opens a chooser", "Shortest" in text_of(sheet) and "Scenic" in text_of(sheet))
    tap("Scenic")
    after = shot("settings_after_pick")
    check("picked value is shown on the row", "Scenic" in text_of(after))
    tap("About Arahin")
    about = shot("settings_about")
    check("About opens a dialog", "ARAHIN 1.0" in text_of(about))
    tap("Tutup")

    # 3 ── system back walks the stack instead of leaving the app
    launch("17")
    sh([ADB, "shell", "input", "keyevent", "4"])
    time.sleep(1.2)
    back = shot("back_from_settings")
    check("system back returns to the profile", "YOUR ARAHIN" in text_of(back))

    # 4 ── login validation + help
    launch("03")
    tap("raka.pratama@email.com")   # focus the email field
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(24):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    time.sleep(1.8)
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])
    time.sleep(0.6)
    login = shot("login_invalid")
    check("clearing the email blocks Log In and says why",
          "Lengkapi email" in text_of(login))
    # The old "Forgot password?" link only ever printed a fake "reset link sent"; it was removed
    # rather than left as a promise the app cannot keep.
    check("there is no dead forgot-password link", "Forgot password" not in text_of(login))

    # 5 ── search filters + result count
    launch("06")
    # start from a clean query so the chips filter the whole dataset
    tap_edit_text()
    clear_field()
    tap("Wisata")
    wisata = shot("search_wisata")
    t = text_of(wisata)
    check("Wisata filter keeps wisata and drops cafés",
          "Menara" in t and "Society Coffee House" not in t, t[:100])
    tap("Saved")
    saved = shot("search_saved")
    t2 = text_of(saved)
    check("Saved filter shows saved places only",
          "Baturraden" in t2 and "Menara" not in t2)

    # 6 ── map controls: zoom + satellite style (icon-only buttons in the right column)
    launch("12")
    # the five round map tools sit in one column at x≈980, y=1285/1427/1569/1711/1853
    tap_desc("Pusatkan peta")                                # crosshair → reset view
    base = text_of(shot("map_before"))
    z0 = re.search(r"z(\d{1,2})", base)
    check("map badge reports the tile zoom level", z0 is not None, base[-70:])
    tap_desc("Tambah")                                       # plus → zoom in
    zoomed = text_of(shot("map_zoom"))
    z1 = re.search(r"z(\d{1,2})", zoomed)
    check("zoom button raises the tile zoom",
          z1 is not None and z0 is not None and int(z1.group(1)) > int(z0.group(1)),
          "z%s -> z%s" % (z0.group(1) if z0 else "?", z1.group(1) if z1 else "?"))
    tap_desc("Lapisan peta")                                  # layers → hide markers
    layered = text_of(shot("map_layers"))
    check("layers button toggles the markers", "penanda" not in layered, layered[-60:])
    tap_desc("Pusatkan peta")                                # crosshair → reset again
    recentered = text_of(shot("map_recentered"))
    z2 = re.search(r"z(\d{1,2})", recentered)
    check("crosshair resets the tile zoom", z2 is not None and int(z2.group(1)) == int(z0.group(1)),
          recentered[-60:])

    ok = sum(1 for _, passed, _ in results if passed)
    print("\n%d/%d feature checks passed -> %s" % (ok, len(results), OUT))
    return 0 if ok == len(results) else 1


if __name__ == "__main__":
    sys.exit(main())
