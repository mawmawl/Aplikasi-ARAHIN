#!/usr/bin/env python3
"""Bring every card's inner spacing to board standard: padding 12 top/bottom, 16 left/right, 6 between rows.

The board was hand-placed, so cards carry whatever y values were typed: text hanging 220px below its card,
a label flush against the bottom edge, one card 14/16 and the neighbour 16/16. This script measures the ink
inside each card (all descendant text/icon boxes), then re-flows the card:

  1. rows are clustered by y (side-by-side labels stay one row),
  2. the first row is pinned to the top padding, each next row 6px below the previous,
  3. the card grows/shrinks to `pad + rows + gaps + pad`,
  4. sibling cards are re-stacked below it with their original gap so nothing else moves.

    python3 tools/fig_rhythm.py            # dry run
    python3 tools/fig_rhythm.py --apply    # write to the file and save
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fc  # noqa: E402

PAD_TOP, PAD_BOTTOM, PAD_X, ROW_GAP = 12.0, 12.0, 16.0, 6.0
MIN_W, MIN_H = 140.0, 44.0
# Buttons and chips centre their one label: re-flowing them would break the centring.
# List/grid containers keep heights that their peers must match (a settings list, the bento grid), so they
# are left alone; buttons/chips centre a single label and would break if re-flowed.
SKIP = ("btn", "chip", "badge", "button", "dock", "tab-", "pill", "handle", "fab", "avatar",
        "group-", "bento-")
DOC = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "arahin-glass-prototype.figcraft")


def box(n):
    b = n["absoluteBounds"]
    return [b["x"], b["y"], b["width"], b["height"]]


def ink(nodes):
    xs1 = min(b[0] for b in nodes)
    ys1 = min(b[1] for b in nodes)
    xs2 = max(b[0] + b[2] for b in nodes)
    ys2 = max(b[1] + b[3] for b in nodes)
    return [xs1, ys1, xs2 - xs1, ys2 - ys1]


def descendants(n, out=None):
    out = out if out is not None else []
    for k in n.get("children") or []:
        if k.get("type") in ("TEXT", "VECTOR", "ELLIPSE", "RECTANGLE") or not (k.get("children")):
            out.append(k)
        descendants(k, out)
    return out


def plan_card(node, name):
    b = box(node)
    if b[2] < MIN_W or b[3] < MIN_H or b[2] > 380 or any(s in name.lower() for s in SKIP):
        return None
    kids = [k for k in (node.get("children") or [])]
    if len(kids) < 2:
        return None
    # A container (hero, sheet, screen) owns the layout and must not be re-flowed as if its children were
    # text rows — an early version shrank the 844px screen frame to 120px. Cards are recognised by name,
    # and a nested frame inside them (a map thumbnail) counts as one row, not as a container to skip.
    if not any(k in name.lower() for k in ("card", "poi", "res-", "stop", "item", "trip", "area",
                                          "detail", "summary", "origin-dest", "about", "metrics",
                                          "search")):
        return None
    if len([k for k in descendants(node) if k.get("type") == "TEXT"]) < 2:
        return None
    # Media cards (dial, gauge arc, map thumbnail) are laid out around a big graphic; re-flowing the text
    # rows would tear the graphic away from its labels.
    for k in descendants(node):
        if k.get("type") in ("VECTOR", "ELLIPSE", "RECTANGLE"):
            kb = box(k)
            if kb[2] >= 60 and kb[3] >= 60:
                return None
    leaves = [k for k in descendants(node) if k.get("type") == "TEXT"]
    if not leaves:
        return None
    # rows of TEXT leaves (icons ride along with their row)
    bands = []
    for k in sorted(kids, key=lambda k: box(k)[1]):
        kb = box(k)
        if bands and abs(kb[1] - bands[-1][-1][0]) <= 6:
            bands[-1].append((kb[1], k))
        else:
            bands.append([(kb[1], k)])
    return {"id": node["id"], "name": name, "box": b, "bands": bands}


def main():
    apply = "--apply" in sys.argv
    # Always drive the OPEN app: a headless save while the app holds an older copy gets overwritten the
    # moment the app saves, silently undoing every fix here.
    f = fc.FC(attach="7979") if "--file" not in sys.argv else fc.FC()
    f.open(DOC)
    doc = f.inspect(depth=14)
    planned = 0
    changed = {}
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            if not (screen.get("name") or "")[:2].rstrip("ABC").isdigit():
                continue
            stack = [screen]
            cards = []
            while stack:
                n = stack.pop()
                stack.extend(n.get("children") or [])
                p = plan_card(n, (n.get("name") or ""))
                if p:
                    cards.append(p)
            # Cards of the same kind must end up the same height (three stop cards, four result rows).
            def stem(name):
                return name.split("-")[0].split()[0]

            # Only repeated cards (three stops, three results) must share one height; card-chain vs
            # card-vehicle are different cards that merely share the "card-" prefix.
            PEER = {"stop", "trip", "res", "area", "poi", "item"}
            peer_h = {}
            for card in cards:
                if stem(card["name"]) not in PEER:
                    continue
                rh = [max(box(k)[3] for _y, k in band) for band in card["bands"]]
                if min(rh) < 4:
                    continue
                need = PAD_TOP + sum(rh) + ROW_GAP * (len(rh) - 1) + PAD_BOTTOM
                peer_h[stem(card["name"])] = max(peer_h.get(stem(card["name"]), 0), need)

            for card in cards:
                b = card["box"]
                bands = card["bands"]
                row_h = [max(box(k)[3] for _y, k in band) for band in bands]
                if min(row_h) < 4:
                    continue
                need = peer_h.get(stem(card["name"]),
                                  PAD_TOP + sum(row_h) + ROW_GAP * (len(bands) - 1) + PAD_BOTTOM) \
                    if stem(card["name"]) in PEER else \
                    PAD_TOP + sum(row_h) + ROW_GAP * (len(bands) - 1) + PAD_BOTTOM
                cur_top = min(box(k)[1] for _y, k in bands[0]) - b[1]
                cur_bottom = (b[1] + b[3]) - max(box(k)[1] + box(k)[3] for _y, k in bands[-1])
                if abs(need - b[3]) < 2 and abs(cur_top - PAD_TOP) < 2 and abs(cur_bottom - PAD_BOTTOM) < 2:
                    continue
                print(f"{card['name'][:24]:24s} h {b[3]:5.1f}->{need:5.1f}  pad atas {cur_top:4.1f}->{PAD_TOP:.0f}"
                      f"  bawah {cur_bottom:5.1f}->{PAD_BOTTOM:.0f}  baris={[round(h,1) for h in row_h]}")
                planned += 1
                if not apply:
                    continue
                # pin the rows: each child of a band moves to the same row baseline
                cursor = b[1] + PAD_TOP
                for band, h in zip(bands, row_h):
                    delta = cursor - min(box(k)[1] for _y, k in band)
                    for _y, k in band:
                        f.set([k["id"]], {"y": round(k["y"] + delta, 1)})
                    cursor += h + ROW_GAP
                f.set([card["id"]], {"height": round(need, 1)})
                changed[card["id"]] = need - b[3]
    print(f"{planned} kartu {'diperbaiki' if apply else 'akan diperbaiki'}")
    if not apply:
        f.close()
        return

    # A card that grew would land on whatever follows it: cascade the height delta to every sibling that
    # starts below it, top to bottom. (An earlier version re-stacked a whole column with one invented gap,
    # which pulled a section's cards up under its heading.)
    doc2 = f.inspect(depth=14)
    shifted = 0
    for page in doc2.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            if not (screen.get("name") or "")[:2].rstrip("ABC").isdigit():
                continue
            sy = screen["absoluteBounds"]["y"]
            sibs = sorted([k for k in (screen.get("children") or [])], key=lambda k: box(k)[1])
            for changed_id, delta in changed.items():
                if abs(delta) < 0.5:
                    continue
                target = next((k for k in sibs if k["id"] == changed_id), None)
                if target is None:
                    continue
                bottom = box(target)[1] + box(target)[3]
                for k in sibs:
                    if k["id"] == changed_id:
                        continue
                    if box(k)[1] >= bottom - 1:
                        f.set([k["id"]], {"y": round(k.get("y") + delta, 1)})
                        shifted += 1
            # cascade runs top-down so a taller card pushes the next ones in order
    print("sibling digeser:", shifted)
    print(f.save())
    f.close()


if __name__ == "__main__":
    main()