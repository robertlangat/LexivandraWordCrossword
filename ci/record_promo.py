#!/usr/bin/env python3
"""Records real gameplay on the emulator for the store video and screenshots.

Seeds a save where Kenya, Petra and the first Kyoto puzzles are done, then plays
Kyoto puzzle 4 (STREAM) for real while `screenrecord` runs. Output: promo/.
"""
import os
import subprocess
import sys
import time

sys.path.insert(0, os.path.dirname(__file__))
from smoke_test import PKG, adb, find, letters, nodes, tap  # noqa: E402

APK = sys.argv[1]
OUT = "promo"
os.makedirs(OUT, exist_ok=True)


def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def swipe_word(pos, word, steps=6):
    pts = [pos[ch] for ch in word]
    cmds = [f"input motionevent DOWN {pts[0][0]} {pts[0][1]}"]
    for a, b in zip(pts, pts[1:]):
        for i in range(1, steps + 1):
            cmds.append(f"input motionevent MOVE {a[0] + (b[0] - a[0]) * i // steps} {a[1] + (b[1] - a[1]) * i // steps}")
    cmds.append(f"input motionevent UP {pts[-1][0]} {pts[-1][1]}")
    adb("shell", "; ".join(cmds))
    time.sleep(1.2)


def scroll(y1, y2, ms=900):
    adb("shell", "input", "swipe", "540", str(y1), "540", str(y2), str(ms))


def main():
    adb("install", "-r", APK)
    with open(os.path.join(os.path.dirname(__file__), "promo_seed.json"), "rb") as seed:
        subprocess.run(
            ["adb", "exec-in", "run-as", PKG, "sh", "-c", "mkdir -p files/save && cat > files/save/progress.json"],
            stdin=seed, check=True,
        )
    adb("shell", "settings", "put", "system", "show_touches", "1", check=False)
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    find("Continue", timeout=60)
    time.sleep(1)

    rec = subprocess.Popen(["adb", "shell", "screenrecord", "--bit-rate", "8000000", "--time-limit", "170", "/sdcard/promo.mp4"])
    time.sleep(3)
    shot("01-home")
    tap(find("Continue"))
    find("Letter S")
    time.sleep(1.5)
    pos = letters()
    shot("02-puzzle-start")

    for w in ["STEAM", "SMART"]:
        swipe_word(pos, w)
    swipe_word(pos, "RATES")  # bonus word
    time.sleep(0.6)
    shot("03-bonus-word")
    swipe_word(pos, "MASTER")

    tap(find("Hint"))
    time.sleep(1.2)
    shot("04-hint-dialog")
    tap(find("Spend 25"))
    time.sleep(1.5)

    for w in ["TEAMS", "MATES", "TERM"]:
        swipe_word(pos, w)
    shot("05-puzzle-progress")
    for w in ["ARMS", "MAT", "STREAM"]:
        swipe_word(pos, w)

    find("Puzzle complete!", timeout=20)
    time.sleep(2.5)
    shot("06-complete")
    scroll(1500, 700)
    time.sleep(2)
    shot("07-phrase")

    tap(find("Journey map"))
    time.sleep(2.5)
    shot("08-journey")
    scroll(1600, 600, 1500)
    time.sleep(1.5)
    scroll(1600, 600, 1500)
    time.sleep(2)
    shot("09-journey-scrolled")

    adb("shell", "pkill", "-INT", "screenrecord", check=False)
    rec.wait(timeout=30)
    time.sleep(2)
    adb("pull", "/sdcard/promo.mp4", f"{OUT}/gameplay.mp4")

    # Vocabulary journal screenshot
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(1)
    tap(find("Vocabulary journal"))
    time.sleep(2)
    shot("10-journal")
    print("Recorded:", sorted(os.listdir(OUT)))


if __name__ == "__main__":
    main()
