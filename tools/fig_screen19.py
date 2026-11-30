#!/usr/bin/env python3
"""Add screen 19 (Prediksi Bahan Bakar) to the FigCraft board, matching the app.

The board stopped at 18C, so the fuel screen — the one the demo leans on — had no design at all. Screen 15
(Profile) is duplicated for its background and bottom dock, everything else is built from the board's own
style vocabulary (glass card: #FFFFFF 65%, radius 22, white hairline, frost; title Plus Jakarta Sans Bold
17; section label 12 SemiBold #737A73 with 4% tracking).

    python3 tools/fig_screen19.py            # build (idempotent: replaces an existing screen 19)
    python3 tools/fig_screen19.py --check    # only print what is on the board
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fc  # noqa: E402

DOC = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "arahin-glass-prototype.figcraft")
INK, INK2, GREEN, TERRA, TRACK = "#202420", "#737A73", "#3F6B4F", "#B86F52", "#E7E3D8"
FONT = "Plus Jakarta Sans"
CARD = {"fill": "#FFFFFF", "opacity": None}  # opacity comes through fills below


def card_props():
    return {
        "fills": [{"type": "solid", "color": "#FFFFFF", "opacity": 0.65}],
        "strokes": [{"type": "solid", "color": "#FFFFFF", "opacity": 0.78}],
        "strokeWeight": 1,
        "cornerRadius": 22,
        "effects": [{"type": "glass", "frost": 30, "refraction": 1, "lightIntensity": 58,
                     "depth": 6, "dispersion": 0.5, "lightAngle": -45, "splay": 0}],
    }


def text(f, parent, name, s, x, y, w, size, color=INK, style="Regular", align="left",
         spacing=None, line=None):
    props = {"fontFamily": FONT, "fontStyle": style, "fontSize": size, "textAlign": align,
             "fill": color}
    if spacing:
        props["letterSpacing"] = spacing
    if line:
        props["lineHeight"] = line
    return f.create("text", parent=parent, name=name, props=props, x=x, y=y, width=w,
                    height=round(size * 1.4, 1), text=s)


def badge(f, parent, label, x, y, w=44, h=18):
    fid = f.create("frame", parent=parent, name="badge-" + label, x=x, y=y, width=w, height=h,
                   props={"fill": "#E8F0E6", "cornerRadius": 9})
    text(f, fid, label, label, 0, 3, w, 9, GREEN, "SemiBold", "center")
    return fid


def main():
    f = fc.FC()
    f.open(DOC)
    doc = f.inspect(depth=2)
    page = [p for p in doc["pages"] if "Daylight" in (p.get("name") or "")][0]
    screens = [c for c in page["children"] if not (c.get("name") or "").startswith("label-")]
    if "--check" in sys.argv:
        for s in screens:
            print(s["id"], s.get("name"), s["absoluteBounds"]["x"])
        f.close()
        return

    # An earlier run may already have built it: replace, do not duplicate.
    old = [s for s in screens if (s.get("name") or "").startswith("19")]
    if old:
        f.command("edit.delete", ids=[s["id"] for s in old])
        screens = [s for s in screens if s not in old]

    pitch = 470
    target_x = max(s["absoluteBounds"]["x"] for s in screens) + pitch
    src = next(s for s in screens if (s.get("name") or "").startswith("15"))
    dup = f.command("edit.duplicate", ids=[src["id"]], dx=target_x - src["absoluteBounds"]["x"], dy=0,
                    map=True)
    new_id = dup["map"][str(src["id"])] if isinstance(dup.get("map"), dict) else None
    if new_id is None:  # map keys may be ints
        new_id = dup["map"][src["id"]]
    f.set([new_id], {"name": "19 Prediksi Bahan Bakar"})
    print("layar 19:", new_id, "pada x", target_x)

    # keep only the background and the dock
    node = f.node(new_id)
    keep = {"bottom-dock"}
    drop = [k["id"] for k in (node.get("children") or []) if (k.get("name") or "") not in keep]
    if drop:
        f.command("edit.delete", ids=drop)

    # back button, copied from screen 17 so it matches the other sub-screens
    back = None
    for s in screens:
        if (s.get("name") or "").startswith("17"):
            for k in (f.node(s["id"]).get("children") or []):
                if (k.get("name") or "") == "btn-back":
                    back = k["id"]
    if back:
        d = f.command("edit.duplicate", ids=[back], dx=20, dy=52, map=True)
        nb = d["map"][str(back)] if isinstance(d.get("map"), dict) else d["map"][back]
        f.command("node.reparent", ids=[nb], parent=new_id, index=0)
        f.set([nb], {"x": 20, "y": 52})

    text(f, new_id, "Prediksi Bahan Bakar", "Prediksi Bahan Bakar", 68, 58, 300, 17, INK, "Bold",
         spacing="-4%")
    text(f, new_id, "Kasus", "Kasus: Rita Supermall · Arasta Cafe · Mie Gacoan", 20, 92, 350, 10.5, INK2)

    # ---- kartu kendaraan + tangki
    card = f.create("frame", parent=new_id, name="card-vehicle", x=20, y=112, width=350, height=124,
                    props=card_props())
    text(f, card, "Honda Vario 125", "Honda Vario 125", 16, 14, 250, 13, INK, "SemiBold")
    text(f, card, "tangki", "Tangki 5,5 L · estimasi 45 km/L", 16, 34, 300, 10, INK2)
    text(f, card, "E", "E", 14, 56, 12, 9, INK2, "SemiBold")
    text(f, card, "F", "F", 316, 56, 12, 9, INK2, "SemiBold", "right")
    f.create("rectangle", parent=card, name="track", x=30, y=60, width=290, height=8,
             props={"fill": TRACK, "cornerRadius": 4})
    f.create("rectangle", parent=card, name="level", x=30, y=60, width=174, height=8,
             props={"fill": GREEN, "cornerRadius": 4})
    text(f, card, "Sisa", "Sisa ≈ 2,8 L", 16, 78, 160, 11.5, INK, "Bold")
    text(f, card, "reach", "bisa ± 124 km", 16, 78, 318, 11, GREEN, "SemiBold", "right")
    text(f, card, "note", "Sesuaikan dengan indikator bensin di motormu.", 16, 100, 318, 9, INK2)

    # ---- catat pengisian
    text(f, new_id, "jarak-pusat", "Jarak dari pusat Purwokerto", 20, 250, 240, 10.5, INK, "SemiBold")
    chip = f.create("frame", parent=new_id, name="chip-lokasi", x=270, y=246, width=100, height=26,
                    props={"fill": "#FFFFFF", "opacity": 0, "strokes": [{"type": "solid", "color": GREEN,
                            "opacity": 0.5}], "strokeWeight": 1, "cornerRadius": 13})
    text(f, chip, "Gunakan lokasi", "Gunakan lokasi", 0, 6, 100, 9, GREEN, "SemiBold", "center")
    card2 = f.create("frame", parent=new_id, name="card-catat", x=20, y=276, width=350, height=86,
                     props=card_props())
    text(f, card2, "Catat pengisian bensin", "Catat pengisian bensin", 16, 12, 300, 12, INK, "SemiBold")
    text(f, card2, "isi", "Isi liter yang masuk dan jarak sejak pengisian sebelumnya. Setelah satu "
         "isian, angka di atas memakai konsumsi terukur.", 16, 32, 318, 9, INK2, line="135%")
    text(f, card2, "akun", "Masuk ke akun supaya catatan isi bensin tersimpan.", 16, 66, 318, 9, TERRA,
         "SemiBold")

    # ---- perbandingan jarak
    text(f, new_id, "PERBANDINGAN JARAK", "PERBANDINGAN JARAK", 20, 374, 300, 11, INK2, "SemiBold",
         spacing="6%")
    text(f, new_id, "jarak-rute", "Jarak: rute jalan", 20, 394, 200, 9, INK2)
    text(f, new_id, "ubah-tujuan", "Ubah tujuan", 270, 394, 100, 9.5, GREEN, "SemiBold", "right")

    stops = [("Rita Supermall", "Jalan Jenderal Sudirman No. 296, Sokanegara", "1,7 km sekali jalan",
              "perlu 0,0 L · PP 3,4 km"),
             ("Arasta Cafe", "Ruko Widodo, Jalan Overste Isdiman, Jatiwinangun", "1,6 km sekali jalan",
              "perlu 0,0 L · PP 3,2 km"),
             ("Mie Gacoan", "Jalan DR. Soeparno No. 43–57, Arcawinangun", "3,9 km sekali jalan",
              "perlu 0,1 L · PP 7,9 km")]
    y = 404
    for name, addr, once, need in stops:
        c = f.create("frame", parent=new_id, name="stop-" + name, x=20, y=y, width=350, height=84,
                     props=card_props())
        text(f, c, name, name, 16, 12, 230, 12, INK, "SemiBold")
        badge(f, c, "Aman", 290, 10)
        text(f, c, "alamat", addr, 16, 32, 300, 9, INK2)
        text(f, c, "sekali", once, 16, 52, 160, 10, INK)
        text(f, c, "perlu", need, 16, 52, 318, 10, INK2, align="right")
        text(f, c, "ket", "Sisa bensin masih di atas kebutuhan", 16, 70, 300, 8.5, INK2)
        y += 84

    # ---- rute rangkaian
    chain = f.create("frame", parent=new_id, name="card-chain", x=20, y=y + 2, width=350, height=52,
                     props=card_props())
    text(f, chain, "Rute rangkaian", "Rute rangkaian (pergi–pulang)", 16, 10, 300, 11, INK, "SemiBold")
    text(f, chain, "rute", "Awal → Rita Supermall → Arasta Cafe → Mie Gacoan → Awal",
         16, 24, 310, 8, INK2)
    text(f, chain, "km", "11 km", 16, 36, 60, 11, INK, "Bold")
    text(f, chain, "liter", "perlu 0,2 L", 68, 38, 90, 9, INK2)
    badge(f, chain, "Aman", 290, 30)

    # ---- label papan di atas layar (salinan label-18C, lalu ubah teksnya)
    label_src = next(c for c in page["children"] if (c.get("name") or "") == "label-18C")
    d = f.command("edit.duplicate", ids=[label_src["id"]],
                  dx=target_x - label_src["absoluteBounds"]["x"], dy=0, map=True)
    new_label = d["map"][str(label_src["id"])] if isinstance(d.get("map"), dict) else d["map"][label_src["id"]]
    f.set([new_label], {"name": "label-19"})
    stack, lab_text = [f.node(new_label)], None
    while stack and lab_text is None:
        n = stack.pop()
        if n.get("type") == "TEXT":
            lab_text = n
        stack.extend(n.get("children") or [])
    if lab_text:
        f.set([lab_text["id"]], {"text": "19  Prediksi Bahan Bakar"})
        print("label:", lab_text.get("characters"), "->", "19  Prediksi Bahan Bakar")

    print(f.save())
    f.close()


if __name__ == "__main__":
    main()