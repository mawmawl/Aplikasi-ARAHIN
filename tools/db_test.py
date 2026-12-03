#!/usr/bin/env python3
"""
End-to-end check of the parts that only exist on a device: the SQLite database, the login screen
talking to it, and the "onboarding only once" rule.

Flow: clear app data → onboarding must appear → skip → register a fresh account through the real
form → land on Home → pull databases/arahin.db and inspect it with the host sqlite3 → relaunch and
confirm the app goes straight Home (intro never shown twice) → sign out → a wrong password must be
refused, the right one must be accepted.

Run: python3 tools/db_test.py
"""
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
try:
    from apk import ensure_installed
except ImportError:
    import sys as _s, os as _o
    _s.path.insert(0, _o.path.dirname(_o.path.abspath(__file__)))
    from apk import ensure_installed

DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
# adb selalu diberi -s: kalau HP fisik ikut tersambung, tanpa -s adb menolak dengan
# "more than one device/emulator" dan semua langkah skrip ini gagal.
ADB = [os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"), "-s", DEVICE]
APK = "app/build/outputs/apk/debug/app-debug.apk"
PKG = "com.example.arahin"
ACTIVITY = f"{PKG}/.MainActivity"
OCR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "ocr")

EMAIL = "raka.pratama@email.com"
PASSWORD = "arahin2026"
NAME = "Raka Pratama"

results = []


def sh(args, **kw):
    return subprocess.run(ADB + args, capture_output=True, text=True, **kw).stdout


def launch(screen=None, wait=8.0):
    sh(["shell", "am", "force-stop", PKG])
    cmd = ["shell", "am", "start", "-n", ACTIVITY]
    if screen:
        cmd += ["--es", "screen", screen]
    sh(cmd)
    time.sleep(wait)


def shot(path="/tmp/dbtest.png"):
    with open(path, "wb") as f:
        subprocess.run(ADB + ["exec-out", "screencap", "-p"], stdout=f)
    return path


