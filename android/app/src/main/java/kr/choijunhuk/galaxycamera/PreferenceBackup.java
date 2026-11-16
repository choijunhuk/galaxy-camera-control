package kr.choijunhuk.galaxycamera;

import android.content.SharedPreferences;

final class PreferenceBackup implements ShutterController.Backup {
    private final SharedPreferences preferences;
    PreferenceBackup(SharedPreferences preferences) { this.preferences = preferences; }
    public boolean exists() { return preferences.contains("original"); }
    public String read() { return preferences.getString("original", "invalid"); }
    public void save(String value) {
        if (!preferences.edit().putString("original", value).commit()) {
            // commit(false) still updates memory; discard it so a retry must save again.
            preferences.edit().remove("original").commit();
            throw new IllegalStateException("원래 값을 저장하지 못해 변경을 중단했습니다.");
        }
    }
    public void clear() {
        if (!preferences.edit().remove("original").commit()) {
            throw new IllegalStateException("설정은 복원했지만 백업 정리를 완료하지 못했습니다.");
        }
    }
}
