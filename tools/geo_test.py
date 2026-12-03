#!/usr/bin/env python3
"""
Location + map integration on a real device (emulator, because the position is injected with
`adb emu geo fix`).

What it proves:
  1. a position injected into the device is what the fuel screen measures from ("Dari lokasi saya",
     and the place you are standing on reads 0,0 km),
  2. the map draws a marker for that place where the projection says it should be, and tapping it
     selects the right place — i.e. the pins sit on the map, not somewhere near it,
  3. the zoom buttons move the same camera state the pinch gesture moves (z14.0 → z15.0 → z14.0).

Pinch itself cannot be injected through adb (single pointer only); its maths is covered by
MapMathTest, which is what keeps the point under the fingers fixed.

Run: python3 tools/geo_test.py
"""
import math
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

# Where the case study's third place is: standing here makes "Mie Gacoan" 0 km away.
FIX_LAT, FIX_LNG = -7.4127411, 109.2527681
GACOAN = (FIX_LAT, FIX_LNG)
SOCIETY = (-7.421944, 109.243889)   # catalogue entry whose degrees/minutes/seconds used to be skipped

checks = []


def sh(args):
    return subprocess.run(ADB + args, capture_output=True, text=True).stdout


def shot(path="/tmp/geotest.png"):
    with open(path, "wb") as f:
        subprocess.run(ADB + ["exec-out", "screencap", "-p"], stdout=f)
    return path


