# Verification

## Acceptance boundaries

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
