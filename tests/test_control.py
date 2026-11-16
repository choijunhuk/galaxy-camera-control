"""Run the real Bash entry point against an isolated fake ADB, never a phone."""
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "Galaxy Camera.command"
FAKE_ADB = r'''#!/usr/bin/env python3
import json, os, sys
from pathlib import Path
p = Path(os.environ["FAKE_DEVICE"])
s = json.loads(p.read_text())
a = sys.argv[1:]
if a == ["devices"]:
    print("List of devices attached")
    for serial, status in s["devices"]:
        print(serial + "\t" + status)
    sys.exit(0)
assert a[:2] == ["-s", os.environ.get("EXPECTED_SERIAL", "S23TEST")], a
if a[2] == "install":
    s["install"] = a[3:]
    p.write_text(json.dumps(s))
    if s.get("install_reject"):
        sys.exit(1)
    print("Success")
    sys.exit(0)
assert a[2] == "shell", a
a = a[3:]
if a[:1] == ["getprop"]:
    print({"ro.product.manufacturer": s.get("manufacturer", "samsung"),
           "ro.product.model": "SM-S918N", "ro.build.version.release": "15",
           "ro.build.version.sdk": s.get("sdk", "35")}[a[1]])
elif a == ["am", "get-current-user"]:
    print(s.get("user", "0"))
elif a[:2] == ["am", "start"]:
    s["launched"] = True
    p.write_text(json.dumps(s))
else:
    assert a[:3] == ["settings", "--user", s.get("user", "0")], a
    assert a[4:6] == ["system", "csc_pref_camera_forced_shuttersound_key"], a
    op = a[3]
    if op == "get":
        print(s["value"])
    else:
        s.setdefault("writes", []).append(a)
        if not s.get("reject") and not s.get("silent_reject"):
            s["value"] = a[6] if op == "put" else "null"
        p.write_text(json.dumps(s))
        if s.get("reject"):
            print("SecurityException", file=sys.stderr)
            sys.exit(1)
'''


class ControlTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.adb = self.root / "adb"
        self.adb.write_text(FAKE_ADB)
        self.adb.chmod(0o700)
        self.device = self.root / "device.json"
        self.state = self.root / "state"
        self.data = {"devices": [["S23TEST", "device"]], "value": "1"}
        self.save()
        self.env = dict(os.environ, ADB=str(self.adb), FAKE_DEVICE=str(self.device),
                        GALAXY_CAMERA_STATE_DIR=str(self.state))

    def save(self):
        self.device.write_text(json.dumps(self.data))

    def snapshot(self):
        return json.loads(self.device.read_text())

    def run_control(self, *args, ok=True, input_text=None):
        result = subprocess.run(["bash", str(SCRIPT), *args], env=self.env,
                                input=input_text, capture_output=True, text=True, timeout=10)
        if ok:
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        else:
            self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
        return result.stdout + result.stderr

    def backup(self, user="0"):
        identity = f"S23TEST:{user}".encode().hex()
        return self.state / "backups" / identity

    def assert_no_writes(self):
        self.assertEqual(self.snapshot().get("writes", []), [])

    def test_status_does_not_mutate(self):
        self.assertIn("촬영음 강제값", self.run_control("status"))
        self.assert_no_writes()
        self.assertFalse(self.state.exists())

    def test_mute_and_restore_original(self):
        self.assertIn("실제 무음 성공은 아직 확인되지 않았습니다", self.run_control("mute"))
        self.assertEqual(self.snapshot()["value"], "0")
        self.assertEqual(self.backup().read_text(), "1\n")
        self.run_control("restore")
        self.assertEqual(self.snapshot()["value"], "1")
        self.assertFalse(self.backup().exists())

    def test_repeated_mute_preserves_first_backup(self):
        self.run_control("mute")
        self.run_control("mute")
        self.assertEqual(self.backup().read_text(), "1\n")
        self.run_control("restore")
        self.assertEqual(self.snapshot()["value"], "1")

    def test_missing_key_is_deleted_on_restore(self):
        self.data["value"] = "null"
        self.save()
        self.run_control("mute")
        self.run_control("restore")
        self.assertEqual(self.snapshot()["value"], "null")
        self.assertEqual(self.snapshot()["writes"][-1][3], "delete")

    def test_original_zero_is_preserved(self):
        self.data["value"] = "0"
        self.save()
        self.run_control("mute")
        self.run_control("restore")
        self.assertEqual(self.snapshot()["value"], "0")

    def test_rejected_write_keeps_backup(self):
        self.data["reject"] = True
        self.save()
        self.assertIn("거부", self.run_control("mute", ok=False))
        self.assertEqual(self.backup().read_text(), "1\n")

    def test_silent_rejection_is_not_success(self):
        self.data["silent_reject"] = True
        self.save()
        output = self.run_control("mute", ok=False)
        self.assertIn("유지되지", output)
        self.assertNotIn("다시 읽기 확인 완료", output)
        self.assertTrue(self.backup().exists())

    def test_restore_failure_keeps_backup(self):
        self.run_control("mute")
        self.data = self.snapshot()
        self.data["reject"] = True
        self.save()
        self.run_control("restore", ok=False)
        self.assertTrue(self.backup().exists())

    def test_silent_restore_failure_keeps_backup(self):
        self.run_control("mute")
        self.data = self.snapshot()
        self.data["silent_reject"] = True
        self.save()
        self.assertIn("일치하지", self.run_control("restore", ok=False))
        self.assertTrue(self.backup().exists())

    def test_restore_without_backup_refuses_to_guess(self):
        self.run_control("restore", ok=False)
        self.assert_no_writes()

    def test_corrupt_backup_does_not_write(self):
        self.backup().parent.mkdir(parents=True)
        self.backup().write_text("unexpected\n")
        self.run_control("restore", ok=False)
        self.assert_no_writes()

    def test_corrupt_backup_blocks_new_mute(self):
        self.backup().parent.mkdir(parents=True)
        self.backup().write_text("unexpected\n")
        self.run_control("mute", ok=False)
        self.assert_no_writes()

    def test_unknown_setting_refuses_mutation(self):
        self.data["value"] = "Permission denied"
        self.save()
        self.run_control("mute", ok=False)
        self.assert_no_writes()

    def test_unauthorized_device_shows_unlock_instruction(self):
        self.data["devices"][0][1] = "unauthorized"
        self.save()
        self.assertIn("잠금을 해제", self.run_control("mute", ok=False))
        self.assert_no_writes()

    def test_no_devices(self):
        self.data["devices"] = []
        self.save()
        self.run_control("mute", ok=False)
        self.assert_no_writes()

    def test_multiple_devices_require_selection(self):
        self.data["devices"].append(["SECOND", "device"])
        self.save()
        self.assertIn("--serial", self.run_control("mute", ok=False))
        self.assert_no_writes()
        self.run_control("--serial", "S23TEST", "mute")

    def test_other_manufacturer_refused(self):
        self.data["manufacturer"] = "Google"
        self.save()
        self.run_control("mute", ok=False)
        self.assert_no_writes()

    def test_secondary_user_has_distinct_backup(self):
        self.data["user"] = "10"
        self.save()
        self.run_control("mute")
        self.assertTrue(self.backup(user="10").exists())
        self.assertFalse(self.backup().exists())

    def test_existing_lock_is_not_removed(self):
        lock = Path(str(self.backup()) + ".lock")
        lock.mkdir(parents=True)
        self.run_control("mute", ok=False)
        self.assertTrue(lock.exists())
        self.assert_no_writes()

    def test_menu_status_option_is_read_only(self):
        self.run_control(input_text="3\n\n")
        self.assert_no_writes()

    def test_bad_arguments_fail_before_device_access(self):
        self.run_control("--serial", ok=False)
        self.run_control("mute", "restore", ok=False)
        self.run_control("unknown", ok=False)
        self.assert_no_writes()

    def test_help_does_not_need_adb(self):
        self.env["ADB"] = "/missing/adb"
        self.assertIn("사용법", self.run_control("--help"))

    def run_installer(self, ok=True):
        import shutil
        installer = self.root / "Install Galaxy Camera.command"
        shutil.copy(ROOT / installer.name, installer)
        shutil.copy(SCRIPT, self.root / "adb-functions.sh")
        (self.root / "Galaxy-Camera.apk").write_bytes(b"fake APK, never installed on a real device")
        result = subprocess.run(["bash", str(installer)], env=self.env, input="\n",
                                capture_output=True, text=True, timeout=10)
        if ok:
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        else:
            self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
        return result

    def test_installer_android_15_uses_documented_flag(self):
        self.run_installer()
        self.assertIn("--bypass-low-target-sdk-block", self.snapshot()["install"])
        self.assertIn("-r", self.snapshot()["install"])
        self.assertTrue(self.snapshot()["launched"])
        self.assert_no_writes()

    def test_installer_android_13_has_no_bypass_flag(self):
        self.data["sdk"] = "33"
        self.save()
        self.run_installer()
        self.assertNotIn("--bypass-low-target-sdk-block", self.snapshot()["install"])
        self.assert_no_writes()

    def test_failed_install_does_not_launch_app(self):
        self.data["install_reject"] = True
        self.save()
        self.run_installer(ok=False)
        self.assertFalse(self.snapshot().get("launched", False))
        self.assert_no_writes()


if __name__ == "__main__":
    unittest.main()
