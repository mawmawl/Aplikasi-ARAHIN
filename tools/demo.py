#!/usr/bin/env python3
"""Record a short screen-capture tour proving the app is interactive, then publish MP4 + GIF.

    python3 tools/demo.py

Taps are located by OCR of the live frame (tools/ocr), so the tour follows the real UI. Output:
build/demo/arahin_demo.mp4 and build/demo/arahin_demo.gif
"""
import os
import re
import subprocess
import time

ADB = os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OCR = os.path.join(ROOT, "tools", "ocr")
OUT = os.path.join(ROOT, "build", "demo")
PKG = "com.example.arahin"
OCR_RE = re.compile(r"^\[(\d+),(\d+) (\d+)x(\d+)\] (.*)$")
REMOTE = "/sdcard/arahin_demo.mp4"


def sh(args):
    return subprocess.run(args, capture_output=True, text=True).stdout


def frame(name=" _tour"):
    path = os.path.join(OUT, "frame.png")
    with open(path, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    lines = []
    for line in subprocess.run([OCR, path], capture_output=True, text=True).stdout.splitlines():
        m = OCR_RE.match(line)
        if m:
            x, y, w, h = (int(m.group(i)) for i in range(1, 5))
            lines.append((x, y, w, h, m.group(5)))
    return sorted(lines, key=lambda ln: ln[1])


def tap_text(needle, pause=1.1):
    hit = next((ln for ln in frame() if needle.lower() in ln[4].lower()), None)
    if hit is None:
        print("  ! not found:", needle)
        return False
    x, y, w, h, _ = hit
    sh([ADB, "shell", "input", "tap", str(x + w // 2), str(y + h // 2)])
    time.sleep(pause)
    return True


def launch(screen, settle=3.5):
    sh([ADB, "shell", "am", "force-stop", PKG])
    sh([ADB, "shell", "am", "start", "-n", "%s/.MainActivity" % PKG, "--es", "screen", screen])
    time.sleep(settle)


def main():
    os.makedirs(OUT, exist_ok=True)
    sh([ADB, "shell", "rm", "-f", REMOTE])
    rec = subprocess.Popen(
        [ADB, "shell", "screenrecord", "--size", "540x1200", "--bit-rate", "6M", REMOTE],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    )
    time.sleep(1.5)

    # One continuous session: every step is a tap on the real UI, no relaunches (no black frames).
    launch("04")
    time.sleep(1.0)
    tap_text("Baturraden")          # 04 corridor pill becomes active
    tap_text("Purwokerto")
    tap_text("Explore")             # dock -> 05
    tap_text("Café")                # 05 filter: cafés only
    tap_text("Nearby")              # back to all
    tap_text("Home")                # dock -> 04
    tap_text("Search destination")  # -> 06
    tap_text("Baturaden")           # focus the query field
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_MOVE_END"])
    for _ in range(12):
        sh([ADB, "shell", "input", "keyevent", "KEYCODE_DEL"])
    sh([ADB, "shell", "input", "text", "kebun"])
    time.sleep(1.2)
    sh([ADB, "shell", "input", "keyevent", "KEYCODE_BACK"])
    time.sleep(0.9)
    tap_text("Navigate")            # 06 -> 08 (button, sky-blue primary)
    tap_text("Walking", pause=1.3)  # mode tile updates ETA + distance
    tap_text("Motorcycle")
    tap_text("Start Navigation")    # 08 -> 09
    tap_text("End Navigation")      # 09 -> 04
    tap_text("Plan Trip")           # 04 quick action -> 10 AI planner
    tap_text("Generate Plan")       # 10 -> 11 trip plan
    tap_text("Save")                # Save -> Saved
    tap_text("Start Trip")          # 11 -> 09
    tap_text("End Navigation")      # 09 -> 04
    tap_text("Offline")             # 04 quick action -> 13 offline maps
    tap_text("Download Map")        # live percentage
    time.sleep(2.5)

    rec.send_signal(2)  # SIGINT -> screenrecord finalises the file
    rec.wait(timeout=30)
    time.sleep(1.5)

    mp4 = os.path.join(OUT, "arahin_demo.mp4")
    subprocess.run([ADB, "pull", REMOTE, mp4], capture_output=True, text=True)
    if not os.path.exists(mp4) or os.path.getsize(mp4) < 10000:
        print("recording failed")
        return 1

    scaled = os.path.join(OUT, "arahin_demo_scaled.mp4")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", mp4,
                    "-vf", "scale=540:-2,fps=24", "-pix_fmt", "yuv420p", scaled])
    gif = os.path.join(OUT, "arahin_demo.gif")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", scaled,
                    "-vf", "fps=14,scale=360:-2:flags=lanczos,split[s0][s1];[s0]palettegen[p];[s1][p]paletteuse",
                    gif])
    for f in (mp4, scaled, gif):
        print("%-28s %8d bytes" % (os.path.basename(f), os.path.getsize(f)))
    print("out ->", OUT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
