"""Ukur apakah peta kecil di tab Jelajah menutup seluruh kotaknya.

Keluhan aslinya: "gambar map-nya seperti terpotong". Penyebabnya bukan jaringan: kotak peta hanya
terisi ubin di bagian atas, sisanya warna latar polos (0xFFE9EDE6), dan penanda menggantung di
perbatasan. Skrip ini mengukur persentase piksel berwarna latar di dalam kotak peta — angka kecil
berarti peta menutup kotaknya.

Kotak diukur pada koordinat tetap (layar 1080x2400, density 420): kartu 200 dp, kotak peta 104 dp
= 273 px. Kalau tata letak kartu berubah, perbarui KOTAK.
"""

import os
import re
import subprocess
import sys
import time

from PIL import Image

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
DEV = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
LATAR = (233, 237, 230)  # 0xFFE9EDE6, warna dasar OsmMap
KOTAK = [("kartu 1", (80, 620, 1000, 890)), ("kartu 2", (80, 1000, 1000, 1270))]


def sh(*a):
    return subprocess.run([ADB, "-s", DEV] + list(a), capture_output=True, text=True, timeout=90).stdout


def segar():
    if not sh("shell", "pm", "path", "com.example.arahin").strip().startswith("package:"):
        subprocess.run([ADB, "-s", DEV, "install", "-r", "app/build/outputs/apk/debug/app-debug.apk"],
                       capture_output=True, text=True, timeout=180)
    sh("shell", "pm", "grant", "com.example.arahin", "android.permission.ACCESS_FINE_LOCATION")
    sh("shell", "am", "force-stop", "com.example.arahin")
    time.sleep(1)
    sh("shell", "am", "start", "-n", "com.example.arahin/.MainActivity", "--es", "screen", "05")
    time.sleep(5)
    # Layar pembuka menunggu satu ketukan sebelum masuk aplikasi.
    sh("shell", "input", "tap", "540", "1200")
    time.sleep(4)


def potret(path):
    """Screenshot tangkapan layar; diulang kalau adb mengembalikan berkas kosong.""" 
    for _ in range(4):
        with open(path, "wb") as f:
            subprocess.run([ADB, "-s", DEV, "exec-out", "screencap", "-p"], stdout=f, timeout=90)
        try:
            return Image.open(path).convert("RGB")
        except Exception:
            time.sleep(2)
    raise RuntimeError("screencap gagal: berkas bukan gambar")


def hitung(im, kotak):
    x1, y1, x2, y2 = kotak
    total = 0
    latar = 0
    for y in range(y1, y2, 2):
        for x in range(x1, x2, 2):
            total += 1
            if im.getpixel((x, y)) == LATAR:
                latar += 1
    return 100.0 * latar / max(total, 1)


def main():
    segar()
    hasil = []
    for tunggu in (2, 8, 15):
        time.sleep(tunggu if not hasil else tunggu - hasil[-1][0])
        im = potret(f"/tmp/jelajah_{tunggu}s.png")
        baris = []
        for nama, kotak in KOTAK:
            persen = hitung(im, kotak)
            baris.append(f"{nama} {persen:5.1f}%")
            hasil.append((tunggu, nama, persen))
        print(f"  {tunggu:>2}s  " + "  ".join(baris))

    akhir = [p for t, n, p in hasil if t == hasil[-1][0]]
    buruk = [p for p in akhir if p > 15]
    print()
    if buruk:
        print(f"GAGAL: kotak peta masih {max(buruk):.1f}% warna latar setelah 15 detik — peta terpotong.")
        return 1
    print(f"OK: setelah 15 detik peta mengisi kotaknya (sisa latar {max(akhir):.1f}%, itu jalan/label).")
    return 0


if __name__ == "__main__":
    sys.exit(main())