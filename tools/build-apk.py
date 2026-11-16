#!/usr/bin/env python3
"""Build/sign the dependency-free Android app with the installed SDK tools."""
import hashlib
import os
from pathlib import Path
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android"
SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "Library/Android/sdk"))
TOOLS = SDK / "build-tools/35.0.0"
PLATFORM = SDK / "platforms/android-36/android.jar"
BUILD = ANDROID / "app/build/local-release"
ARTIFACT = ROOT / "artifacts/Galaxy-Camera.apk"
CONFIG = (ANDROID / "app/build.gradle").read_text()


def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)


def main():
    for tool in ("aapt2", "d8", "zipalign", "apksigner"):
        assert (TOOLS / tool).is_file(), f"Missing Android SDK tool: {tool}"
    assert PLATFORM.is_file(), "Install Android SDK platform 36"
    assert (ANDROID / ".signing/release.p12").is_file(), "Release signing key missing"
    if BUILD.exists():
        shutil.rmtree(BUILD)
    BUILD.mkdir(parents=True, exist_ok=True)
    ARTIFACT.parent.mkdir(exist_ok=True)
    for directory in ("generated", "classes", "dex"):
        (BUILD / directory).mkdir(exist_ok=True)
    manifest = ET.parse(ANDROID / "app/src/main/AndroidManifest.xml")
    package = re.search(r"applicationId '([a-z0-9.]+)'", CONFIG).group(1)
    version = re.search(r"versionName '([a-zA-Z0-9.-]+)'", CONFIG).group(1)
    code = re.search(r"versionCode ([0-9]+)", CONFIG).group(1)
    assert re.search(r"targetSdk\s+22\b", CONFIG), "Review compatibility before raising target SDK"
    permissions = [e.get("{http://schemas.android.com/apk/res/android}name")
                   for e in manifest.getroot().findall("uses-permission")]
    assert permissions == ["android.permission.WRITE_SETTINGS"], "Review any new permission"
    manifest.getroot().set("package", package)
    manifest.write(BUILD / "AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
    run(TOOLS / "aapt2", "compile", "--dir", ANDROID / "app/src/main/res", "-o", BUILD / "resources.zip")
    run(TOOLS / "aapt2", "link", "-I", PLATFORM, "--manifest", BUILD / "AndroidManifest.xml",
        "--java", BUILD / "generated", "--min-sdk-version", "22", "--target-sdk-version", "22",
        "--version-code", code, "--version-name", version, "-o", BUILD / "resources.apk",
        "-R", BUILD / "resources.zip", "--auto-add-overlay")
    sources = sorted((ANDROID / "app/src/main/java").rglob("*.java")) + sorted((BUILD / "generated").rglob("*.java"))
    run("javac", "-source", "17", "-target", "17", "-classpath", PLATFORM, "-d", BUILD / "classes", *sources)
    classes = sorted((BUILD / "classes").rglob("*.class"))
    assert classes, "No compiled classes"
    run(TOOLS / "d8", "--lib", PLATFORM, "--min-api", "22", "--output", BUILD / "dex", *classes)
    with ZipFile(BUILD / "resources.apk", "a") as archive:
        for dex in sorted((BUILD / "dex").glob("*.dex")):
            archive.write(dex, dex.name)
    run(TOOLS / "zipalign", "-f", "4", BUILD / "resources.apk", BUILD / "aligned.apk")
    password = "file:" + str(ANDROID / ".signing/password")
    run(TOOLS / "apksigner", "sign", "--ks", ANDROID / ".signing/release.p12", "--ks-key-alias", "galaxy-camera",
        "--ks-pass", password, "--out", ARTIFACT, BUILD / "aligned.apk")
    run(TOOLS / "apksigner", "verify", "--verbose", "--print-certs", ARTIFACT)
    run(TOOLS / "zipalign", "-c", "4", ARTIFACT)
    print(hashlib.sha256(ARTIFACT.read_bytes()).hexdigest() + "  " + ARTIFACT.name)


if __name__ == "__main__":
    main()
