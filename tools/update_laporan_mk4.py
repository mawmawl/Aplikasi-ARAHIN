#!/usr/bin/env python3
"""Refresh Laporan PSAS MK4: put the current FigCraft design next to every implementation shot.

The template's screenshot blocks are three-row tables (header `Desain | Implementasi`, the picture row,
a `Keterangan:` row). E.1–E.8 already had the app screenshot but the design cell still held a sentence
saying "the design lives in the .figcraft file" — it now carries the actual FigCraft render. E.9.1–E.9.12
had a single app screenshot each; they become the same Desain/Implementasi block.

    python3 tools/update_laporan_mk4.py --check    # what would change
    python3 tools/update_laporan_mk4.py            # write Laporan_PSAS_XI_MK4_ARAHIN.docx (backup kept)
"""
import os
import shutil
import sys

from docx import Document
from docx.enum.table import WD_ALIGN_VERTICAL
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Cm, Pt
from docx.table import Table
from docx.text.paragraph import Paragraph

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOC = os.path.join(ROOT, "Laporan_PSAS_XI_MK4_ARAHIN.docx")
FC = os.path.join(ROOT, "build", "figcraft")
APP = os.path.join(ROOT, "build", "shots", "daylight")
BLIP = "{http://schemas.openxmlformats.org/drawingml/2006/main}blip"

# slot heading -> (design screen tag, app screen tag, design name)
SLOTS = {
    "E.1 Splash Screen": ("01", "01", "01 Layar Awal"),
    "E.2 Login": ("03", "03", "03 Masuk"),
    "E.3 Register": ("03b", "03_register", "03b Register"),
    "E.4 Home / Dashboard": ("04", "04", "04 Beranda"),
    "E.5 Tampilan Daftar Data": ("05", "05", "05 Jelajah"),
    "E.6 Form Tambah Data": ("11", "11", "11 Rencana Perjalanan"),
    "E.7 Form Ubah Data": ("15", "15", "15 Profil"),
    "E.8 Detail Data / Konfirmasi Hapus": ("07", "07", "07 Detail Tujuan"),
}
EXTRA = {
    "E.9.1": ("02A", "02A", "02A Perkenalan 1 · Rencanakan"),
    "E.9.2": ("02B", "02B", "02B Perkenalan 2 · Temukan"),
    "E.9.3": ("07", "07", "07 Detail Tujuan"),
    "E.9.4": ("09", "09", "09 Navigasi"),
    "E.9.5": ("09", "09", "09 Navigasi (akhiri)"),
    "E.9.6": ("11", "11", "11 Rencana Perjalanan"),
    "E.9.7": ("12", "12", "12 Peta"),
    "E.9.8": ("13", "13", "13 Peta Offline"),
    "E.9.9": ("14", "14", "14 Favorit"),
    "E.9.10": ("16", "16", "16 Riwayat Perjalanan"),
    "E.9.11": ("18A", "18A", "18A Keadaan Offline"),
    "E.9.12": ("19", "19", "19 Prediksi Bahan Bakar"),
}
CAPTION_WIDTH = Cm(6.0)


def body_items(d):
    for child in d.element.body.iterchildren():
        tag = child.tag.split("}")[-1]
        if tag == "p":
            yield "p", Paragraph(child, d)
        elif tag == "tbl":
            yield "tbl", Table(child, d)


def fill_cell(cell, image, label, caption=None, design=True):
    """One picture + its label inside a table cell (label above the image, small and centred)."""
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    first = cell.paragraphs[0]
    first.text = ""
    # cell.text = "" leaves the paragraph: write the label, then the picture on the next paragraph
    run = first.add_run(label)
    run.font.size = Pt(8)
    run.italic = True
    first.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p = cell.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(image, width=CAPTION_WIDTH)


