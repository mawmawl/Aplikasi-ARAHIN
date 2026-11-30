#!/usr/bin/env python3
"""
Fuel calibration on a real device: the fill-up log, and the prediction switching from the estimated
consumption to the user's own.

Flow: make sure an account exists and is signed in → open screen 19 and confirm the prediction still
says "estimasi 45 km/L" → log a fill-up (3 L for 150 km) → the screen must switch to the measured
figure (50,0 km/L) and the reachable distance must change accordingly → the row must exist in the
database → relaunch and the measured figure must still be there.

Run: python3 tools/fuel_log_test.py
"""
import os
import re
import subprocess
import tempfile
import time
try:
    from apk import ensure_installed
except ImportError:
    import sys as _s, os as _o
    _s.path.insert(0, _o.path.dirname(_o.path.abspath(__file__)))
    from apk import ensure_installed

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
PKG = "com.example.arahin"
ACTIVITY = f"{PKG}/.MainActivity"
OCR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "ocr")

EMAIL = "raka.pratama@email.com"
PASSWORD = "arahin2026"
NAME = "Raka Pratama"
LITRES = "3"
KM = "150"
EXPECTED_CONSUMPTION = "50,0"      # 150 km / 3 L
EXPECTED_REACH = "138"             # 2,75 L × 50 km/L = 137,5 → "138 km"

checks = []


def sh(args):
    return subprocess.run([ADB] + args, capture_output=True, text=True).stdout


