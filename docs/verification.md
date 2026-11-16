# Verification

## Acceptance boundaries

| Claim | Evidence required | Status |
| --- | --- | --- |
| Mac entry point and packager have valid Bash syntax | Separate `bash -n` invocation for each | PASS |
| Device selection, backup and restoration behave correctly | 22 isolated fake-ADB tests | PASS |
| Distribution ZIP contains executable entry point | ZIP metadata and byte-content check | PASS |
| Static shell analysis and macOS test/package workflow | GitHub Actions run 43913534686 at 7308096 | PASS |
| Official ADB download works in clean macOS CI state | Real Google download and ADB launch | Pending CI bootstrap step |
| Finder launch on the user's Mac | Downloaded ZIP and double-click | NOT_RUN |
| S23 Ultra accepts and retains setting | Real phone write/read | NOT_RUN |
| Samsung stock camera is silent | Actual photo in vibrate/silent mode | NOT_RUN |
| Original phone behavior is restored | Actual restore and photo | NOT_RUN |
| Behavior survives reboot / One UI update | Device acceptance after each event | NOT_RUN |

No phone was connected during initial development. Tests must never fall through to the host's real ADB. Firmware compatibility remains unknown until tested on the user's phone.

## First device acceptance

Record model, Android / One UI version, security patch date, and region/carrier without publishing the device serial number. Take a baseline photo in the intended ringer mode, apply the setting, reopen Samsung Camera and take a photo. Confirm the actual sound independently of the script message. Restore, reopen Camera and confirm the baseline behavior returns. A settings readback alone cannot pass this checklist.
