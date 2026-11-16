package kr.choijunhuk.galaxycamera;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public final class PreferenceBackupTest {
    public static void main(String[] args) throws Exception {
        Map<String, String> memory = new HashMap<>();
        boolean[] failDisk = {true};
        SharedPreferences.Editor editor = (SharedPreferences.Editor) Proxy.newProxyInstance(
            PreferenceBackupTest.class.getClassLoader(), new Class<?>[]{SharedPreferences.Editor.class},
            (proxy, method, values) -> {
                if (method.getName().equals("putString")) { memory.put((String) values[0], (String) values[1]); return proxy; }
                if (method.getName().equals("remove")) { memory.remove((String) values[0]); return proxy; }
                if (method.getName().equals("commit")) return !failDisk[0];
                throw new AssertionError(method.getName());
            });
        SharedPreferences preferences = (SharedPreferences) Proxy.newProxyInstance(
            PreferenceBackupTest.class.getClassLoader(), new Class<?>[]{SharedPreferences.class},
            (proxy, method, values) -> {
                if (method.getName().equals("edit")) return editor;
                if (method.getName().equals("contains")) return memory.containsKey(values[0]);
                if (method.getName().equals("getString")) return memory.getOrDefault(values[0], (String) values[1]);
                throw new AssertionError(method.getName());
            });
        String[] setting = {"1"};
        ShutterController controller = new ShutterController(new ShutterController.Settings() {
            public String read() { return setting[0]; }
            public void write(String value) { setting[0] = value; }
            public void delete() { setting[0] = "missing"; }
        }, new PreferenceBackup(preferences));
        for (int retry = 0; retry < 2; retry++) {
            try { controller.setSoundEnabled(false); throw new AssertionError("Must stop on disk failure"); }
            catch (IllegalStateException expected) { }
            assert setting[0].equals("1") : "No write without a durable backup";
            assert !memory.containsKey("original") : "Failed in-memory backup must not authorize a retry";
        }
        failDisk[0] = false;
        controller.setSoundEnabled(false);
        assert setting[0].equals("0");
        assert memory.get("original").equals("1");
        System.out.println("PASS: failed backup and retry cannot change settings; successful retry can");
    }
}
