#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p artifacts
chmod +x 'Galaxy Camera.command'
cp 'Galaxy Camera.command' artifacts/Galaxy-Camera-Mac.command
zip -j artifacts/Galaxy-Camera-Mac.zip 'Galaxy Camera.command' README.md
(cd artifacts && shasum -a 256 Galaxy-Camera-Mac.command Galaxy-Camera-Mac.zip > SHA256SUMS.txt)
