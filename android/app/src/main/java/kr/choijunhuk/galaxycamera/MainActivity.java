package kr.choijunhuk.galaxycamera;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String KEY = "csc_pref_camera_forced_shuttersound_key";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private ShutterController controller;
    private SharedPreferences preferences;
    private TextView status, detail;
    private Button mute, enable, restore, connect;
    private boolean busy, destroyed;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        detail = findViewById(R.id.detail);
        mute = findViewById(R.id.mute);
        enable = findViewById(R.id.enable);
        restore = findViewById(R.id.restore);
        connect = findViewById(R.id.connect);
        TextView device = findViewById(R.id.device);
        device.setText(Build.MODEL + " · Android " + Build.VERSION.RELEASE);
        preferences = getSharedPreferences("shutter-backup", MODE_PRIVATE);
        controller = new ShutterController(new ShutterController.Settings() {
            public String read() {
                try (Cursor row = getContentResolver().query(Settings.System.getUriFor(KEY), new String[]{"value"}, null, null, null)) {
                    if (row == null) throw new IllegalStateException("설정 항목을 읽을 수 없습니다.");
                    if (!row.moveToFirst()) return "missing";
                    if (row.isNull(0)) return "null";
                    String value = row.getString(0);
                    if (!"0".equals(value) && !"1".equals(value)) throw new IllegalStateException("예상하지 못한 설정값입니다.");
                    return value;
                }
            }
            public void write(String value) {
                if (!Settings.System.putString(getContentResolver(), KEY, value)) {
                    throw new IllegalStateException("설정 변경을 거부했습니다. 원래 값 백업은 유지합니다.");
                }
            }
            public void delete() {
                getContentResolver().delete(Settings.System.getUriFor(KEY), null, null);
            }
        }, new PreferenceBackup(preferences));
        mute.setOnClickListener(v -> perform(() -> controller.setSoundEnabled(false), "무음 설정값을 확인했습니다."));
        enable.setOnClickListener(v -> perform(() -> controller.setSoundEnabled(true), "촬영음 켜기 설정값을 확인했습니다."));
        restore.setOnClickListener(v -> perform(controller::restore, "처음 설정으로 복원했습니다."));
        connect.setOnClickListener(v -> openPermissionSettings());
        findViewById(R.id.guide).setOnClickListener(v -> showGuide());
        findViewById(R.id.camera).setOnClickListener(v -> openCamera());
    }

    @Override public void onResume() {
        super.onResume();
        refresh();
    }

    private boolean canWrite() {
        if (Build.VERSION.SDK_INT >= 23) return Settings.System.canWrite(this);
        return checkCallingOrSelfPermission(android.Manifest.permission.WRITE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        if (busy || destroyed) return;
        boolean samsung = "samsung".equalsIgnoreCase(Build.MANUFACTURER);
        boolean allowed = samsung && canWrite();
        setActions(allowed);
        connect.setVisibility(allowed ? View.GONE : View.VISIBLE);
        if (!samsung) {
            status.setText("갤럭시 기기가 아닙니다");
            detail.setText("삼성 기본 카메라용 앱입니다. 이 기기에서는 설정을 변경하지 않습니다.");
            connect.setVisibility(View.GONE);
        } else if (!allowed) {
            status.setText("설정 권한이 필요해요");
            detail.setText("아래 버튼을 눌러 이 앱의 ‘시스템 설정 변경’을 허용해 주세요. Shizuku는 필요하지 않습니다.");
        } else {
            perform(controller::read, null);
        }
    }

    private void setActions(boolean allowed) {
        mute.setEnabled(allowed && !busy);
        mute.setAlpha(mute.isEnabled() ? 1f : 0.38f);
        enable.setEnabled(allowed && !busy);
        restore.setEnabled(allowed && !busy && preferences.contains("original"));
    }

    private interface Operation { String run() throws Exception; }

    private void perform(Operation operation, String message) {
        if (busy || destroyed) return;
        if (!"samsung".equalsIgnoreCase(Build.MANUFACTURER) || !canWrite()) {
            refresh();
            return;
        }
        busy = true;
        setActions(false);
        WORKER.execute(() -> {
            String value = null, error = null;
            try { value = operation.run(); }
            catch (Exception failure) { error = failure.getMessage(); if (error == null) error = failure.getClass().getSimpleName(); }
            String result = value, problem = error;
            main.post(() -> {
                if (destroyed) return;
                busy = false;
                setActions("samsung".equalsIgnoreCase(Build.MANUFACTURER) && canWrite());
                if (problem != null) {
                    status.setText("설정을 확인하지 못했어요");
                    detail.setText(problem + "\n펌웨어에서 차단됐을 수 있습니다. 설정 성공으로 판단하지 마세요.");
                } else {
                    if ("0".equals(result)) status.setText("촬영음 끄기 · 설정값 0");
                    else if ("1".equals(result)) status.setText("촬영음 켜기 · 설정값 1");
                    else status.setText("저장된 설정값 없음");
                    String explanation = "실제 소리는 아직 확인하지 않았습니다. 진동 또는 무음 모드에서 기본 카메라를 다시 열어 촬영해 보세요.";
                    detail.setText(message == null ? explanation : message + "\n" + explanation);
                }
            });
        });
    }

    private void openPermissionSettings() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
            } catch (ActivityNotFoundException failure) {
                new AlertDialog.Builder(this).setMessage("휴대폰 설정 → 앱 → 특별한 접근 → 시스템 설정 변경에서 갤럭시 촬영음을 허용해 주세요.")
                    .setPositiveButton("확인", null).show();
            }
        }
    }

    private void openCamera() {
        Intent camera = getPackageManager().getLaunchIntentForPackage("com.sec.android.app.camera");
        if (camera == null) {
            new AlertDialog.Builder(this).setMessage("삼성 카메라 앱을 직접 열어 촬영음을 확인해 주세요.").setPositiveButton("확인", null).show();
        } else {
            try { startActivity(camera); }
            catch (ActivityNotFoundException failure) { detail.setText("삼성 카메라를 직접 열어 확인해 주세요."); }
        }
    }

    private void showGuide() {
        new AlertDialog.Builder(this).setTitle("추가 앱 없이 사용하기")
            .setMessage("1. Android 14 이상은 첫 설치에 PC의 ADB가 필요합니다.\n2. 시스템 설정 변경 권한을 허용합니다.\n3. 촬영음 끄기 또는 켜기를 누릅니다.\n4. 진동·무음 모드에서 기본 카메라를 다시 열어 확인합니다.\n\n원래 상태로 되돌릴 때는 ‘처음 설정으로 복원’을 누르세요. 앱 삭제·데이터 초기화 전 먼저 복원하세요. One UI 업데이트나 재부팅 후에는 값이 돌아올 수 있습니다.\n\n구형 대상 SDK는 삼성 비공개 설정을 바꾸기 위한 호환 방식이며 실제 S23 Ultra 동작은 아직 확인되지 않았습니다.")
            .setPositiveButton("확인", null).show();
    }

    @Override public void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }
}
