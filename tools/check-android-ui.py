#!/usr/bin/env python3
"""Check the actual foreground app from outside its legacy permission-review process."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "kr.choijunhuk.galaxycamera"
KEY = "csc_pref_camera_forced_shuttersound_key"


def adb(*args):
    return subprocess.check_output(["adb", *args], text=True, timeout=20).strip()


def window():
    adb("shell", "uiautomator", "dump", "/sdcard/check-window.xml")
    return ET.fromstring(adb("shell", "cat", "/sdcard/check-window.xml"))


def tap(node):
    numbers = list(map(int, re.findall(r"\d+", node.get("bounds", ""))))
    assert len(numbers) == 4, "Missing click bounds"
    adb("shell", "input", "tap", str((numbers[0] + numbers[2]) // 2), str((numbers[1] + numbers[3]) // 2))


def click_text(nodes, text):
    for node in nodes:
        if node.get("text", "").casefold() == text.casefold() and node.get("clickable") == "true":
            tap(node)
            print("STARTUP: " + text, flush=True)
            return True
    return False


def capture(name):
    adb("shell", "screencap", "-p", "/sdcard/check-screen.png")
    adb("pull", "/sdcard/check-screen.png", "android/screenshots/" + name)


def main():
    Path("android/screenshots").mkdir(parents=True, exist_ok=True)
    baseline = adb("shell", "settings", "get", "system", KEY)
    adb("shell", "am", "start", "-n", PACKAGE + "/.MainActivity")
    deadline = time.monotonic() + 75
    relaunches = 0
    while time.monotonic() < deadline:
        root = window()
        nodes = list(root.iter("node"))
        texts = " ".join(n.get("text", "") for n in nodes)
        owners = {n.get("package") for n in nodes}
        controls = {n.get("resource-id"): n for n in nodes}
        if PACKAGE + ":id/status" in controls and PACKAGE in owners:
            break
        if "Quickstep isn't responding" in texts:
            assert click_text(nodes, "Close app"), "Cannot dismiss emulator launcher ANR"
        elif "Choose what to allow" in texts and "갤럭시 촬영음" in texts:
            switches = [n for n in nodes if n.get("class", "").endswith("Switch") and n.get("checked") == "true"]
            if "Notifications" in texts and switches:
                tap(switches[0])
                print("STARTUP: notification option disabled", flush=True)
            else:
                assert click_text(nodes, "CONTINUE"), "Cannot finish legacy permission review"
        elif "Denying permission may cause" in texts and "com.android.permissioncontroller" in owners:
            assert click_text(nodes, "DON’T ALLOW ANYWAY"), "Cannot confirm denying unused notifications"
        elif "older version of Android" in texts:
            assert click_text(nodes, "OK"), "Cannot acknowledge legacy target notice"
        elif "com.android.launcher3" in owners and relaunches < 3:
            adb("shell", "am", "start", "-n", PACKAGE + "/.MainActivity")
            relaunches += 1
        time.sleep(0.5)
    else:
        raise AssertionError("Application did not become the foreground window")
    assert controls[PACKAGE + ":id/mute"].get("text") == "촬영음 끄기"
    assert controls[PACKAGE + ":id/enable"].get("text") == "촬영음 켜기"
    if adb("shell", "getprop", "ro.product.manufacturer").casefold() != "samsung":
        assert controls[PACKAGE + ":id/mute"].get("enabled") == "false"
        assert controls[PACKAGE + ":id/enable"].get("enabled") == "false"
        tap(controls[PACKAGE + ":id/mute"])
        assert adb("shell", "settings", "get", "system", KEY) == baseline, "Unsupported device changed settings"
    capture("screen-top.png")
    bounds = list(map(int, re.findall(r"\d+", nodes[0].get("bounds", ""))))
    width, height = bounds[2], bounds[3]
    adb("shell", "input", "swipe", str(width // 2), str(height * 4 // 5), str(width // 2), str(height // 3), "300")
    bottom = list(window().iter("node"))
    assert any(n.get("resource-id") == PACKAGE + ":id/restore" for n in bottom), "Restore control not reachable"
    capture("screen-bottom.png")
    print("SMOKE_PASS: foreground app, controls, unsupported-device guard, screenshots", flush=True)


if __name__ == "__main__":
    main()
