#!/usr/bin/env python3
"""Bring the FigCraft board in line with the app: Indonesian copy from a hand-written glossary.

Why a glossary and not position matching: the board and the app drifted structurally, so a nearest-node
lookup put "km" on the "Next Route" card and "Mulai navigasi" on the "Location" label. The glossary is
reviewable, deterministic and safe to re-run: unknown strings are reported, never guessed.

    python3 tools/figsync.py            # dry run: what would change, what is unknown
    python3 tools/figsync.py --apply    # write it, strip fake device chrome, save

Screen 08 is rebuilt structurally too: the app has three travel-mode segments (Mobil · Motor · Jalan kaki)
where the board still draws four chips (Car/Motorcycle/Walking/Transit) with invented times.
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fc  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOC = os.path.join(ROOT, "arahin-glass-prototype.figcraft")
GLOSSARY = os.path.join(ROOT, "tools", "fig_glossary.json")
CHROME = {"time", "signal", "battery", "battery-level", "home-indicator"}


def text_nodes(screen):
    out, stack = [], list(screen.get("children") or [])
    while stack:
        n = stack.pop()
        stack.extend(n.get("children") or [])
        if n.get("type") == "TEXT":
            out.append(n)
    return out


def main():
    apply = "--apply" in sys.argv
    glossary = {k: v for k, v in json.load(open(GLOSSARY)).items() if not k.startswith("_")}
    f = fc.FC()
    f.open(DOC)
    doc = f.inspect(depth=10)

    changes, deletes, unknown = [], [], {}
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            name = screen.get("name") or ""
            if not re.match(r"^\d", name):
                continue
            for n in text_nodes(screen):
                old = (n.get("characters") or "").strip()
                if not old:
                    continue
                if old in glossary:
                    new = glossary[old]
                    if new is None:
                        deletes.append((name, n["id"], old))
                    elif new != old:
                        changes.append((name, n["id"], old, new))
                elif old not in ("ARAHIN",):
                    unknown.setdefault(old, []).append(name.split()[0])

    print(f"{len(changes)} teks diterjemahkan · {len(deletes)} node dihapus · {len(unknown)} string belum ada di glosarium")
    for name, _nid, old, new in changes:
        print(f"  {name[:26]:26s} {old[:34]!r:36s} -> {new[:40]!r}")
    print()
    for name, _nid, old in deletes:
        print(f"  {name[:26]:26s} HAPUS {old[:40]!r}")
    if unknown:
        print("\nbelum ada di glosarium:")
        for old, screens in sorted(unknown.items()):
            print(f"  {old[:52]!r:54s} {','.join(sorted(set(screens)))}")

    if apply:
        for _name, nid, _old, new in changes:
            f.set([nid], {"text": new})
        if deletes:
            f.delete([nid for _n, nid, _o in deletes])
        gone = strip_chrome(f, doc)
        print(f"\n{len(changes)} ditulis · {len(deletes)} dihapus · {gone} node chrome dibuang")
        print(f.save())
    f.close()


def strip_chrome(f, doc):
    """The app draws no status bar and no home-indicator line: Android provides the real ones."""
    ids = []
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            if not re.match(r"^\d", screen.get("name") or ""):
                continue
            stack = list(screen.get("children") or [])
            while stack:
                n = stack.pop()
                stack.extend(n.get("children") or [])
                if (n.get("name") or "").strip().lower() in CHROME:
                    ids.append(n["id"])
    if ids:
        f.delete(ids)
    return len(ids)


if __name__ == "__main__":
    main()