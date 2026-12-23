#!/usr/bin/env python3
"""Drives DroidPilot on a running emulator, with and without Shizuku.

Usage: emulator_check.py <droidpilot.apk> <shizuku.apk> <screenshot directory>
Meant for disposable emulators: it refuses to run on a physical device.
"""
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APP = "io.github.sachachtrl.droidpilot"
SHIZUKU = "moe.shizuku.privileged.api"
APK, SHIZUKU_APK, OUT = sys.argv[1], sys.argv[2], pathlib.Path(sys.argv[3])


def adb(*args, check=True):
    result = subprocess.run(["adb", "-e", *args], capture_output=True, timeout=120)
    if check and result.returncode != 0:
        raise SystemExit(f"adb {args} failed: {result.stdout!r} {result.stderr!r}")
    return result.stdout


def shell(command, check=True):
    return adb("shell", command, check=check).decode(errors="replace").strip()


def nodes():
    """Visible texts with their centre. Retries, because the dump fails during animations."""
    for _ in range(10):
        raw = adb("exec-out", "uiautomator dump /dev/tty", check=False).decode(errors="replace")
        match = re.search(r"<\?xml.*</hierarchy>", raw, re.S)
        if match:
            found = []
            for node in ET.fromstring(match[0]).iter("node"):
                if node.get("text"):
                    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                    found.append((node.get("text"), (left + right) // 2, (top + bottom) // 2))
            return found
        time.sleep(1)
    raise SystemExit("The screen could not be read")


def screenshot(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def find(pattern, timeout=30, scroll=False):
    deadline = time.time() + timeout
    while True:
        seen = nodes()
        for node in seen:
            if re.fullmatch(pattern, node[0], re.S):
                return node
        if time.time() > deadline:
            screenshot("failure")
            (OUT / "processes.txt").write_text(shell("ps -A", check=False))
            (OUT / "logcat.txt").write_text(shell("logcat -d", check=False))
            raise SystemExit(f"Not found: {pattern}\nOn screen: {[n[0] for n in seen]}")
        if scroll:
            shell("input swipe 500 1500 500 900 300")
        time.sleep(1)


def tap(pattern, **options):
    _, x, y = find(pattern, **options)
    shell(f"input tap {x} {y}")
    time.sleep(1)


def step(message):
    print(f"[check] {message}", flush=True)


def open_app():
    shell(f"am force-stop {APP}")
    shell(f"am start -W -n {APP}/.MainActivity")


def highest_consumption():
    """What Android itself measured for one app, in mAh, after some use on battery.

    Emulators charge all the time, which stops the measurement, and some measure almost nothing.
    """
    shell("dumpsys battery unplug")
    deadline = time.time() + 60
    while True:
        shell("am start -W -n com.android.settings/.Settings")
        time.sleep(5)
        open_app()
        lines = shell("dumpsys batterystats --checkin | grep -F ',l,pwi,uid,'").splitlines()
        highest = max(float(line.split(",")[5]) for line in lines)
        if highest >= 0.05 or time.time() > deadline:
            return highest


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    if shell("getprop ro.boot.qemu") != "1":
        raise SystemExit("Refusing to run: this is not an emulator")
    adb("install", "-r", APK)

    step("without Shizuku")
    open_app()
    find("Dashboard")
    screenshot("1-dashboard")
    enabled = shell("settings get global adb_enabled")
    if enabled != "1":
        raise SystemExit(f"USB debugging should be on, the system says {enabled}")
    find("USB debugging", scroll=True)
    screenshot("1-security")
    tap("Recent crashes", scroll=True)
    tap("Extended access")
    find(r"Shizuku is not installed\.")
    screenshot("2-not-installed")

    step("Shizuku installed but stopped")
    adb("install", "-r", SHIZUKU_APK)
    tap("Refresh")
    find(r"Shizuku is installed but not running\..*")

    step("Shizuku running, permission requested")
    base = shell(f"pm path {SHIZUKU}").removeprefix("package:").removesuffix("base.apk")
    print(shell(f"{base}lib/x86_64/libshizuku.so"))
    if int(shell("getprop ro.build.version.sdk")) >= 37:
        # Shizuku 13.6.0 cannot list apps on Android 17, so it only reaches apps opened after it.
        time.sleep(5)
        open_app()
        tap("Recent crashes", scroll=True)
        tap("Extended access")
    find(r"Shizuku is running\. DroidPilot is not authorized yet\.")
    tap("Allow in Shizuku")
    screenshot("3-permission-dialog")
    tap("(?i)allow all the time")
    find(r"Extended access is active\.")
    screenshot("4-active")

    step("battery consumption per app")
    highest = highest_consumption()
    print(f"Highest consumption according to Android: {highest} mAh")
    tap("Battery")
    find("Consumption per app", scroll=True)
    # The app shows consumption from 0.01 mAh. Close to that limit, both answers are correct.
    expected = r"\d+\.\d+ mAh" if highest >= 0.02 else "None" if highest < 0.005 else r"\d+\.\d+ mAh|None"
    print(f"Shown by DroidPilot: {find(expected, scroll=True)[0]}")
    screenshot("5-battery")
    shell("dumpsys battery reset")

    step("recent crashes")
    shell("am start -W -n com.android.settings/.Settings")
    shell("am crash com.android.settings")
    time.sleep(3)
    open_app()
    tap("Recent crashes", scroll=True)
    find("com.android.settings")
    find(".*shell-induced crash.*")
    screenshot("6-crashes")

    step("Shizuku stops while DroidPilot is open")
    shell("kill $(pidof shizuku_server)")
    find(r"Android restricts this information\..*")
    screenshot("7-stopped")

    step("export a report")
    open_app()
    tap("Create a report", scroll=True)
    tap("Prepare the report")
    find("Save the file")
    screenshot("8-report")
    tap("Save the file")
    find("(?i)save")
    screenshot("9-file-picker")
    tap("(?i)save")
    find(r"Report saved\.")
    names = shell("ls /sdcard/Download /sdcard/Documents").split()
    [name] = [name for name in names if name.startswith("droidpilot-report-")]
    path = shell(f"find /sdcard/Download /sdcard/Documents -name {name}")
    (OUT / name).write_bytes(adb("exec-out", "cat", path))

    if APP in shell("logcat -d -b crash"):
        raise SystemExit("DroidPilot crashed:\n" + shell("logcat -d -b crash")[-6000:])
    step("all checks passed")


main()