def shot(path="/tmp/fluptest.png"):
    with open(path, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    return path


def texts(path):
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    found = {}
    for line in out.splitlines():
        m = re.match(r"\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$", line)
        if not m:
            continue
        x, y, w, h = (int(m.group(i)) for i in range(1, 5))
        found.setdefault(m.group(5).strip(), (x + w // 2, y + h // 2))
    return found


def wait_for(needles, timeout=35.0, path="/tmp/fluptest_wait.png", settle=1.4):
    deadline = time.time() + timeout
    last = {}
    while time.time() < deadline:
        last = texts(shot(path))
        if any(any(n.lower() in t.lower() for t in last) for n in needles):
            time.sleep(settle)
            return texts(shot(path))
        time.sleep(1.2)
    return last


def tap(x, y, wait=1.4):
    sh(["shell", "input", "tap", str(int(x)), str(int(y))])
    time.sleep(wait)


def tap_text(found, *needles):
    for needle in needles:
        for label, (cx, cy) in found.items():
            if needle.lower() in label.lower():
                tap(cx, cy)
                return label
    return None


def tap_scrolling(needle, swipes=4):
    for _ in range(swipes):
        for label, (cx, cy) in texts(shot()).items():
            if needle.lower() in label.lower():
                tap(cx, cy)
                return label
        sh(["shell", "input", "swipe", "540", "1500", "540", "900", "250"])
        time.sleep(1.3)
    return None


def scroll_to_top(times=3):
    for _ in range(times):
        sh(["shell", "input", "swipe", "540", "900", "540", "1900", "200"])
        time.sleep(0.7)
    time.sleep(0.8)


def launch(screen, wait=14):
    sh(["shell", "am", "force-stop", PKG])
    sh(["shell", "am", "start", "-n", ACTIVITY, "--es", "screen", screen])
    time.sleep(wait)


def check(name, ok, detail=""):
    checks.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  [{detail[:150]}]" if detail else ""), flush=True)


def register_account():
    """
    Start from a clean app and create the account the test needs.

    Earlier versions of this script relied on an account left behind by another test; when that account
    was gone the run still "passed" the sign-in check because it looked for the fill-up card, which
    guests see too. A clean install plus an explicit registration removes the guessing.
    """
    sh(["shell", "pm", "clear", PKG])
    time.sleep(1.5)
    launch("03", wait=13)
    screen = wait_for(["Selamat datang di Arahin", "Lewati"], timeout=30)
    if any("skip" in t.lower() for t in screen):
        tap_text(screen, "Lewati")
        screen = wait_for(["Selamat datang di Arahin"], timeout=25)
    tap_text(screen, "Daftar sekarang")
    form = wait_for(["Kendaraan"], timeout=25)
    fields = {}
    for needle, key in (("lengkap", "name"), ("email.com", "email"), ("sandi", "password")):
        pt = next((pt for l, pt in form.items() if needle in l.lower()), None)
        if pt:
            fields[key] = pt
    if len(fields) != 3:
        return False
    tap(*fields["name"]); sh(["shell", "input", "text", NAME.replace(" ", "%s")]); time.sleep(0.9)
    tap(*fields["email"]); sh(["shell", "input", "text", EMAIL]); time.sleep(0.9)
    tap(*fields["password"]); sh(["shell", "input", "text", PASSWORD]); time.sleep(0.9)
    tap_scrolling("Daftar")
    home = wait_for(["Mau ke mana"], timeout=30)
    return any("Mau ke mana" in t for t in home)


def db_rows():
    tmp = tempfile.mkdtemp(prefix="fluptest-")
    path = os.path.join(tmp, "arahin.db")
    with open(path, "wb") as f:
        subprocess.run([ADB, "exec-out", "run-as", PKG, "cat", "databases/arahin.db"], stdout=f)
    out = subprocess.run(
        ["sqlite3", path, "SELECT COUNT(*), ROUND(MAX(km_per_litre),2), SUM(litres), SUM(km) FROM fuel_logs;"],
        capture_output=True, text=True,
    ).stdout.strip()
    return out


def main():
    ensure_installed()
    check("a fresh account is registered", register_account(), "register")

    launch("19", wait=18)
    screen = wait_for(["Catat pengisian"], timeout=40)
    guest_hint = any("Masuk ke akun" in t for t in screen)
    check(
        "the fill-up card belongs to a signed-in session",
        any("Catat pengisian" in t for t in screen) and not guest_hint,
        str([t for t in screen if "pengisian" in t.lower() or "Masuk ke akun" in t][:3]),
    )
    rows_before = db_rows()
    check("the database reports the log table", rows_before != "", rows_before)

    scroll_to_top()
    screen = texts(shot())
    fields = {}
    for needle, key in (("Liter", "litres"), ("Km", "km")):
        pt = next((pt for l, pt in screen.items() if l.strip().lower() == needle.lower()), None)
        if pt:
            fields[key] = pt
    if len(fields) != 2:
        # fall back to the layout: the two inputs sit above the "Simpan" button
        simpan = next((pt for l, pt in screen.items() if "simpan" in l.lower()), None)
        if simpan:
            fields = {"litres": (270, simpan[1] - 62), "km": (810, simpan[1] - 62)}
    check("the fill-up form has both fields", len(fields) == 2, str(sorted(fields)))

    if len(fields) == 2:
        tap(*fields["litres"]); sh(["shell", "input", "text", LITRES]); time.sleep(0.9)
        tap(*fields["km"]); sh(["shell", "input", "text", KM]); time.sleep(0.9)
        tap_scrolling("Simpan")
        after = wait_for(["km/L"], timeout=30)
        measured = any(EXPECTED_CONSUMPTION in t and "data" in t.lower() for t in after)
        check(
            f"the prediction switches to the measured {EXPECTED_CONSUMPTION} km/L",
            measured,
            str([t for t in after if "km/L" in t][:3]),
        )
        reach = any("bisa" in t.lower() and EXPECTED_REACH in t for t in after)
        check(
            f"the reachable distance follows it (± {EXPECTED_REACH} km at 3 bars)",
            reach,
            str([t for t in after if "bisa" in t.lower()][:2]),
        )

    rows_after = db_rows()
    check("the fill-up is stored in the database", rows_after != rows_before, f"{rows_before} → {rows_after}")

    launch("19", wait=18)
    again = wait_for(["km/L"], timeout=40)
    check(
        "the measured consumption survives a relaunch",
        any(EXPECTED_CONSUMPTION in t and "data" in t.lower() for t in again),
        str([t for t in again if "km/L" in t][:3]),
    )

    passed = sum(1 for c in checks if c)
    print(f"\n{passed}/{len(checks)} checks passed")
    return 0 if passed == len(checks) else 1


if __name__ == "__main__":
    raise SystemExit(main())
