package kr.choijunhuk.galaxycamera;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;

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
            Activity activity = startActivitySync(intent);
            progress("activity started");
            waitForIdleSync();
            progress("activity idle");
            runOnMainSync(() -> {
                if (!"촬영음 끄기".contentEquals(((TextView) activity.findViewById(R.id.mute)).getText())) {
                    throw new AssertionError("Mute control missing");
                }
                if (!"촬영음 켜기".contentEquals(((TextView) activity.findViewById(R.id.enable)).getText())) {
                    throw new AssertionError("Enable control missing");
                }
                if (!"samsung".equalsIgnoreCase(Build.MANUFACTURER) && activity.findViewById(R.id.mute).isEnabled()) {
                    throw new AssertionError("Non-Samsung settings write must be disabled");
                }
            });
            progress("capturing top");
            capture("screen-top.png");
            runOnMainSync(() -> ((ScrollView) activity.findViewById(R.id.root)).fullScroll(View.FOCUS_DOWN));
            waitForIdleSync();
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