def texts(path):
    """OCR → {text: (cx, cy)} in device pixels."""
    out = subprocess.run([OCR, path], capture_output=True, text=True).stdout
    found = {}
    for line in out.splitlines():
        m = re.match(r"\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$", line)
        if not m:
            continue
        x, y, w, h, label = int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4)), m.group(5)
        found.setdefault(label.strip(), (x + w // 2, y + h // 2))
    return found


def wait_for(needles, timeout=30.0, path="/tmp/dbtest_wait.png", settle=1.2):
    """Poll the screen until any needle shows up; the emulator's first frame can take ~10 s."""
    deadline = time.time() + timeout
    last = {}
    while time.time() < deadline:
        last = texts(shot(path))
        for needle in needles:
            if any(needle.lower() in t.lower() for t in last):
                time.sleep(settle)
                return last
        time.sleep(1.2)
    return last


def tap(x, y):
    sh(["shell", "input", "tap", str(x), str(y)])
    time.sleep(1.2)


def tap_text(found, *candidates, wait=1.2):
    for needle in candidates:
        for label, (cx, cy) in found.items():
            if needle.lower() in label.lower():
                tap(cx, cy)
                time.sleep(wait)
                return label
    return None


def type_text(value):
    sh(["shell", "input", "text", value.replace(" ", "%s")])
    time.sleep(0.6)


def keyboard_shown():
    dump = sh(["shell", "dumpsys", "input_method"])
    return "mInputShown=true" in dump


def hide_keyboard():
    """
    Close the IME without ever walking the app's back stack.

    ESCAPE only reaches the keyboard; BACK reaches the activity, and the app treats BACK as "go to the
    previous screen" — pressing it after the IME already closed sent the login form back to the
    onboarding screen. dumpsys can still report mInputShown=true while the keyboard animates out, so
    ESCAPE first and BACK only as a fallback.
    """
    if not keyboard_shown():
        return
    sh(["shell", "input", "keyevent", "111"])
    time.sleep(0.8)
    if keyboard_shown():
        sh(["shell", "input", "keyevent", "4"])
        time.sleep(0.9)


def check(name, ok, detail=""):
    results.append((name, ok, detail))
    print(("PASS  " if ok else "FAIL  ") + name + (f"  [{detail}]" if detail else ""))
    return ok


def pull_db():
    """Copy the app database out of the private data dir and read it with the host sqlite3."""
    tmp = tempfile.mkdtemp(prefix="arahin_db_")
    local = os.path.join(tmp, "arahin.db")
    with open(local, "wb") as f:
        subprocess.run(ADB + ["exec-out", "run-as", PKG, "cat", "databases/arahin.db"], stdout=f)
    return local, tmp


def sql(db_path, query):
    if not shutil.which("sqlite3"):
        return None
    return subprocess.run(
        ["sqlite3", db_path, query], capture_output=True, text=True,
    ).stdout.strip()


def main():
    ensure_installed()
    if not shutil.which("sqlite3"):
        print("sqlite3 not installed on the host — install it (brew install sqlite) and rerun")
        return 1

    sh(["install", "-r", APK])
    sh(["shell", "pm", "clear", PKG])          # brand-new install state
    # Izin lokasi diberikan lagi setelah data dibersihkan: tanpa ini dialog izin sistem menutupi
    # layar dan seluruh langkah berikutnya gagal (aplikasi memang meminta izin saat dibuka).
    try:
        from apk import grant_location
    except ImportError:
        import sys, os as _os
        sys.path.insert(0, _os.path.dirname(_os.path.abspath(__file__)))
        from apk import grant_location
    grant_location()
    time.sleep(1.0)

    # 1. first run shows the intro (the splash settles into step 1 by itself)
    launch(wait=2)
    first = wait_for(["Lewati"])
    check("first run shows onboarding", any("Lewati" in t for t in first), str(sorted(first)[:6]))

    # 2. skipping the intro is remembered and leads to the login screen
    tap_text(first, "Lewati")
    after_skip = wait_for(["Selamat datang", "Daftar sekarang"])
    check("skip goes to the login screen", any("Selamat datang" in t for t in after_skip), str(sorted(after_skip)[:6]))

    # 3. switch the form to registration and create an account through the real UI
    tap_text(after_skip, "Daftar sekarang", "Sign Up", "Belum punya")
    form = wait_for(["lengkap"])
    fields = {}
    for needle, key in (("lengkap", "name"), ("email.com", "email"), ("sandi", "password")):
        for label, point in form.items():
            if needle.lower() in label.lower():
                fields[key] = point
                break
    check("registration form exposes all three fields", len(fields) == 3, str(sorted(fields)))

    if len(fields) == 3:
        tap(*fields["name"]); type_text(NAME)
        tap(*fields["email"]); type_text(EMAIL)
        tap(*fields["password"]); type_text(PASSWORD)
        hide_keyboard()
        typed = wait_for([NAME])
        check("typed values are visible in the form", any(NAME in t for t in typed), str(sorted(typed)[:8]))
        tap_text(typed, "Daftar")

    home = wait_for(["Mau ke mana"], timeout=20)
    landed_home = any("Mau ke mana" in t for t in home)
    check("registering lands on Home", landed_home, str(sorted(home)[:8]))

    # 4. the database really holds the account, the hashed password and the onboarding flag
    db_path, tmp = pull_db()
    users = sql(db_path, "SELECT name || '|' || email FROM users ORDER BY id DESC LIMIT 1")
    hash_row = sql(db_path, "SELECT substr(password, 1, 14) FROM users ORDER BY id DESC LIMIT 1")
    flag = sql(db_path, f"SELECT value FROM app_state WHERE key = 'onboarding_done'")
    tables = sql(db_path, "SELECT group_concat(name, ',') FROM sqlite_master WHERE type='table'")
    check("account row written by the form", users == f"{NAME}|{EMAIL}", str(users))
    check("password stored as a pbkdf2 hash", (hash_row or "").startswith("pbkdf2_sha256$"), str(hash_row))
    # The vehicle is chosen in the registration form because the fuel prediction needs it.
    vehicle = sql(db_path, "SELECT vehicle FROM users ORDER BY id DESC LIMIT 1")
    check("the chosen vehicle is stored with the account", vehicle == "Honda Vario 125", repr(vehicle))
    check("onboarding flag persisted in the database", flag == "1", str(flag))
    check(
        "schema has every table",
        all(t in (tables or "") for t in ("users", "saved_places", "search_history", "trips", "app_state")),
        str(tables),
    )

    # 5. a relaunch goes straight to Home: the intro and the login are both behind us
    launch(wait=2)
    again = wait_for(["Mau ke mana", "Selamat datang", "Lewati"], timeout=30)
    check(
        "relaunch skips onboarding and login",
        any("Mau ke mana" in t for t in again),
        str(sorted(again)[:8]),
    )

    # 6. sign out from the profile, then the wrong password is refused and the right one accepted
    for screen, needle in (("15", "Keluar"),):
        launch(screen=screen, wait=2)
        prof = wait_for(["Keluar", "Masuk ke akun"])
        if tap_text(prof, needle) is None:
            check("profile exposes the sign-out button", False, str(sorted(prof)[:10]))
            break
    login_screen = wait_for(["Selamat datang"], timeout=20)
    check("signing out returns to the login screen", any("Selamat datang" in t for t in login_screen), str(sorted(login_screen)[:6]))

    if any("Selamat datang" in t for t in login_screen):
        # 6a. wrong password must be refused by the database
        email_pt = next((p for l, p in login_screen.items() if "email.com" in l.lower()), None)
        pass_pt = next((p for l, p in login_screen.items() if "sandi" in l.lower()), None)
        if email_pt and pass_pt:
            tap(*email_pt); type_text(EMAIL)
            tap(*pass_pt); type_text("salahsekali1")
            hide_keyboard()
            tap_text(texts(shot()), "Masuk")
            refused = wait_for(["kata sandi salah"], timeout=15)
            check(
                "wrong password is refused by the database",
                any("kata sandi salah" in t for t in refused),
                str(sorted(refused)[:8]),
            )

            # 6b. a relaunch starts from an empty form (the fields are not persisted); the right
            #     credentials must then sign in against the stored hash.
            launch(wait=2)
            fresh = wait_for(["Selamat datang"], timeout=25)
            fresh_email = next((p for l, p in fresh.items() if "email.com" in l.lower()), None)
            fresh_pass = next((p for l, p in fresh.items() if "sandi" in l.lower()), None)
            if fresh_email and fresh_pass:
                tap(*fresh_email); type_text(EMAIL)
                tap(*fresh_pass); type_text(PASSWORD)
                hide_keyboard()
                tap_text(texts(shot()), "Masuk")
                ok = wait_for(["Mau ke mana", "kata sandi salah"], timeout=20)
                check(
                    "correct password signs back in",
                    any("Mau ke mana" in t for t in ok),
                    str(sorted(ok)[:8]),
                )
            else:
                check("correct password signs back in", False, "login form not found after relaunch")
    shutil.rmtree(tmp, ignore_errors=True)

    passed = sum(1 for _, ok, _ in results if ok)
    print(f"\n{passed}/{len(results)} checks passed")
    return 0 if passed == len(results) else 1


if __name__ == "__main__":
    sys.exit(main())
