#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p android/screenshots
diagnostics() {
    timeout -k 5s 15s adb logcat -d -v brief > android/logcat.txt 2>&1 || true
    timeout -k 5s 15s adb shell screencap -p /sdcard/startup.png || true
    timeout -k 5s 15s adb pull /sdcard/startup.png android/screenshots/ || true
    timeout -k 5s 15s adb shell uiautomator dump /sdcard/window.xml || true
    timeout -k 5s 15s adb pull /sdcard/window.xml android/ || true
    python3 - <<'PY'
from pathlib import Path
import base64
window = Path('android/window.xml')
if window.exists():
    print('WINDOW_XML ' + window.read_text())
log = Path('android/logcat.txt')
if log.exists():
    lines = [s for s in log.read_text(errors='replace').splitlines()
             if any(x in s for x in ('AndroidRuntime', 'galaxycamera', 'AppWarnings', 'DeprecatedTarget'))]
    print('\n'.join(lines[-100:]))
image = Path('android/screenshots/startup.png')
if image.exists():
    data = base64.b64encode(image.read_bytes()).decode()
    for offset in range(0, len(data), 1000):
        print('SCREENSHOT_DATA ' + data[offset:offset + 1000])
PY
}
trap diagnostics EXIT
adb install --bypass-low-target-sdk-block android/app/build/outputs/apk/debug/app-debug.apk
adb install -t --bypass-low-target-sdk-block android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
timeout -k 10s 120s adb shell am instrument -w kr.choijunhuk.galaxycamera.test/kr.choijunhuk.galaxycamera.SmokeInstrumentation | tee android/smoke.log
grep -q SMOKE_PASS android/smoke.log
adb pull /sdcard/Android/data/kr.choijunhuk.galaxycamera/files/screen-top.png android/screenshots/
adb pull /sdcard/Android/data/kr.choijunhuk.galaxycamera/files/screen-bottom.png android/screenshots/
