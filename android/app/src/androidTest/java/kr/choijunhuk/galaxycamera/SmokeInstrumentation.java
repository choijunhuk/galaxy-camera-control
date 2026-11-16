package kr.choijunhuk.galaxycamera;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class SmokeInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            progress("starting activity");
            Intent intent = new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ActivityMonitor monitor = addMonitor(MainActivity.class.getName(), null, false);
            getTargetContext().startActivity(intent);
            Activity activity = null;
            long launchDeadline = android.os.SystemClock.uptimeMillis() + 30000;
            while (activity == null && android.os.SystemClock.uptimeMillis() < launchDeadline) {
                handleStartupDialogs();
                activity = monitor.waitForActivityWithTimeout(500);
            }
            removeMonitor(monitor);
            if (activity == null) throw new AssertionError("MainActivity did not start in 30 seconds");
            Activity launched = activity;
            progress("activity started");
            handleStartupDialogs();
            getUiAutomation().waitForIdle(500, 10000);
            progress("activity idle");
            onMain(() -> {
                if (!launched.hasWindowFocus()) throw new AssertionError("Application window is blocked");
                if (!"촬영음 끄기".contentEquals(((TextView) launched.findViewById(R.id.mute)).getText())) {
                    throw new AssertionError("Mute control missing");
                }
                if (!"촬영음 켜기".contentEquals(((TextView) launched.findViewById(R.id.enable)).getText())) {
                    throw new AssertionError("Enable control missing");
                }
                if (!"samsung".equalsIgnoreCase(Build.MANUFACTURER) && launched.findViewById(R.id.mute).isEnabled()) {
                    throw new AssertionError("Non-Samsung settings write must be disabled");
                }
            });
            progress("capturing top");
            capture("screen-top.png");
            onMain(() -> ((ScrollView) launched.findViewById(R.id.root)).fullScroll(View.FOCUS_DOWN));
            getUiAutomation().waitForIdle(500, 10000);
            capture("screen-bottom.png");
            result.putString("stream", "\nSMOKE_PASS: launcher, controls, manufacturer guard, screenshots\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("stream", "SMOKE_FAIL: " + failure);
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void progress(String message) {
        Bundle status = new Bundle();
        status.putString("stream", "\nSMOKE_STAGE: " + message + "\n");
        sendStatus(0, status);
    }

    private void handleStartupDialogs() {
        AccessibilityNodeInfo root = getUiAutomation().getRootInActiveWindow();
        if (root == null) return;
        try {
            String owner = String.valueOf(root.getPackageName());
            if ("android".equals(owner) && hasText(root, "Quickstep isn't responding")) {
                clickText(root, "Close app");
            } else if ("com.android.permissioncontroller".equals(owner)
                    && hasText(root, "Choose what to allow") && hasText(root, "갤럭시 촬영음")) {
                clickText(root, "CONTINUE");
            } else if ("android".equals(owner) && hasText(root, "older version of Android")) {
                clickText(root, "OK");
            }
        } finally { root.recycle(); }
    }

    private boolean hasText(AccessibilityNodeInfo root, String text) {
        return !root.findAccessibilityNodeInfosByText(text).isEmpty();
    }

    private void clickText(AccessibilityNodeInfo root, String text) {
        for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText(text)) {
            if (text.equalsIgnoreCase(String.valueOf(node.getText())) && node.isClickable() && node.isEnabled()) {
                if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) progress("accepted startup dialog: " + text);
                return;
            }
        }
    }

    private void onMain(Runnable operation) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        new Handler(Looper.getMainLooper()).post(() -> {
            try { operation.run(); }
            catch (Throwable problem) { failure.set(problem); }
            finally { done.countDown(); }
        });
        if (!done.await(10, TimeUnit.SECONDS)) throw new AssertionError("Application main thread did not respond");
        if (failure.get() != null) throw new AssertionError("UI check failed", failure.get());
    }

    private void capture(String name) throws Exception {
        Bitmap screenshot = getUiAutomation().takeScreenshot();
        if (screenshot == null) throw new AssertionError("Screenshot missing");
        File output = new File(getTargetContext().getExternalFilesDir(null), name);
        try (FileOutputStream stream = new FileOutputStream(output)) {
            if (!screenshot.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw new AssertionError("Screenshot encoding failed");
            }
        } finally {
            screenshot.recycle();
        }
    }
}
