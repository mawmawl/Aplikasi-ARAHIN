#!/usr/bin/env python3
"""Make sure the debug APK is on the device before a script drives the app.

`./gradlew :app:connectedDebugAndroidTest` uninstalls the app when it finishes, so any script that runs
after it dies with empty screenshots ("Activity class does not exist") and reports the app as broken.
Every device script calls this first; it is a no-op (one cheap query) when the app is already installed.
"""
import os
import subprocess

DEVICE = os.environ.get("ARAHIN_DEVICE", "emulator-5554")
# adb selalu diberi -s: kalau HP fisik ikut tersambung, tanpa -s adb menolak dengan
# "more than one device/emulator" dan semua langkah skrip ini gagal.
ADB = [os.path.expanduser("~/Library/Android/sdk/platform-tools/adb"), "-s", DEVICE]
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APK = os.path.join(ROOT, "app", "build", "outputs", "apk", "debug", "app-debug.apk")
PACKAGE = "com.example.arahin"


def installed() -> bool:
    out = subprocess.run(ADB + ["shell", "pm", "list", "packages", PACKAGE],
                         capture_output=True, text=True).stdout
    return f"package:{PACKAGE}" in out


def ensure_installed() -> bool:
    """Install the debug build when it is missing. Returns True when the app is on the device."""
    if installed():
        return True
    if not os.path.exists(APK):
        raise SystemExit("APK belum dibangun: jalankan ./gradlew :app:assembleDebug dulu (%s)" % APK)
    print("  (aplikasi belum terpasang — memasang %s)" % os.path.relpath(APK, ROOT))
    r = subprocess.run(ADB + ["install", "-r", APK], capture_output=True, text=True)
    ok = "Success" in r.stdout
    if not ok:
        print(r.stdout.strip()[-400:])
    return ok


def grant_location() -> None:
    """Beri izin lokasi lewat `pm grant`.

    Aplikasi meminta izin lokasi begitu dibuka, jadi skrip yang lebih dulu menjalankan `pm clear`
    (mis. db_test) akan melihat dialog sistem menutupi layar dan semua langkahnya gagal. Skrip yang
    menguji hal lain tidak perlu ikut menguji dialog itu — cukup diberi izin lebih dulu.
    """
    for perm in ("android.permission.ACCESS_FINE_LOCATION",
                 "android.permission.ACCESS_COARSE_LOCATION"):
        subprocess.run(ADB + ["shell", "pm", "grant", PACKAGE, perm],
                       capture_output=True, text=True)


if __name__ == "__main__":
    print("terpasang" if ensure_installed() else "gagal memasang")
    grant_location()