def texts(path):
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    found = {}
    for line in out.splitlines():
        m = re.match(r"\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$", line)
        if not m:
            continue
        x, y, w, h = (int(m.group(i)) for i in range(1, 5))
        found.setdefault(m.group(5).strip(), (x + w // 2, y + h // 2))
    return found


def wait_for(needles, timeout=40.0, path="/tmp/geotest_wait.png", settle=1.4):
    deadline = time.time() + timeout
    last = {}
    while time.time() < deadline:
        last = texts(shot(path))
        if any(any(n.lower() in t.lower() for t in last) for n in needles):
            time.sleep(settle)
            return texts(shot(path))
        time.sleep(1.2)
    return last


def tap(x, y, wait=2.2):
    sh(["shell", "input", "tap", str(int(x)), str(int(y))])
    time.sleep(wait)


def tap_text(found, *needles):
    for needle in needles:
        for label, (cx, cy) in found.items():
            if needle.lower() in label.lower():
                tap(cx, cy)
                return label
    return None


def launch(screen, wait=16):
    sh(["shell", "am", "force-stop", PKG])
    sh(["shell", "am", "start", "-n", ACTIVITY, "--es", "screen", screen])
    time.sleep(wait)


def density():
    out = sh(["shell", "wm", "density"])
    m = re.search(r"(\d+)", out)
    dpi = int(m.group(1)) if m else 420
    return dpi / 160.0


def screen_size():
    out = sh(["shell", "wm", "size"])
    m = re.search(r"(\d+)x(\d+)", out)
    return (int(m.group(1)), int(m.group(2))) if m else (1080, 2400)


def project(lat, lng, centre_lat, centre_lng, zoom, width, height, tile_px):
    """The same Web-Mercator maths the app uses, so the test knows where a pin should be."""
    world = tile_px * (2 ** zoom)

    def wx(value):
        return (value + 180.0) / 360.0 * world

    def wy(value):
        rad = math.radians(value)
        return (1.0 - math.log(math.tan(rad) + 1.0 / math.cos(rad)) / math.pi) / 2.0 * world

    origin_x = wx(centre_lng) - width / 2
    origin_y = wy(centre_lat) - height / 2
    return wx(lng) - origin_x, wy(lat) - origin_y


def pohon(path="/sdcard/geo_state.xml"):
    """Pohon aksesibilitas layar sekarang (untuk kolom isian dan baris hasil yang tidak terbaca OCR)."""
    subprocess.run(ADB + ["shell", "uiautomator", "dump", path], capture_output=True, text=True)
    return subprocess.run(ADB + ["shell", "cat", path], capture_output=True, text=True).stdout


def simpul(pola):
    """Titik tengah simpul pertama yang teksnya cocok [pola]; kolom EditText dilewati."""
    for m in re.finditer(r'<node[^>]*text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', pohon()):
        if 'class="android.widget.EditText"' in m.group(0):
            continue
        if re.search(pola, m.group(1), re.IGNORECASE):
            x1, y1, x2, y2 = (int(m.group(i)) for i in (2, 3, 4, 5))
            return ((x1 + x2) // 2, (y1 + y2) // 2)
    return None


def pilih_tujuan(query, label):
    """Tambahkan satu tujuan lewat pemilih, seperti pengguna: ketik namanya, ketuk hasilnya.

    Layar Prediksi BBM tidak lagi mengisi tujuan sendiri, jadi uji ini harus memilihnya dulu —
    kalau tidak, "tempat di bawah posisi" tidak pernah muncul di perbandingan.
    """
    found = texts(shot())
    if not tap_text(found, "Pilih tujuan", "Ubah tujuan"):
        return False
    time.sleep(2.0)
    m = re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', pohon())
    if not m:
        return False
    x1, y1, x2, y2 = (int(g) for g in m.groups())
    tap((x1 + x2) // 2, (y1 + y2) // 2, wait=0.9)
    for _ in range(24):
        sh(["shell", "input", "keyevent", "KEYCODE_DEL"])
    sh(["shell", "input", "text", query])
    time.sleep(1.8)
    row = simpul(label)
    if row is None:
        return False
    tap(*row, wait=1.6)
    found = texts(shot())
    tap_text(found, "Selesai")
    time.sleep(2.0)
    return True


def check(name, ok, detail=""):
    checks.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  [{detail[:140]}]" if detail else ""), flush=True)


def main():
    ensure_installed()
    # Location permission is granted as if the user had accepted the dialog.
    sh(["shell", "pm", "grant", PKG, "android.permission.ACCESS_FINE_LOCATION"])
    sh(["shell", "pm", "grant", PKG, "android.permission.ACCESS_COARSE_LOCATION"])
    sh(["emu", "geo", "fix", str(FIX_LNG), str(FIX_LAT)])
    print(f"position injected: {FIX_LAT}, {FIX_LNG}")

    # ---------------------------------------------------------- 1. the fuel screen measures from here
    launch("19", wait=20)
    screen = wait_for(["sekali"], timeout=45)
    detail = next((t for t in screen if "dari lokasi" in t.lower()), "")
    check("the fuel screen measures from the device position", bool(detail), detail or str(sorted(screen)[:5]))
    # Berdiri di Mie Gacoan berarti tujuan itu 0 km jauhnya; dari pusat kota ~4 km. Tujuannya tidak
    # lagi terisi sendiri, jadi dipilih dulu dengan mengetik namanya di pemilih.
    if not any("Gacoan" in t for t in screen):
        pilih_tujuan("Gacoan", "Mie Gacoan")
        screen = wait_for(["sekali"], timeout=40)
    # The comparison can be below the fold, so walk down the page looking for it.
    zero = []
    for _ in range(4):
        zero = [t for t in screen if re.search(r"0,0 km", t)]
        if zero:
            break
        sh(["shell", "input", "swipe", "540", "1600", "540", "800", "250"])
        time.sleep(1.4)
        screen = texts(shot())
    check("the place under the position reads 0,0 km", bool(zero), str(zero[:2]))

    # ------------------------------------------------------------------- 2. the pin is where it says
    launch("12", wait=18)
    map_screen = wait_for(["Peta ·"], timeout=40)
    width, height = screen_size()
    tile_px = 256 * density()
    x, y = project(*SOCIETY, FIX_LAT, FIX_LNG, 14.0, width, height, tile_px)
    inside = 0 < x < width and 0 < y < height
    check("the test point projects inside the viewport", inside, f"({x:.0f}, {y:.0f})")
    if inside:
        tap(x, y)
        sheet = texts(shot())
        picked = next((t for t in sheet if "society" in t.lower()), None)
        check("tapping where the projection puts a pin selects that place", picked is not None,
              picked or str(sorted(sheet)[:6]))

    # ------------------------------------------------- 3. the buttons move the camera the pinch moves
    zoom_before = next((t for t in sheet if "z1" in t), "")
    plus = next((pt for label, pt in sheet.items() if label.strip() == "+"), None)
    if plus:
        tap(plus[0], plus[1])
        after_plus = wait_for(["Peta ·"], timeout=20)
        zoom_plus = next((t for t in after_plus if "z1" in t), "")
        check("the zoom-in button raises the zoom level", zoom_plus != zoom_before,
              f"{zoom_before} → {zoom_plus}")
        # The minus glyph is a drawn icon, so OCR often misses it: find it below the plus button
        # instead (44dp button + 10dp gap in the button column).
        minus = next((pt for label, pt in after_plus.items() if label.strip() in ("-", "–", "—")), None)
        if minus is None:
            minus = (plus[0], plus[1] + 54 * density())
        if minus:
            tap(minus[0], minus[1])
            after_minus = wait_for(["Peta ·"], timeout=20)
            zoom_minus = next((t for t in after_minus if "z1" in t), "")
            check("the zoom-out button lowers it again", zoom_minus == zoom_before,
                  f"{zoom_plus} → {zoom_minus}")
        else:
            check("the zoom-out button lowers it again", False, "minus button not found")
    else:
        check("the zoom-in button raises the zoom level", False, "plus button not found")

    passed = sum(1 for c in checks if c)
    print(f"\n{passed}/{len(checks)} checks passed")
    return 0 if passed == len(checks) else 1


if __name__ == "__main__":
    raise SystemExit(main())
