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
# Pemeriksaan manuver hanya jalan kalau rute nyata tersedia. Kalau tidak, cabangnya berganti jadi
# satu pemeriksaan "jujur offline" — jadi jumlah pemeriksaan berubah dan laporan "7/8" bisa dibaca
# seolah ada fitur hilang. Hitungan yang dilewati dicetak supaya penyebutnya tidak menyesatkan.
dilewati = 0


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


def _bounds(node):
    import xml.etree.ElementTree as ET
    b = node.get("bounds") or ""
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
    return tuple(int(g) for g in m.groups()) if m else None


def ui_click(label_re, wait=2.5):
    """Ketuk baris yang memuat [label_re].

    Yang diketuk adalah **simpul yang bisa diketuk di atasnya** (baris menu), bukan teks labelnya:
    di Compose, teks dan baris yang menangani ketukan adalah dua simpul berbeda, dan mengetuk teks
    kadang hanya menyentuh area yang tidak meneruskan ketukan.
    """
    import xml.etree.ElementTree as ET
    sh(["shell", "uiautomator", "dump", "/sdcard/nav_test_ui.xml"])
    xml = sh(["shell", "cat", "/sdcard/nav_test_ui.xml"])
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return False
    induk = {anak: ortu for ortu in root.iter() for anak in ortu}
    for node in root.iter("node"):
        teks = (node.get("text") or "") or (node.get("content-desc") or "")
        if not re.search(label_re, teks, re.I):
            continue
        calon = node
        while calon is not None and calon.get("clickable") != "true":
            calon = induk.get(calon)
        b = _bounds(calon if calon is not None else node)
        if not b:
            continue
        x1, y1, x2, y2 = b
        sh(["shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)])
        time.sleep(wait)
        return True
    return False


def ui_click_topleft(wait=2.5):
    """Ketuk tombol pertama yang bisa diketuk di kiri atas (menu di Beranda, kembali/X di layar lain).

    Dicari lewat pohon aksesibilitas, bukan koordinat tetap, karena tombolnya ikon tanpa teks.
    """
    sh(["shell", "uiautomator", "dump", "/sdcard/nav_test_ui.xml"])
    xml = sh(["shell", "cat", "/sdcard/nav_test_ui.xml"])
    for m in re.finditer(r'<node[^>]*clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        x1, y1, x2, y2 = (int(m.group(i)) for i in range(1, 5))
        if x1 < 240 and y1 < 300 and (x2 - x1) > 40 and (y2 - y1) > 40:
            sh(["shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)])
            time.sleep(wait)
            return True
    return False


def ui_until(pred, timeout=12.0):
    """Tunggu sampai layar memenuhi [pred]; kembalikan teks terakhir (animasi butuh waktu)."""
    deadline = time.time() + timeout
    last = []
    while time.time() < deadline:
        last = ui_texts()
        if pred(last):
            return last
        time.sleep(1.0)
    return last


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
    global dilewati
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
        dilewati += 2
        check(
            "without a route the screen says so instead of inventing turns",
            bool(honest) and not sentences,
            str(honest[:2] or [t for t in screen if "Perkiraan" in t][:2]),
        )
        print("     note: the device could not reach the routing server in this run, so the honest\n"
              "           state is what was checked. Manoeuvres are also covered by DirectionsTest (a\n"
              "           real OSRM reply) and ManoeuvreCardTest (rendered on the device).")

    # ---------------------------------------- 7. tombol kembali ke layar asal, bukan induk tetap
    # Regresi: dari Beranda, menu (garis dua) > Favorit, lalu tanda silang/kembali dulu membuka Profil
    # karena tombolnya memakai induk tetap, bukan layar yang benar-benar dibuka sebelumnya.
    launch("04", wait=12)
    home = ui_texts()
    if not any("mau ke mana" in t.lower() for t in home):
        ui_click("^Beranda$", 3.0)
        home = ui_texts()
    check("Beranda tampil sebelum uji kembali", any("mau ke mana" in t.lower() for t in home), str(home[:3]))

    menu = ui_click_topleft(3.0)
    sheet = ui_texts()
    check("menu garis dua terbuka", menu and any(t.strip() == "Favorit" for t in sheet), str(sheet[:4]))

    ui_click("^Favorit$", 1.0)
    fav = ui_until(lambda t: any("tempat yang ingin kamu simpan" in s.lower() for s in t))
    check(
        "Favorit terbuka dari menu Beranda",
        any("tempat yang ingin kamu simpan" in t.lower() for t in fav),
        str(fav[:3]),
    )

    ui_click_topleft(3.5)
    balik = ui_texts()
    check(
        "kembali dari Favorit mengembalikan ke Beranda, bukan Profil",
        any("mau ke mana" in t.lower() for t in balik) and not any("ARAHIN KAMU" in t for t in balik),
        str(balik[:4]),
    )

    # Dari Profil, Favorit harus kembali ke Profil (layar asal yang berbeda).
    ui_click("^Profil$", 1.0)
    profil = ui_until(lambda t: any("ARAHIN KAMU" in s or "Masuk sebagai tamu" in s for s in t))
    if any("ARAHIN KAMU" in t or "Masuk sebagai tamu" in t for t in profil):
        ui_click("^Favorit$", 1.0)
        fav2 = ui_until(lambda t: any("tempat yang ingin kamu simpan" in s.lower() for s in t))
        ui_click_topleft(1.0)
        balik2 = ui_until(lambda t: any("ARAHIN KAMU" in s or "Masuk sebagai tamu" in s or "mau ke mana" in s.lower() for s in t))
        check(
            "kembali dari Favorit (dibuka dari Profil) mengembalikan ke Profil",
            any("ARAHIN KAMU" in t or "Masuk sebagai tamu" in t for t in balik2),
            str(balik2[:4]),
        )
    else:
        check("kembali dari Favorit (dibuka dari Profil) mengembalikan ke Profil", False,
              f"layar Profil tidak terbuka: {str(profil[:3])}")

    # ---------------------------------------- 8. lonceng membuka pemberitahuan, bukan peta offline
    launch("04", wait=12)
    if not any("mau ke mana" in t.lower() for t in ui_texts()):
        ui_click("^Beranda$", 3.0)
    lonceng = ui_click("^Notifikasi$", 2.0)
    isi = ui_until(lambda t: any(s.strip() == "Pemberitahuan" for s in t), 10)
    check(
        "lonceng di Beranda membuka pemberitahuan",
        lonceng and any(s.strip() == "Pemberitahuan" for s in isi),
        str(isi[:3]),
    )
    check(
        "lonceng tidak lagi membuka peta offline",
        not any("Siap offline" in s or "Unduh peta" in s for s in isi),
        str(isi[:3]),
    )
    ui_click("^Tutup$", 2.0)

    # ---------------------------------------- 9. baris Pengaturan di profil bisa diketuk
    ui_click("^Profil$", 3.0)
    baris = ui_click("^Preferensi navigasi$", 2.0)
    peng = ui_until(lambda t: any("Mode perjalanan" in s for s in t), 10)
    check(
        "baris Pengaturan di profil membuka layar Pengaturan",
        baris and any("Mode perjalanan" in s for s in peng),
        str(peng[:3]),
    )

    passed = sum(1 for c in checks if c)
    catatan = f" · {dilewati} pemeriksaan dilewati (tanpa rute nyata, bukan gagal)" if dilewati else ""
    print(f"\n{passed}/{len(checks)} checks passed{catatan}")
    return 0 if passed == len(checks) else 1


if __name__ == "__main__":
    raise SystemExit(main())
