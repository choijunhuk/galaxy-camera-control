#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
stage="$(mktemp -d)"
trap 'rm -rf "$stage"' EXIT
cp artifacts/Galaxy-Camera.apk "$stage/"
cp 'Install Galaxy Camera.command' "$stage/"
cp 'Galaxy Camera.command' "$stage/adb-functions.sh"
cp README.md "$stage/"
chmod +x "$stage/Install Galaxy Camera.command"
archive_path="$PWD/artifacts/Galaxy-Camera-First-Install-Mac.zip"
(cd "$stage" && zip -q "$archive_path" ./*)
(cd artifacts && shasum -a 256 Galaxy-Camera.apk Galaxy-Camera-First-Install-Mac.zip > SHA256SUMS-Android.txt)
