#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
test_dir="$(mktemp -d)"
trap 'rm -rf "$test_dir"' EXIT
android_jar="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platforms/android-36/android.jar"
javac -cp "$android_jar" -d "$test_dir" android/app/src/main/java/kr/choijunhuk/galaxycamera/{ShutterController,PreferenceBackup}.java android/tests/{ShutterControllerTest,PreferenceBackupTest}.java
java -ea -cp "$test_dir:$android_jar" ShutterControllerTest
java -ea -cp "$test_dir:$android_jar" kr.choijunhuk.galaxycamera.PreferenceBackupTest
