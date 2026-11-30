#!/usr/bin/env python3
"""Copy the app's on-screen strings into the FigCraft board, matched by position.

The board was drawn in English before the app was translated, so the two disagreed on every screen. Text
is matched by normalised position (design 390x844, app screenshots 1080x2400) with a one-to-one greedy
assignment: nearest pair first, then both sides are consumed. A plain per-node nearest lookup let three
different design nodes claim the same app string ("ARAHIN" became "Rencanakan perjalananmu...").

    python3 tools/figcopy.py            # dry run: print the proposed mapping
    python3 tools/figcopy.py --apply    # write the strings into the .figcraft file and save
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fc  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOC = os.path.join(ROOT, "arahin-glass-prototype.figcraft")
APP_TEXTS = os.path.join(ROOT, "build", "app_texts.json")
# Device chrome the app deliberately does not draw: Android renders the real status bar, and the user
# asked for no fake battery/network row and no home-indicator line in the app.
CHROME_NAMES = {"time", "signal", "battery", "battery-level", "home-indicator"}
MAX_DIST = 0.11


def text_nodes(screen):
    """Every TEXT node of a screen, with its centre normalised to the screen's own box."""
    b = screen["absoluteBounds"]
    w, h = b["width"] or 1, b["height"] or 1
    out, stack = [], list(screen.get("children") or [])
    while stack:
        n = stack.pop()
        stack.extend(n.get("children") or [])
        if n.get("type") != "TEXT":
            continue
        nb = n["absoluteBounds"]
        out.append({
            "id": n["id"], "name": (n.get("name") or "").strip(),
            "text": (n.get("characters") or "").strip(),
            "cx": (nb["x"] - b["x"] + nb["width"] / 2) / w,
            "cy": (nb["y"] - b["y"] + nb["height"] / 2) / h,
        })
    return out


def app_points(tag, app):
    return [{"text": t, "cx": (x1 + x2) / 2 / 1080.0, "cy": (y1 + y2) / 2 / 2400.0}
            for t, x1, y1, x2, y2 in (app.get(tag) or [])]


def match(nodes, pts):
    """One-to-one greedy: nearest pair first. Returns (pairs, unmatched design nodes)."""
    nodes = [n for n in nodes
             if n["name"].lower() not in CHROME_NAMES and not re.fullmatch(r"\d{1,2}:\d{2}", n["text"])]
    cand = []
    for i, n in enumerate(nodes):
        for j, p in enumerate(pts):
            d = ((p["cx"] - n["cx"]) ** 2 + (p["cy"] - n["cy"]) ** 2) ** 0.5
            if d <= MAX_DIST:
                cand.append((d, i, j))
    cand.sort()
    used_n, used_p, pairs = set(), set(), []
    for d, i, j in cand:
        if i in used_n or j in used_p:
            continue
        used_n.add(i); used_p.add(j)
        pairs.append((nodes[i], pts[j], round(d, 3)))
    unmatched = [n for i, n in enumerate(nodes) if i not in used_n]
    return pairs, unmatched


def main():
    apply = "--apply" in sys.argv
    app = json.load(open(APP_TEXTS))
    f = fc.FC()
    f.open(DOC)
    doc = f.inspect(depth=10)
    todo = []
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            name = screen.get("name") or ""
            tag = name.split()[0] if name else ""
            if not re.match(r"^\d", name) or tag not in app:
                continue
            pairs, unmatched = match(text_nodes(screen), app_points(tag, app))
            changes = [(n, p["text"], d) for n, p, d in pairs if p["text"] != n["text"]]
            todo.append((screen["id"], name, changes, unmatched))
    total = sum(len(c) for _, _, c, _ in todo)
    print(f"{len(todo)} layar · {total} teks akan diganti\n")
    for sid, name, changes, unmatched in todo:
        print(f"## {name}  ({len(changes)} ganti, {len(unmatched)} tak cocok)")
        for n, new, d in changes:
            print(f"   {n['name'][:26]:26s} {n['text'][:32]!r:34s} -> {new[:46]!r}  d={d}")
        for n in unmatched:
            print(f"   ?? {n['name'][:26]:26s} {n['text'][:32]!r:34s} (tidak ada pasangan di app)")
    if apply:
        written = 0
        for sid, name, changes, _ in todo:
            for n, new, _d in changes:
                f.set([n["id"]], {"text": new})
                written += 1
        print(f"\n{written} teks ditulis; menyimpan…")
        print(f.save())
        strip_chrome(f, doc)
    f.close()
    print("\n(selesai)")


def strip_chrome(f, doc):
    """Delete the drawn status bar and home indicator: the app leaves those to Android."""
    gone = 0
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            name = screen.get("name") or ""
            if not re.match(r"^\d", name):
                continue
            stack, ids = list(screen.get("children") or []), []
            while stack:
                n = stack.pop()
                stack.extend(n.get("children") or [])
                if (n.get("name") or "").strip().lower() in CHROME_NAMES:
                    ids.append(n["id"])
            if ids:
                f.delete(ids)
                gone += len(ids)
    print(f"chrome palsu dihapus: {gone} node")


if __name__ == "__main__":
    main()