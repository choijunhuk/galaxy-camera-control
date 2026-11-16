# Verification

## Android app v0.2.0-alpha.1

| Claim | Evidence | Status |
| --- | --- | --- |
| Controller restores 0/1/SQL NULL/absent rows and preserves backup on errors | 13 Java controller scenarios | PASS |
| A failed disk save cannot authorize a later unbacked write | SharedPreferences failure/retry regression; original defect reproduced in a temporary fixture | PASS |
| Mac installer chooses the documented low-target option and does not change shutter settings | 25 Python control/installer tests | PASS |
| Signed APK declares the expected package, target SDK 22 and launcher | Local SDK build and `aapt2 dump badging` | PASS |
| APK requests only WRITE_SETTINGS | `aapt2 dump permissions` | PASS |
| Release APK has a persistent signature and correct ZIP alignment | `apksigner verify`: v1/v2/v3; `zipalign -c 4` | PASS |
| Android Gradle lint/build and API 35 debug APK installation/foreground launch | CI 43948992341 at a7c7541 | PASS |
| First-launch review, off/on labels, reachable restore, non-Samsung write prevention | External UI check in CI 43948992341; notifications denied | PASS |
| Native screen and disabled control clarity | Actual CI screenshot reviewed; visual verdict 94/100 | PASS |
| Exact locally signed release APK installed/launched on a device | Not installed locally; CI runtime used its Gradle debug build of the same app source | NOT_RUN |
| Downloaded Mac installer launches in Finder | User Mac | NOT_RUN |
| S23 Ultra accepts the setting and stock camera is silent/restores | Physical phone | NOT_RUN |
| Android 16 and current One UI permit installation and settings writes | Physical phone | NOT_RUN |

Release certificate SHA-256: `a9594a9e1dbc3aeeba06ce87a780179d92440912138fa0aeb8dcd25fe90698fe`.
The private key/password are local ignored files under `android/.signing/`; they are not distributed. No signing secret was added to GitHub. The local Gradle build could not create its required socket in the sandbox, so the release was built from the same Java/XML with installed Android SDK tools. CI separately validates the Gradle project.

Current Android CI evidence: https://github.com/choijunhuk/galaxy-camera-control/actions/runs/43948992341 . The UI smoke check runs outside the app process, handles the observed Android legacy permission review, and verifies the actual foreground hierarchy and settings remain unchanged on non-Samsung hardware. Release APK SHA-256: `fc3ae999553817dbbf9211d65c97d2c8ba517076433c16d2df15eb491759660c`.

The app uses target SDK 22 intentionally, following the documented upstream compatibility mechanism. Android 14/15 require the ADB installation bypass for low-target APKs. This is not ordinary tap-to-install on current Android. The runtime has no Shizuku dependency, privileged helper process, or network permission. It requires the user's system-settings approval; successful readback does not prove the camera is silent.

## Original Mac tool acceptance boundaries (v0.1.0-alpha.1)

| Claim | Evidence required | Status |
| --- | --- | --- |
| Mac entry point and packager have valid Bash syntax | Separate `bash -n` invocation for each | PASS |
| Device selection, backup and restoration behave correctly | 22 isolated fake-ADB tests | PASS |
| Distribution ZIP contains executable entry point | ZIP metadata and byte-content check | PASS |
| Static shell analysis and macOS test/package workflow | GitHub Actions run 43914065111 at 2b02e25 | PASS |
| Official ADB download works in clean macOS CI state | Run 43914065111: real Google download, ADB launch, expected no-phone result | PASS |
| Finder launch on the user's Mac | Downloaded ZIP and double-click | NOT_RUN |
| S23 Ultra accepts and retains setting | Real phone write/read | NOT_RUN |
| Samsung stock camera is silent | Actual photo in vibrate/silent mode | NOT_RUN |
| Original phone behavior is restored | Actual restore and photo | NOT_RUN |
| Behavior survives reboot / One UI update | Device acceptance after each event | NOT_RUN |

No phone was connected during initial development. Tests must never fall through to the host's real ADB. Firmware compatibility remains unknown until tested on the user's phone.

CI evidence: https://github.com/choijunhuk/galaxy-camera-control/actions/runs/43914065111 . The earlier bootstrap run 43913793183 reproduced a missing synthetic HOME directory in the test environment; 2b02e25 fixed that fixture before the passing run. Downloaded ADB reported version 37.0.1 on Darwin arm64. This does not prove Finder execution on a downloaded, quarantined ZIP or any physical-device behavior.

## First device acceptance

Record model, Android / One UI version, security patch date, and region/carrier without publishing the device serial number. Take a baseline photo in the intended ringer mode, apply the setting, reopen Samsung Camera and take a photo. Confirm the actual sound independently of the script message. Restore, reopen Camera and confirm the baseline behavior returns. A settings readback alone cannot pass this checklist.
