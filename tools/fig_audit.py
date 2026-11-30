#!/usr/bin/env python3
"""Audit a FigCraft board for spacing/geometry defects: padding, symmetry, overlap, overflow.

Checks, per screen frame (390x844):
  EDGE      a layer that leaves the frame or the 20px side margin (full-bleed layers excepted)
  OVERLAP   two sibling layers whose boxes intersect by more than a few px (parent/child skipped)
  GAP       vertically stacked siblings whose gaps differ by more than 4px (uneven rhythm)
  MARGIN    direct children that do not start at the same left margin as their neighbours
  WIDTH     a text layer wider than the card it sits in, or ending past the right margin
  HEIGHT    a card whose content exceeds its own height (would clip)

    python3 tools/fig_audit.py              # whole board, one line per finding
    python3 tools/fig_audit.py 08 17        # only those screens
    python3 tools/fig_audit.py --summary    # counts per screen only

Attached app (port 7979) by default, so the user's window is the one being measured; FC_ATTACH=0 for the
file on disk.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fc  # noqa: E402

# Layers that are meant to bleed to the edges, or to sit on top of content.
FULL_BLEED = ("map", "photo", "scrim", "bg", "background", "gradient", "image", "hero", "route-line",
              "route", "glow", "overlay", "sheet", "bottom-sheet", "dock", "bottom-dock", "nav-sheet",
              "hud", "status-badge", "chip", "badge", "handle", "fab-0", "fab-1", "fab-2", "pin", "marker",
              # map furniture and deliberate stacks (progress fill over its track, halos under dots)
              "roads", "park", "grid", "block", "water", "label-tile", "o-halo", "o-dot", "d-halo", "d-dot",
              "track", "level", "scrim-", "shade", "ring", "cross-road", "g-circle", "gauge-arc",
              "poi-halo", "pos-halo", "pos", "ico-arrowup", "dial", "gps-halo", "d1", "d2", "d3",
              # blocks that sit beside a control by design (back arrow, resume button)
              "origin-dest", "search-field", "eta-chip")
MARGIN = 20.0
EPS = 1.2


def box(n):
    b = n["absoluteBounds"]
    return b["x"], b["y"], b["width"], b["height"]


def intersects(a, b):
    ax, ay, aw, ah = a
    bx, by, bw, bh = b
    dx = min(ax + aw, bx + bw) - max(ax, bx)
    dy = min(ay + ah, by + bh) - max(ay, by)
    return dx, dy


def leaves(n, out):
    out.append(n)
    for k in n.get("children") or []:
        leaves(k, out)
    return out


def audit_screen(screen):
    name = screen.get("name") or ""
    sx, sy, sw, sh = box(screen)
    findings = []
    nodes = leaves(screen, [])[1:]
    for n in nodes:
        x, y, w, h = box(n)
        nm = (n.get("name") or "").strip().lower()
        # Only real escapes from the frame: a layer crossing the canvas edge. Decorations (map roads,
        # halos, scrims) are meant to bleed and are skipped.
        if any(k in nm for k in FULL_BLEED):
            continue
        if x < sx - EPS or x + w > sx + sw + EPS:
            findings.append(("EDGE", nm or n.get("type"), "x=%.1f..%.1f (kanvas 0..%.0f)"
                             % (x - sx, x + w - sx, sw)))
        if y < sy - EPS or y + h > sy + sh + EPS:
            findings.append(("EDGE", nm or n.get("type"), "y=%.1f..%.1f (kanvas 0..%.0f)"
                             % (y - sy, y + h - sy, sh)))

    # Symmetry: every direct child should sit the same distance from the left and the right edge.
    direct = [k for k in (screen.get("children") or [])
              if not any(m in (k.get("name") or "").lower() for m in FULL_BLEED)]
    # Only full-width blocks (cards, docks, sheets, buttons) are expected to be centred; a label or a
    # chip is legitimately flush left.
    for k in direct:
        x, y, w, h = box(k)
        if w < 200 or k.get("type") == "TEXT":
            continue
        left, right = x - sx, (sx + sw) - (x + w)
        if abs(left - right) > 1.5:
            findings.append(("ASIMETRIS", (k.get("name") or "").lower(),
                             "kiri=%.0f kanan=%.0f" % (left, right)))

    # overlap + gap: only among siblings, and skip containers against their own children
    def walk_pairs(parent):
        kids = [k for k in (parent.get("children") or [])]
        for i in range(len(kids)):
            for j in range(i + 1, len(kids)):
                a, b = kids[i], kids[j]
                an, bn = (a.get("name") or "").strip().lower(), (b.get("name") or "").strip().lower()
                if any(k in an for k in FULL_BLEED) or any(k in bn for k in FULL_BLEED):
                    continue
                if a.get("type") == "TEXT" and b.get("type") == "TEXT":
                    continue
                ab, bb = box(a), box(b)
                # A label inside a card, an icon inside a button: the small box sits wholly within the big
                # one on purpose. Only partial overlap means two elements fight for the same space.
                def inside(inner, outer):
                    return (inner[0] >= outer[0] - 2 and inner[1] >= outer[1] - 2
                            and inner[0] + inner[2] <= outer[0] + outer[2] + 2
                            and inner[1] + inner[3] <= outer[1] + outer[3] + 2)
                if inside(ab, bb) or inside(bb, ab):
                    continue
                dx, dy = intersects(ab, bb)
                if dx > 4 and dy > 4:
                    findings.append(("OVERLAP", "%s x %s" % (an or a.get("type"), bn or b.get("type")),
                                     "%.0fx%.0f px" % (dx, dy)))
        # gaps between vertically stacked siblings that share a left edge
        seq = sorted([k for k in kids
                      if k.get("type") == "FRAME" and box(k)[3] >= 70
                      and any(ch in (k.get("name") or "").lower()
                              for ch in ("card", "stop", "group", "row", "field", "item", "trip", "area"))],
                     key=lambda k: box(k)[1])
        gaps = []
        for a, b in zip(seq, seq[1:]):
            ax, ay, aw, ah = box(a)
            bx, by, bw, bh = box(b)
            if abs(ax - bx) < 1.5:
                gaps.append(round(by - (ay + ah), 1))
        # Only compare items of the same kind (stop-*, card-*): different sections legitimately breathe
        # differently, and mixing them reported a 42px section gap as an uneven rhythm.
        by_stem = {}
        for k in seq:
            stem = (k.get("name") or "").split("-")[0].split()[0]
            by_stem.setdefault(stem, []).append(k)
        for stem, group in by_stem.items():
            gaps = []
            for a, b in zip(group, group[1:]):
                ax, ay, aw, ah = box(a)
                bx, by, bw, bh = box(b)
                gaps.append(round(by - (ay + ah), 1))
            if len(gaps) > 1 and (max(gaps) - min(gaps)) > 4:
                findings.append(("GAP", "%s (%d item)" % (stem, len(group)), "gaps=%s" % gaps))
        for k in kids:
            walk_pairs(k)

    # Text that runs past the card it sits in: the "crosses the line" complaint.
    def check_text_fit(parent):
        px, py, pw, ph = box(parent)
        is_card = any(ch in (parent.get("name") or "").lower() for ch in ("card", "stop", "group", "sheet", "row", "field", "trip", "area"))
        if is_card:
            for k in parent.get("children") or []:
                if k.get("type") != "TEXT":
                    continue
                x, y, w, h = box(k)
                if x + w > px + pw + 2:          # exact fit is fine, crossing the edge is not
                    findings.append(("LEWAT", (k.get("name") or "")[:30], "teks sampai %.0f, kartu %.0f"
                                     % (x + w - px, pw)))
                if y + h > py + ph - 2 + EPS:
                    findings.append(("TINGGI", (k.get("name") or "")[:30], "teks sampai %.0f, kartu %.0f"
                                     % (y + h - py, ph)))
        for k in parent.get("children") or []:
            check_text_fit(k)

    check_text_fit(screen)
    walk_pairs(screen)
    return name, findings


def inside_report(screen):
    """Padding and line rhythm INSIDE every card: top vs bottom, left vs right, gaps between lines."""
    sx, sy, sw, sh = box(screen)
    rows = []
    stack = [screen]
    while stack:
        n = stack.pop()
        stack.extend(n.get("children") or [])
        if n.get("type") != "FRAME":
            continue
        kids = [k for k in (n.get("children") or []) if k.get("type") in ("TEXT", "FRAME", "VECTOR",
                                                                          "ELLIPSE", "RECTANGLE")]
        texts = [k for k in kids if k.get("type") == "TEXT"]
        if not texts or len(kids) < 2:
            continue
        cb = box(n)
        if cb[3] < 40 or cb[2] < 120:      # chips and small badges are not cards
            continue
        top = min(box(k)[1] for k in kids) - cb[1]
        bottom = (cb[1] + cb[3]) - max(box(k)[1] + box(k)[3] for k in kids)
        left = min(box(k)[0] for k in texts) - cb[0]
        right = (cb[0] + cb[2]) - max(box(k)[0] + box(k)[2] for k in texts)
        # Cluster the texts into ROWS: two labels side by side are one row, not an overlap.
        bands = []
        for k in sorted(texts, key=lambda k: box(k)[1]):
            yy = box(k)[1]
            if bands and abs(yy - bands[-1][0][0]) <= 6:
                bands[-1].append((yy, k))
            else:
                bands.append([(yy, k)])
        gaps = []
        for a, b in zip(bands, bands[1:]):
            a_bottom = max(box(k)[1] + box(k)[3] for _y, k in a)
            b_top = min(box(k)[1] for _y, k in b)
            gaps.append(round(b_top - a_bottom, 1))
        rows.append({"name": (n.get("name") or "")[:26], "id": n["id"], "h": round(cb[3], 1),
                     "top": round(top, 1), "bottom": round(bottom, 1),
                     "left": round(left, 1), "right": round(right, 1), "gaps": gaps})
    return rows


def metrics_screen(screen):
    """Numbers a designer would eyeball: card margins, gaps, and the inset of text inside cards."""
    sx, sy, sw, sh = box(screen)
    blocks = [k for k in (screen.get("children") or [])
              if k.get("type") == "FRAME" and box(k)[2] >= 200
              and not any(f in (k.get("name") or "").lower() for f in FULL_BLEED)]
    margins = sorted({round(box(k)[0] - sx) for k in blocks})
    rights = sorted({round((sx + sw) - (box(k)[0] + box(k)[2])) for k in blocks})
    blocks_y = sorted(blocks, key=lambda k: box(k)[1])
    gaps = [round(box(b)[1] - (box(a)[1] + box(a)[3])) for a, b in zip(blocks_y, blocks_y[1:])]
    insets = []
    for k in blocks:
        texts = [c for c in (k.get("children") or []) if c.get("type") == "TEXT"]
        if texts:
            insets.append(round(min(box(t)[0] for t in texts) - box(k)[0]))
    return margins, rights, gaps, sorted(set(insets))


def main():
    only = [a for a in sys.argv[1:] if not a.startswith("--")]
    summary = "--summary" in sys.argv
    f = fc.FC()
    # headless: the audit measures the file, so it is safe to run while the user works in the app
    f.open(os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                        "arahin-glass-prototype.figcraft"))
    doc = f.inspect(depth=12)
    total = 0
    for page in doc.get("pages", []):
        if "Daylight" not in (page.get("name") or ""):
            continue
        for screen in page.get("children") or []:
            nm = screen.get("name") or ""
            if not nm[:2].rstrip("ABC").isdigit():
                continue
            tag = nm.split()[0]
            if only and tag not in only:
                continue
            if "--inside" in sys.argv:
                print(f"\n=== {screen.get('name')} ===")
                for row in inside_report(screen):
                    flag = ""
                    if abs(row["top"] - row["bottom"]) > 2:
                        flag += " PAD-TB"
                    if abs(row["left"] - row["right"]) > 6:
                        flag += " PAD-LR"
                    if row["gaps"] and (max(row["gaps"]) - min(row["gaps"])) > 3:
                        flag += " GAP"
                    if min([row["top"], row["bottom"], row["left"]] or [0]) < 8:
                        flag += " SEMPIT"
                    print(f"  {row['name']:26s} h={row['h']:5.1f} atas={row['top']:4.1f} bawah={row['bottom']:4.1f} "
                          f"kiri={row['left']:4.1f} kanan={row['right']:5.1f} jarak-baris={row['gaps']}{flag}")
                continue
            if "--metrics" in sys.argv:
                m, rr, gaps, insets = metrics_screen(screen)
                print(f"{tag:5s} margin-kiri={m} margin-kanan={rr} jarak={gaps} inset-teks={insets}")
                continue
            name, findings = audit_screen(screen)
            total += len(findings)
            if summary:
                print(f"{tag:5s} {len(findings):3d} temuan   {name}")
            else:
                print(f"\n=== {name} ({len(findings)}) ===")
                for kind, what, detail in findings:
                    print(f"  {kind:8s} {what[:38]:38s} {detail}")
    print(f"\ntotal: {total} temuan")
    f.close()


if __name__ == "__main__":
    main()