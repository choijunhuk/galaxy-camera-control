#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p android/screenshots
diagnostics() {
    timeout 15s adb logcat -d -v brief > android/logcat.txt 2>&1 || true
    timeout 15s adb shell screencap -p /sdcard/startup.png || true
    timeout 15s adb pull /sdcard/startup.png android/screenshots/ || true
    timeout 15s adb shell uiautomator dump /sdcard/window.xml || true
    timeout 15s adb pull /sdcard/window.xml android/ || true
}
trap diagnostics EXIT
adb install --bypass-low-target-sdk-block android/app/build/outputs/apk/debug/app-debug.apk
adb install -t --bypass-low-target-sdk-block android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
timeout 120s adb shell am instrument -w kr.choijunhuk.galaxycamera.test/kr.choijunhuk.galaxycamera.SmokeInstrumentation | tee android/smoke.log
grep -q SMOKE_PASS android/smoke.log
adb pull /sdcard/Android/data/kr.choijunhuk.galaxycamera/files/screen-top.png android/screenshots/
adb pull /sdcard/Android/data/kr.choijunhuk.galaxycamera/files/screen-bottom.png android/screenshots/
