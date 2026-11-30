#!/usr/bin/env python3
"""Emulator smoke test for the debug APK.

Installs the app, starts the journey, solves Kenya puzzle 1 once by swiping
(ART) and once by tap-to-select + Submit (RAT), checks the completion page,
then force-stops and relaunches to confirm progress was saved. Fails on any
crash in logcat. Screenshots are written to smoke-shots/.
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.mobitech.lexivandrawordcrossword"
APK = sys.argv[1] if len(sys.argv) > 1 else "app/build/outputs/apk/debug/app-debug.apk"
SHOTS = "smoke-shots"
os.makedirs(SHOTS, exist_ok=True)


def adb(*args, check=True):
    r = subprocess.run(["adb", *args], capture_output=True, text=True)
    if check and r.returncode != 0:
        raise RuntimeError(f"adb {' '.join(args)} failed: {r.stderr}")
    return r.stdout


def shot(name):
    with open(f"{SHOTS}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
    xml = adb("shell", "cat", "/sdcard/ui.xml", check=False)
    if "<hierarchy" not in xml:
        return []
    out = []
    for n in ET.fromstring(xml[xml.index("<hierarchy"):]).iter("node"):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            out.append((n.get("text", ""), n.get("content-desc", ""), ((x1 + x2) // 2, (y1 + y2) // 2)))
    return out


def find(label, timeout=30, exact=False):
    end = time.time() + timeout
    while time.time() < end:
        for text, desc, c in nodes():
            for v in (text, desc):
                if (v == label) if exact else (label in v):
                    return c
        time.sleep(1)
    print("Visible texts:", [t or d for t, d, _ in nodes() if t or d])
    raise AssertionError(f"'{label}' not found on screen")


def letters():
    found = {}
    for _, desc, c in nodes():
        if desc.startswith("Letter "):
            found.setdefault(desc[-1], c)
    return found


def tap(c):
    adb("shell", "input", "tap", str(c[0]), str(c[1]))


def swipe_through(points):
    adb("shell", "input", "motionevent", "DOWN", str(points[0][0]), str(points[0][1]))
    for a, b in zip(points, points[1:]):
        for i in range(1, 9):
            x = a[0] + (b[0] - a[0]) * i // 8
            y = a[1] + (b[1] - a[1]) * i // 8
            adb("shell", "input", "motionevent", "MOVE", str(x), str(y))
    adb("shell", "input", "motionevent", "UP", str(points[-1][0]), str(points[-1][1]))


def check_no_crash():
    log = adb("logcat", "-d", check=False)
    if "FATAL EXCEPTION" in log and PKG in log:
        print(log[-6000:])
        raise AssertionError("App crashed")


def main():
    adb("install", "-r", APK)
    adb("logcat", "-c", check=False)
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    tap(find("Start the journey", timeout=60))
    print("Home screen OK")

    find("Letter A")
    time.sleep(1)
    shot("01-puzzle-start")
    pos = letters()
    print("Wheel letters:", sorted(pos))

    swipe_through([pos["A"], pos["R"], pos["T"]])
    find("1 of 2 words solved")
    shot("02-after-swipe")
    print("Swipe word ART accepted")

    for ch in "RAT":
        tap(letters()[ch])
        time.sleep(0.4)
    tap(find("Submit word"))
    find("Puzzle complete!", timeout=20)
    shot("03-complete")
    print("Tap-to-select word RAT accepted, completion page shown")
    check_no_crash()

    adb("shell", "am", "force-stop", PKG)
    time.sleep(1)
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    find("Puzzle 2 of 10", timeout=60)
    shot("04-relaunch")
    print("Progress survived a force-stop: Continue points at Kenya puzzle 2")

    tap(find("Continue"))
    find("Letter E")
    shot("05-level2")
    check_no_crash()
    print("SMOKE TEST PASSED")


if __name__ == "__main__":
    main()