def main():
    check = "--check" in sys.argv
    d = Document(DOC)
    items = list(body_items(d))

    # 1. wording: the design tool is FigCraft, not Figma
    fixed = 0
    for kind, obj in items:
        if kind != "p":
            continue
        if "Figma" in obj.text:
            for run in obj.runs:
                if "Figma" in run.text:
                    run.text = run.text.replace("Figma", "FigCraft")
                    fixed += 1
    for t in d.tables:
        for row in t.rows:
            for cell in row.cells:
                for p in cell.paragraphs:
                    if "Figma" in p.text:
                        for run in p.runs:
                            if "Figma" in run.text:
                                run.text = run.text.replace("Figma", "FigCraft")
                                fixed += 1
    print(f"kata 'Figma' -> 'FigCraft': {fixed}")

    # 2. headers of the screenshot blocks
    for t in d.tables:
        if len(t.columns) >= 2 and t.rows and "Desain" in t.rows[0].cells[0].text:
            t.rows[0].cells[0].text = "Desain (FigCraft)"
            t.rows[0].cells[1].text = "Implementasi (aplikasi Android)"

    # 3. E.1–E.8: put the FigCraft render in the design cell
    head = None
    for kind, obj in items:
        if kind == "p" and obj.style.name.startswith("Heading"):
            head = obj.text.strip()
        elif kind == "tbl" and head in SLOTS and len(obj.columns) == 2 and len(obj.rows) == 3:
            tag, app_tag, label = SLOTS[head]
            design = os.path.join(FC, f"fc_{tag}.png")
            if not os.path.exists(design):
                print(f"  !! gambar desain tidak ada: {design}")
                continue
            print(f"  {head}: desain={label} -> sel kiri")
            if not check:
                # baris 1 kolom 0: gambar desain (label + tangkapan)
                cell = obj.rows[1].cells[0]
                cell.text = ""
                fill_cell(cell, design, label)
            head = None

    # 4. E.9.x: one app screenshot paragraph -> full Desain/Implementasi block
    targets = []
    for i, (kind, obj) in enumerate(items):
        if kind != "p":
            continue
        has_img = bool(obj._p.findall(".//" + BLIP))
        prev = items[i - 1][1] if i else None
        caption = None
        if has_img and i + 1 < len(items) and items[i + 1][0] == "p":
            nxt = items[i + 1][1]
            if nxt.text.strip().startswith("E.9."):
                caption = nxt.text.strip()
        if caption:
            key = caption.split()[0]
            # lewati kalau blok desain+implementasi sudah ada tepat sebelum keterangan
            before = items[i - 1][1] if i else None
            already = before is not None and getattr(before, "_tbl", None) is not None
            if key in EXTRA and not already:
                targets.append((obj, caption, key))
    print(f"blok E.9 ditemukan: {len(targets)}")

    for para, caption, key in targets:
        tag, app_tag, label = EXTRA[key]
        design = os.path.join(FC, f"fc_{tag}.png")
        shot = os.path.join(APP, f"{app_tag}.png")
        if not (os.path.exists(design) and os.path.exists(shot)):
            print(f"  !! berkas hilang untuk {key}: {design} / {shot}")
            continue
        print(f"  {key}: tabel baru (desain + implementasi)")
        if check:
            continue
        # tabel baru sebelum caption, lalu paragraf gambar lama dibuang
        anchor = para._p
        table = d.add_table(rows=3, cols=2)
        try:
            table.style = d.styles["Table Grid"]
        except KeyError:
            pass
        table.rows[0].cells[0].text = "Desain (FigCraft)"
        table.rows[0].cells[1].text = "Implementasi (aplikasi Android)"
        for cell in table.rows[0].cells:
            for p in cell.paragraphs:
                for run in p.runs:
                    run.bold = True
        fill_cell(table.rows[1].cells[0], design, label)
        fill_cell(table.rows[1].cells[1], shot, f"Aplikasi · {label}", design=False)
        merged = table.rows[2].cells[0].merge(table.rows[2].cells[1])
        merged.text = "Keterangan: " + caption.split("—", 1)[-1].strip() if "—" in caption else "Keterangan: " + caption
        for col in range(2):
            table.columns[col].width = Cm(7.6)
        anchor.addprevious(table._tbl)
        # buang paragraf gambar lama (paragrafnya sendiri — setelah tabel disisipkan, tetangga sebelumnya
        # adalah tabel baru, bukan gambar)
        parent = para._p.getparent()
        if para._p.findall(".//" + BLIP):
            parent.remove(para._p)

    if check:
        print("(mode periksa: tidak ada yang ditulis)")
        return
    shutil.copyfile(DOC, DOC.replace(".docx", "_backup.docx"))
    d.save(DOC)
    print("tersimpan:", DOC)


if __name__ == "__main__":
    main()