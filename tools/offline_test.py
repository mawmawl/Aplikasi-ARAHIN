#!/usr/bin/env python3
"""Uji layar Peta offline (13) di perangkat: pratinjau peta, unduhan yang sungguhan, dan kejujuran.

Yang diperiksa:
  1. Kartu "Peta tersimpan" memuat peta (bukan kotak teks kosong seperti sebelumnya).
  2. Tidak ada lagi bilah "Mengunduh paket offline... 100%" palsu.
  3. Menekan Unduh benar-benar menambah ubin di cache Coil, dan label "Tersimpan" baru muncul
     setelah ubin itu ada di perangkat.
  4. Keadaan tersimpan bertahan setelah aplikasi ditutup.
  5. Tanpa jaringan, penyimpanan TIDAK ditandai "Tersimpan" dan layar mengatakan gagal.

Jalankan: python3 tools/offline_test.py
"""

import os
import re
import subprocess
import sys
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
APK = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "app/build/outputs/apk/debug/app-debug.apk")
PROXY_MATI = "10.0.2.2:8899"

checks = []


def sh(*args, timeout=120):
    try:
        return subprocess.run([ADB, "-s", DEVICE] + list(args), capture_output=True, text=True,
                              timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        return ""


def check(name, ok, detail=""):
    checks.append(bool(ok))
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  [{str(detail)[:150]}]" if detail else ""), flush=True)


def pasang():
    if not sh("shell", "pm", "path", "com.example.arahin").strip().startswith("package:"):
        subprocess.run([ADB, "-s", DEVICE, "install", "-r", APK], capture_output=True, text=True, timeout=240)
    else:
        subprocess.run([ADB, "-s", DEVICE, "install", "-r", "-d", APK], capture_output=True, text=True, timeout=240)


def bersihkan():
    """Hapus ubin yang sudah ada dan daftar area supaya uji mulai dari nol."""
    sh("shell", "run-as", "com.example.arahin", "rm", "-rf", "cache/image_cache")
    sh("shell", "run-as", "com.example.arahin", "rm", "-f", "shared_prefs/arahin_state.xml")


def jumlah_ubin():
    keluaran = sh("shell", "run-as", "com.example.arahin", "ls", "-1", "cache/image_cache")
    return len([baris for baris in keluaran.splitlines() if baris.strip().endswith(".1")])


def buka():
    sh("shell", "am", "force-stop", "com.example.arahin")
    time.sleep(1)
    sh("shell", "am", "start", "-n", "com.example.arahin/.MainActivity", "--es", "screen", "13")
    time.sleep(7)
    sh("shell", "input", "tap", "540", "1200")   # layar pembuka butuh satu ketukan
    time.sleep(3)


def dump():
    sh("shell", "uiautomator", "dump", "/sdcard/offline_test.xml")
    return sh("shell", "cat", "/sdcard/offline_test.xml")


def teks(xml=None):
    return re.findall(r'text="([^"]+)"', xml or dump())


def tombol_unduh(xml):
    """Pusat tombol Unduh yang sedang tampil, urut dari atas."""
    hasil = []
    for m in re.finditer(r'text="Unduh"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        a, b, c, d = (int(g) for g in m.groups())
        hasil.append(((a + c) // 2, (b + d) // 2))
    return hasil


def potret(path="/tmp/offline_test.png"):
    with open(path, "wb") as f:
        subprocess.run([ADB, "-s", DEVICE, "exec-out", "screencap", "-p"], stdout=f, timeout=90)
    return path


def main():
    pasang()
    try:
        sh("shell", "settings", "put", "global", "http_proxy", ":0")
        sh("shell", "pm", "grant", "com.example.arahin", "android.permission.ACCESS_FINE_LOCATION")
        bersihkan()

        # ---------------------------------------------------------------- 1. layar 13 punya peta
        buka()
        xml = dump()
        layar = teks(xml)
        check("layar Peta offline terbuka", any("Peta offline" in t for t in layar), str(layar[:3]))
        check(
            "kartu Peta tersimpan memuat peta sungguhan",
            any("OpenStreetMap" in t for t in layar),
            str([t for t in layar if "OpenStreetMap" in t or "ubin" in t][:3]),
        )
        check(
            "tidak ada lagi bilah unduh palsu",
            not any("Mengunduh paket offline" in t or t.strip() == "100%" for t in layar),
            str([t for t in layar if "Mengunduh" in t or "100%" in t][:3]),
        )

        # ------------------------------------------------------- 2. unduh sungguhan menambah cache
        sebelum = jumlah_ubin()
        tombol = tombol_unduh(xml)
        check("ada tombol Unduh untuk area yang belum tersimpan", bool(tombol), str(tombol[:3]))
        if not tombol:
            raise SystemExit(1)
        sh("shell", "input", "tap", str(tombol[0][0]), str(tombol[0][1]))

        selesai, catatan = False, []
        for _ in range(25):
            time.sleep(2)
            sekarang = teks()
            catatan = [t for t in sekarang if "ubin" in t or "Tersimpan" in t or "Gagal" in t]
            if any("ada di perangkat" in t or "Gagal menyimpan" in t for t in sekarang):
                selesai = True
                break
        sesudah = jumlah_ubin()
        check("unduhan selesai dengan status di layar", selesai, str(catatan[:3]))
        check(
            "ubin benar-benar masuk cache perangkat",
            sesudah - sebelum >= 20,
            f"cache {sebelum} -> {sesudah} ubin",
        )
        check(
            "area ditandai Tersimpan dan menyebut jumlah ubin",
            any("Tersimpan" in t for t in catatan) and any("ada di perangkat" in t for t in catatan),
            str(catatan[:3]),
        )

        # ------------------------------------------------------------- 3. bertahan setelah ditutup
        buka()
        layar = teks()
        check(
            "status Tersimpan bertahan setelah aplikasi dibuka lagi",
            any("ada di perangkat" in t for t in layar),
            str([t for t in layar if "ubin" in t][:2]),
        )

        # --------------------------------------------------- 4. tanpa jaringan tidak mengaku tersimpan
        # Proxy global tidak cukup: ProxySelector Android menyimpan pilihan proxy per jaringan,
        # jadi aplikasi yang sudah jalan masih memakai jaringan langsung. Wifi/data dimatikan
        # supaya benar-benar tidak ada koneksi, dan cache ubin dibersihkan supaya tidak dilayani
        # dari berkas yang sudah ada.
        sh("shell", "svc", "wifi", "disable")
        sh("shell", "svc", "data", "disable")
        sh("shell", "run-as", "com.example.arahin", "rm", "-rf", "cache/image_cache")
        time.sleep(3)
        buka()
        xml = dump()
        tombol = tombol_unduh(xml)
        check("masih ada area yang bisa diunduh saat menguji kegagalan", bool(tombol), str(tombol[:2]))
        if tombol:
            sh("shell", "input", "tap", str(tombol[0][0]), str(tombol[0][1]))
            gagal = False
            for _ in range(20):
                time.sleep(2)
                layar = teks()
                if any("Gagal menyimpan" in t for t in layar):
                    gagal = True
                    break
                if any("ada di perangkat" in t for t in layar):
                    break
            check("tanpa jaringan penyimpanan dinyatakan gagal, bukan Tersimpan", gagal,
                  str([t for t in teks() if "Gagal" in t or "ubin" in t][:2]))

        potret()
    finally:
        sh("shell", "settings", "put", "global", "http_proxy", ":0")
        sh("shell", "svc", "wifi", "enable")
        sh("shell", "svc", "data", "enable")

    lulus = sum(1 for c in checks if c)
    print(f"\n{lulus}/{len(checks)} checks passed")
    return 0 if lulus == len(checks) else 1


if __name__ == "__main__":
    sys.exit(main())