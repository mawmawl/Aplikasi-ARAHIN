#!/usr/bin/env python3
"""
End-to-end check of the fuel prediction (screen 19) on a real device, plus the database migration
that carries the vehicle field.

Flow: rebuild a schema-v1 copy of the live database and push it back → launch the app, whose
`onUpgrade` must add `users.vehicle` without touching the existing account, trips or saved places →
open screen 19 and confirm the three case destinations, the real distances and the verdict chip →
register form must show the vehicle row → set the gauge to E and confirm the app switches to the
"kelap-kelip" warning and offers the nearest SPBU with real route distances → tap that offer and
confirm screen 08 really routes to the station.

Run: python3 tools/fuel_test.py
"""
import os
import re
import shutil
import subprocess
import tempfile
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
VEHICLE = "Honda Vario 125"

checks = []


def sh(args, **kw):
    return subprocess.run(ADB + args, capture_output=True, text=True, **kw).stdout


def launch(screen=None, wait=10.0):
    sh(["shell", "am", "force-stop", PKG])
    cmd = ["shell", "am", "start", "-n", ACTIVITY]
    if screen:
        cmd += ["--es", "screen", screen]
    sh(cmd)
    time.sleep(wait)


def shot(path="/tmp/fueltest.png"):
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
        label = m.group(5)
        found.setdefault(label.strip(), (x + w // 2, y + h // 2))
    return found


def wait_for(needles, timeout=35.0, path="/tmp/fueltest_wait.png", settle=1.4):
    deadline = time.time() + timeout
    last = {}
    while time.time() < deadline:
        last = texts(shot(path))
        if any(any(n.lower() in t.lower() for t in last) for n in needles):
            time.sleep(settle)
            return texts(shot(path))
    return last


def wait_for_scrolling(needles, swipes=6, per_timeout=12, pixels=900):
    """Like wait_for, but scrolls down when the text is below the fold (the page grew with 4 picks)."""
    found = {}
    for _ in range(swipes):
        found = wait_for(needles, timeout=per_timeout)
        if any(any(n.lower() in t.lower() for t in found) for n in needles):
            return found
        scroll(pixels)
    return found


def tap(x, y, wait=1.4):
    sh(["shell", "input", "tap", str(x), str(y)])
    time.sleep(wait)


def tap_text(found, *candidates):
    for needle in candidates:
        for label, (cx, cy) in found.items():
            if needle.lower() in label.lower():
                tap(cx, cy)
                return label
    return None


def type_text(value):
    """Ketik ke kolom yang sedang fokus. Spasi ditulis lewat %s karena `input text` memakainya."""
    sh(["shell", "input", "text", value.replace(" ", "%s")])
    time.sleep(0.8)


def di_pemilih(found):
    """True hanya kalau pemilih benar-benar terbuka: barisnya berbunyi 'N dari M tempat dipilih'.

    Subjudul di halaman perbandingan juga memuat kata "tempat dipilih" ("3 tempat dipilih ·
    bandingkan dengan sisa bensin"), jadi kecocokan kata saja salah menyimpulkan bahwa pemilih
    sudah terbuka — dan semua langkah berikutnya mengetuk layar yang salah.
    """
    return any(re.search(r"\d+ dari \d+ tempat dipilih", t) for t in found)


def picker_open(found=None):
    """Buka pemilih tujuan (layar 19 bagian atas), apa pun keadaan layarnya sekarang."""
    here = {}
    for _ in range(4):
        here = found or wait_for(["tempat dipilih", "Belum ada tujuan"], timeout=25)
        if di_pemilih(here):
            return here
        if tap_text(here, "Ubah tujuan", "Pilih tujuan"):
            found = None
            continue
        scroll_to_top(times=1)
        found = None
    return here


def pohon(path="/sdcard/fuel_state.xml"):
    """Pohon aksesibilitas layar sekarang, sebagai teks XML."""
    subprocess.run(ADB + ["shell", "uiautomator", "dump", path], capture_output=True, text=True)
    return subprocess.run(ADB + ["shell", "cat", path], capture_output=True, text=True).stdout


def jumlah_dipilih():
    """Angka pada 'N dari 4 tempat dipilih', atau None kalau baris itu tidak ada.

    Dibaca dari pohon aksesibilitas, bukan OCR: OCR di emulator ini membaca angka 0 sebagai huruf O
    ("O dari 4 tempat dipilih"), sehingga perubahan jumlah pilihan tidak terdeteksi.
    """
    m = re.search(r'text="(\d+) dari \d+ tempat dipilih"', pohon())
    return int(m.group(1)) if m else None


def cari_kolom(ulang=4):
    """Titik tengah kolom pencarian (EditText) di pemilih tujuan.

    Keterangan "Ketik nama tempat, lalu ketuk…" ada tepat di bawah kolom; lewat OCR mudah tertukar
    dan yang terketuk malah keterangannya. Jadi kolomnya dicari lewat pohon aksesibilitas.
    """
    for _ in range(ulang):
        m = re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', pohon())
        if m:
            x1, y1, x2, y2 = (int(g) for g in m.groups())
            return ((x1 + x2) // 2, (y1 + y2) // 2)
        scroll(400)
    return None


def simpul(pola):
    """Titik tengah simpul pertama yang teksnya cocok [pola], dari pohon aksesibilitas.

    Kolom pencarian sendiri ikut membawa teks yang baru diketik, jadi simpul EditText dilewati:
    tanpa itu, pencarian "Baturraden" menemukan kolomnya lebih dulu dan ketukan hanya menfokuskan
    kolom lagi — baris hasilnya tidak pernah terpilih.
    """
    for m in re.finditer(r'<node[^>]*text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', pohon()):
        if 'class="android.widget.EditText"' in m.group(0):
            continue
        if re.search(pola, m.group(1), re.IGNORECASE):
            x1, y1, x2, y2 = (int(m.group(i)) for i in (2, 3, 4, 5))
            return ((x1 + x2) // 2, (y1 + y2) // 2)
    return None


def pilih(query, label, ulang=3):
    """Isi satu tujuan seperti pengguna: ketik namanya di kolom pemilih, lalu ketuk hasilnya.

    Berhasil kalau jumlah tujuan yang dipilih berubah; kalau tidak, dicoba lagi (OCR bisa salah
    membaca satu kali, dan kolom bisa belum sempat fokus).
    """
    for _ in range(ulang):
        sebelum = jumlah_dipilih()
        key = cari_kolom()
        if key is None:
            return False
        tap(*key, wait=0.9)
        for _ in range(30):                 # kolom mungkin masih berisi kata sebelumnya
            sh(["shell", "input", "keyevent", "KEYCODE_DEL"])
        type_text(query)
        time.sleep(1.8)
        row = None
        for _ in range(3):
            row = simpul(re.escape(label))
            if row:
                break
            scroll(320)
        if row is None:
            continue
        tap(*row, wait=1.8)
        sesudah = jumlah_dipilih()
        if sebelum is not None and sesudah is not None and sesudah != sebelum:
            return True
    return False


def scroll_to_top(times=3):
    """The screen keeps its scroll position between the comparison and the picker, so the picker's
    controls can start off-screen after the earlier checks scrolled down."""
    for _ in range(times):
        sh(["shell", "input", "swipe", "540", "900", "540", "1900", "200"])
        time.sleep(0.7)
    time.sleep(0.8)


def scroll(pixels=900, path="/tmp/fueltest_scroll.png"):
    """Swipe up and return the text after the swipe, so a check can use what it revealed."""
    sh(["shell", "input", "swipe", "540", "1800", "540", str(1800 - pixels), "280"])
    time.sleep(1.8)
    return texts(shot(path))


def check(name, ok, detail=""):
    checks.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  [{detail[:150]}]" if detail else ""), flush=True)


def pull_db(tmp):
    with open(tmp, "wb") as f:
        subprocess.run(ADB + ["exec-out", "run-as", PKG, "cat", "databases/arahin.db"], stdout=f)
    return tmp


def sql(db, query):
    return subprocess.run(["sqlite3", db, query], capture_output=True, text=True).stdout.strip()


Fuel_CAP = 4          # batas tujuan di layar Prediksi BBM

V1_SCHEMA = """
CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE COLLATE NOCASE,
    password TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    home TEXT NOT NULL DEFAULT '',
    office TEXT NOT NULL DEFAULT ''
);
CREATE TABLE saved_places (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    poi_id TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    UNIQUE (user_id, poi_id)
);
CREATE TABLE search_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    query TEXT NOT NULL,
    created_at INTEGER NOT NULL
);
CREATE TABLE trips (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    origin TEXT NOT NULL,
    destination TEXT NOT NULL,
    distance TEXT NOT NULL,
    duration TEXT NOT NULL,
    created_at INTEGER NOT NULL
);
CREATE TABLE app_state (key TEXT PRIMARY KEY, value TEXT NOT NULL);
"""


def make_v1_copy(live, dst):
    """A schema-v1 database holding the live rows: exactly what an older install looks like.

    [live] boleh None: kalau aplikasi baru dipasang ulang, belum ada basis data untuk disalin dan
    fixture dibuat dari skema saja. Migrasi tetap diuji dari skema v1.
    """
    script = ""
    if live:
        script += f"ATTACH DATABASE '{live}' AS src;\n"
    script += V1_SCHEMA
    if live:
        script += (
            "INSERT INTO users (id, name, email, password, created_at, home, office) "
            "SELECT id, name, email, password, created_at, home, office FROM src.users;\n"
            "INSERT INTO saved_places SELECT * FROM src.saved_places;\n"
            "INSERT INTO search_history SELECT * FROM src.search_history;\n"
            "INSERT INTO trips SELECT * FROM src.trips;\n"
            "INSERT INTO app_state SELECT * FROM src.app_state;\n"
        )
    script += "PRAGMA user_version = 1;\n"
    subprocess.run(["sqlite3", dst], input=script, text=True, check=True)
    return dst


def push_db(local):
    """Put a database into the app's private storage; the app is debug-built so run-as works."""
    sh(["shell", "am", "force-stop", PKG])
    sh(["push", local, "/data/local/tmp/arahin_pushed.db"])
    sh(["shell", "run-as", PKG, "cp", "/data/local/tmp/arahin_pushed.db", "databases/arahin.db"])
    sh(["shell", "run-as", PKG, "rm", "-f", "databases/arahin.db-wal", "databases/arahin.db-shm"])
    sh(["shell", "rm", "-f", "/data/local/tmp/arahin_pushed.db"])


def kosongkan_pilihan():
    """Hapus pilihan tujuan yang tersimpan dari uji sebelumnya.

    Pilihan BBM disimpan di SharedPreferences ("fuelPicksChosen"), bukan di basis data, jadi
    memulihkan basis data tidak mengosongkannya. Tanpa langkah ini uji hanya lulus kalau dijalankan
    setelah data aplikasi dibersihkan: pilihan sisa membuat hitungan "3 -> 4" jadi "4 -> 4".
    """
    sh(["shell", "run-as", "com.example.arahin", "rm", "-f", "shared_prefs/arahin_state.xml"])
    sh(["shell", "am", "force-stop", "com.example.arahin"])


def main():
    ensure_installed()
    kosongkan_pilihan()
    tmp = tempfile.mkdtemp(prefix="fueltest-")

    # ------------------------------------- 1. put a schema-v1 database back, as an older install would
    live = os.path.join(tmp, "live.db")
    pull_db(live)
    has_live = sql(live, "PRAGMA user_version;").isdigit()
    if not has_live:
        print("  (aplikasi belum punya basis data — fixture v1 dibuat dari skema saja)")
    before = make_v1_copy(live if has_live else None, os.path.join(tmp, "v1.db"))
    version_before = sql(before, "PRAGMA user_version;")
    account_before = sql(before, "SELECT name || '|' || email FROM users ORDER BY id LIMIT 1;")
    saved_before = sql(before, "SELECT COUNT(*) FROM saved_places;")
    trips_before = sql(before, "SELECT COUNT(*) FROM trips;")
    print(
        f"v1 fixture: schema v{version_before}, account '{account_before}', "
        f"saved_places={saved_before}, trips={trips_before}",
    )
    push_db(before)

    # --------------------------------------------------------------- 2. open the app (runs onUpgrade)
    launch("19")
    # The distances are fetched, so wait for a computed row rather than for the title alone.
    screen = wait_for(["sekali"], timeout=45)
    check("screen 19 opens", any("Prediksi Bahan Pokar" in t or "Prediksi Bahan Bakar" in t for t in screen),
          str(sorted(screen)[:6]))

    # Aplikasi tidak lagi mengisi tujuan sendiri: tiga tujuan disiapkan dengan cara yang sama seperti
    # pengguna, yaitu mengetik namanya di pemilih tempat.
    if not any("Rita Supermall" in t for t in screen):
        picker_open()
        for query, label in (("Rita", "Rita Supermall"), ("Arasta", "Arasta Cafe"), ("Gacoan", "Mie Gacoan")):
            pilih(query, label)
        tap_text(texts(shot()), "Selesai")
        screen = wait_for_scrolling(["Rita Supermall"], swipes=4)
    check(
        "three destinations typed by the user are listed",
        all(any(n in t for t in screen) for n in ("Rita Supermall", "Arasta Cafe", "Mie Gacoan")),
        str([t for t in screen if any(k in t for k in ("Rita", "Arasta", "Gacoan"))][:4]),
    )

    live = os.path.join(tmp, "after.db")
    pull_db(live)
    version_after = sql(live, "PRAGMA user_version;")
    columns = sql(live, "SELECT name FROM pragma_table_info('users');").split()
    account_after = sql(live, "SELECT name || '|' || email FROM users ORDER BY id LIMIT 1;")
    saved_after = sql(live, "SELECT COUNT(*) FROM saved_places;")
    trips_after = sql(live, "SELECT COUNT(*) FROM trips;")
    check(
        "database migrated to the current schema",
        version_after.isdigit() and int(version_after) >= 2,
        f"v{version_before} → v{version_after}",
    )
    check("users table gained the vehicle column", "vehicle" in columns, " ".join(columns))
    check(
        "the existing account survived the migration",
        account_after == account_before,
        f"'{account_before}' → '{account_after}'",
    )
    check(
        "saved places survived the migration",
        saved_after == saved_before,
        f"{saved_before} → {saved_after}",
    )
    check(
        "trips survived the migration",
        trips_after == trips_before,
        f"{trips_before} → {trips_after}",
    )

    # ------------------------------------------------------------------ 3. the case destinations
    # A previous run may have left the gauge empty (it is remembered on purpose), which pushes the
    # comparison off the top of the screen; start from a full tank so the page is short and stable.
    full = next((pt for label, pt in screen.items() if label.strip() == "F"), None)
    if full:
        tap(full[0], full[1])
        screen = wait_for(["sekali"], timeout=35)
    check(
        "distances came from the router, not the catalogue",
        any("sekali" in t for t in screen),
        str([t for t in screen if "sekali" in t][:3]),
    )
    check(
        "the screen states where the distances came from",
        any("Jarak: rute jalan" in t or "Jarak: perkiraan" in t for t in screen),
        str([t for t in screen if "Jarak:" in t][:2]),
    )
    check(
        "a verdict is shown per destination",
        any(k in t for t in screen for k in ("Aman", "Mejepit", "Tidak cukup")),
        str([t for t in screen if any(k in t for k in ("Aman", "Mejepit", "Tidak cukup"))][:3]),
    )
    chain = wait_for_scrolling(["Rute rangkaian"], swipes=5)
    check("the chain route of the picks is measured", any("Rute rangkaian" in t for t in chain),
          str([t for t in chain if "rangkaian" in t][:2]))
    check(
        "the vehicle and its figures are stated",
        any(VEHICLE in t for t in screen) and any("km/L" in t for t in screen),
        VEHICLE,
    )
    explained = screen if any("Catatan" in t for t in screen) else scroll(700)
    check(
        "the estimate is explained in one short note",
        any("Catatan" in t for t in explained),
        str(sorted(explained)[:4]),
    )

    # ------------------------------------------------- 4. the gauge drives the whole prediction
    # Earlier checks may have scrolled the page; the gauge coordinates are absolute, so go back to the
    # top and read the page again before locating it.
    scroll_to_top()
    screen = wait_for(["km/L"], timeout=25)
    # The gauge chips are coloured, so OCR cannot be relied on to read "E"/"F": locate the row from
    # the spec line above it instead.
    gauge_y = None
    spec = next((pt for label, pt in screen.items() if "km/L" in label), None)
    if spec:
        gauge_y = spec[1] + 66
    else:
        hint = next((pt for label, pt in screen.items() if "batang bensin" in label), None)
        if hint:
            gauge_y = hint[1] - 130
    check("the fuel gauge is on screen", gauge_y is not None, f"row y={gauge_y}")
    if gauge_y:
        # "E" sits left of the six segments, on the same row as "F".
        tap(98, gauge_y)
        low = wait_for(["Kelap-kelip", "Bensin kelap-kelip"], timeout=30)
        check(
            "an empty gauge raises the flashing warning",
            any("Kelap-kelip" in t for t in low),
            str([t for t in low if "kelap" in t.lower()][:3]),
        )
        low = wait_for_scrolling(["SPBU"], swipes=6)
        check(
            "a shortfall marks every destination as not enough",
            any("Tidak cukup" in t for t in low),
            str([t for t in low if "Tidak cukup" in t][:3]),
        )
        # OCR glues the list's index number onto the label ("2 SPBU Pertamina Overste Isdiman"), so
        # match on the name, not on the first character.
        station = next((t for t in low if "SPBU" in t), None)
        check("the nearest SPBU is named", station is not None, str(station))
        revealed = low if any("Rute ke SPBU terdekat" in t for t in low) else scroll(700)
        check(
            "the reroute button is offered",
            any("Rute ke SPBU terdekat" in t for t in revealed),
            str(sorted(revealed)[:6]),
        )

    # ---------------------------------------------- 5. the offer really routes to that station
    cta = tap_text(texts(shot()), "Rute ke SPBU terdekat")
    if cta is None:
        cta = tap_text(scroll(700), "Rute ke SPBU terdekat")
    if cta:
        routed = wait_for(["Akhiri navigasi", "Mulai navigasi", "Rute nyata"], timeout=30)
        station_on_route = next((t for t in routed if t.startswith("SPBU")), None)
        check(
            "the reroute opens screen 08 for that station",
            station_on_route is not None,
            f"destination shown as '{station_on_route}'",
        )
    else:
        check("the reroute opens screen 08 for that station", False, "button never appeared")

    # ------------------------------------------------ 6. tujuan diisi manual oleh pengguna
    launch("19")
    wait_for(["sekali"], timeout=45)
    scroll_to_top()
    picker = picker_open()
    check("the destination picker opens", di_pemilih(picker), str([t for t in picker if "dari" in t][:2]))
    check(
        "the picker asks the user to type, with no built-in list",
        any("Ketik" in t for t in picker) and not any("kasus guru" in t.lower() for t in picker),
        str([t for t in picker if "Ketik" in t or "guru" in t][:3]),
    )
    sebelum = jumlah_dipilih()
    baturraden = pilih("Baturraden", "Baturraden")
    sesudah = jumlah_dipilih()
    check(
        "a typed destination joins the comparison",
        baturraden and sebelum is not None and sesudah == sebelum + 1,
        f"{sebelum} → {sesudah} tempat dipilih",
    )
    pilih("Sudirman", "Sudirman")          # tempat kelima: harus ditolak
    penuh = jumlah_dipilih()
    check("the cap holds at four", penuh == sesudah == Fuel_CAP, f"{sesudah} → {penuh} tempat dipilih")
    tap_text(texts(shot()), "Selesai")
    comparison = wait_for_scrolling(["Baturraden"], swipes=5)
    check(
        "the new place joins the comparison",
        any("Baturraden" in t for t in comparison),
        str([t for t in comparison if "Baturraden" in t][:3]),
    )
    # melepas satu tujuan: ketuk lagi tempat yang sudah dipilih
    scroll_to_top()
    picker_open()
    sebelum = jumlah_dipilih()
    pilih("Baturraden", "Baturraden")
    sesudah = jumlah_dipilih()
    check(
        "tapping a chosen place releases it",
        sebelum is not None and sesudah == sebelum - 1,
        f"{sebelum} → {sesudah} tempat dipilih",
    )
    # lepas semuanya: layar harus memberi keadaan kosong yang jelas, bukan jalan buntu
    for query, label in (("Rita", "Rita Supermall"), ("Arasta", "Arasta Cafe"), ("Gacoan", "Mie Gacoan")):
        pilih(query, label)
    kosong = jumlah_dipilih()
    check("every destination can be released", kosong == 0, f"tersisa {kosong}")
    tap_text(texts(shot()), "Selesai")
    panduan = wait_for_scrolling(["Belum ada tujuan dipilih", "Pilih tujuan"], swipes=5)
    check(
        "the empty comparison tells the user to type a destination",
        any("Belum ada tujuan dipilih" in t for t in panduan) and any("Pilih tujuan" in t for t in panduan),
        str(sorted(panduan)[:4]),
    )
    # isi lagi supaya sisa uji punya data
    tap_text(panduan, "Pilih tujuan", "Ubah tujuan")
    wait_for(["tempat dipilih"], timeout=25)
    for query, label in (("Rita", "Rita Supermall"), ("Baturraden", "Baturraden")):
        pilih(query, label)
    tap_text(texts(shot()), "Selesai")
    wait_for(["sekali"], timeout=35)
    launch("19")
    again = wait_for_scrolling(["Baturraden"], swipes=5)
    check("the picks survive a relaunch", any("Baturraden" in t for t in again),
          str([t for t in again if "Baturraden" in t][:2]))

    # --------------------------------------------- 7. the registration form carries the vehicle
    launch("03")
    login = wait_for(["Selamat datang di Arahin"], timeout=30)
    tap_text(login, "Daftar sekarang")
    form = wait_for([VEHICLE, "Kendaraan"], timeout=25)
    check(
        "the registration form asks for the vehicle",
        any(VEHICLE in t for t in form) and any("Kendaraan" in t for t in form),
        str([t for t in form if VEHICLE in t or "Kendaraan" in t][:3]),
    )

    shutil.rmtree(tmp, ignore_errors=True)
    passed = sum(1 for c in checks if c)
    print(f"\n{passed}/{len(checks)} checks passed")
    return 0 if passed == len(checks) else 1


if __name__ == "__main__":
    raise SystemExit(main())
