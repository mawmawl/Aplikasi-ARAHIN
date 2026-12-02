#!/usr/bin/env python3
"""Inventaris semua kontrol yang bisa diketuk di setiap layar.

Untuk tiap layar: buka lewat `am start --es screen <tag>`, buang pohon aksesibilitas, lalu catat
setiap node clickable beserta labelnya (teks atau content-desc). Node clickable tanpa label adalah
tombol yang tidak bisa dikenali pengguna maupun penguji — itu yang dilaporkan sebagai temuan.

    python3 tools/button_audit.py                 # semua layar
    python3 tools/button_audit.py 04 19           # layar tertentu
"""
import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
PKG = "com.example.arahin"
ALL_SCREENS = [
    "01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
    "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19",
]
# Tombol yang sengaja tidak ditekan saat uji otomatis: menghapus/mengakhiri/menulis data.
DESTRUKTIF = re.compile(
    r"hapus|keluar|logout|reset|akhiri|terbitkan|beli|bayar|batal|nonaktif|putus|simpan|matikan",
    re.IGNORECASE,
)


def adb(*args, **kw):
    return subprocess.run([ADB, "-s", DEVICE, *args], capture_output=True, text=True, **kw).stdout


def buka(tag="04"):
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity", "--es", "screen", tag)
    time.sleep(5)


def pohon():
    adb("shell", "uiautomator", "dump", "/sdcard/audit.xml")
    return adb("shell", "cat", "/sdcard/audit.xml")


def _label(node):
    """Label sebuah node: teks atau content-desc miliknya sendiri."""
    return (node.get("text") or "").strip() or (node.get("content-desc") or "").strip()


def _label_dalam(node):
    """Label gabungan node + seluruh turunannya.

    Compose menaruh teks tombol sebagai node anak (bukan atribut pada node yang bisa diketuk), jadi
    membaca atribut node saja akan salah menyimpulkan bahwa tombolnya tidak berlabel.
    """
    teks = [_label(node)]
    for anak in node.iter():
        if anak is not node:
            teks.append(_label(anak))
    return " · ".join(t for t in dict.fromkeys(teks) if t)


def kontrol(xml):
    """[(label, x1, y1, x2, y2)] untuk setiap node clickable yang terlihat."""
    out = []
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return out
    for node in root.iter("node"):
        if node.get("clickable") != "true":
            continue
        b = node.get("bounds") or ""
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if not m:
            continue
        x1, y1, x2, y2 = (int(g) for g in m.groups())
        if x2 - x1 < 8 or y2 - y1 < 8:
            continue
        out.append((_label_dalam(node), x1, y1, x2, y2))
    return out


def jumlah_crash():
    out = adb("shell", "logcat", "-d", "-b", "crash")
    return out.count("FATAL EXCEPTION")


def uji_tap(tag, kontrol_item, maks=6):
    """Ketuk sebagian kontrol dan catat hasilnya: aplikasi masih hidup, tidak ada crash, layar berubah?"""
    mulai = jumlah_crash()
    hasil = []
    for label, x1, y1, x2, y2 in [k for k in kontrol_item if k[0]][:maks]:
        if DESTRUKTIF.search(label):
            hasil.append({"label": label, "hasil": "dilewati (aksi tulis/hapus)"})
            continue
        buka(tag)
        xml_awal = pohon()
        teks_awal = " ".join(sorted(set(re.findall(r'text="([^"]{2,40})"', xml_awal))))
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(2.5)
        hidup = adb("shell", "pidof", PKG).strip() != ""
        xml_akhir = pohon()
        teks_akhir = " ".join(sorted(set(re.findall(r'text="([^"]{2,40})"', xml_akhir))))
        crash = jumlah_crash() - mulai
        hasil.append({
            "label": label,
            "hidup": hidup,
            "crash_baru": crash,
            "layar_berubah": teks_awal != teks_akhir,
        })
        print(f"   {label[:44]:44s} hidup={hidup} crash={crash} berubah={teks_awal != teks_akhir}")
    return hasil


def main():
    tap = "--tap" in sys.argv
    screens = [a for a in sys.argv[1:] if not a.startswith("--")] or ALL_SCREENS
    hasil = {}
    for tag in screens:
        buka(tag)
        xml = pohon()
        item = kontrol(xml)
        label = [i[0] for i in item]
        tanpa_label = sum(1 for l in label if not l)
        hasil[tag] = {
            "jumlah": len(item),
            "tanpa_label": tanpa_label,
            "label": sorted({l for l in label if l}),
            # posisi kontrol tanpa label, supaya bisa ditelusuri ke kode layarnya
            "tanpa_label_bounds": [
                [x1, y1, x2, y2] for l, x1, y1, x2, y2 in item if not l
            ],
        }
        print(f"{tag:4s} {len(item):2d} kontrol · tanpa label {tanpa_label:2d} · {', '.join(sorted({l for l in label if l}))[:96]}")
        if tap:
            hasil[tag]["tap"] = uji_tap(tag, item)
    print("\n=== kontrol tanpa label (tidak bisa dikenali) ===")
    ada = False
    for tag, data in hasil.items():
        if data["tanpa_label"]:
            ada = True
            print(f"  {tag}: {data['tanpa_label']} dari {data['jumlah']} kontrol")
    if not ada:
        print("  tidak ada — semua kontrol punya label")
    os.makedirs("/Users/rdws./Desktop/ARAHIN/build", exist_ok=True)
    path = "/Users/rdws./Desktop/ARAHIN/build/button_inventory.json"
    with open(path, "w") as f:
        json.dump(hasil, f, indent=1, ensure_ascii=False)
    print("\ntersimpan:", path)


if __name__ == "__main__":
    main()