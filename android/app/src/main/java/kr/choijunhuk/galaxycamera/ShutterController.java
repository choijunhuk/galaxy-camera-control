package kr.choijunhuk.galaxycamera;

/** Preserves the first setting until a verified restore succeeds. */
public final class ShutterController {
    public interface Settings {
        String read() throws Exception;
        void write(String value) throws Exception;
        void delete() throws Exception;
    }

    public interface Backup {
        boolean exists();
        String read();
        void save(String value) throws Exception;
        void clear() throws Exception;
    }

    private final Settings settings;
    private final Backup backup;

    public ShutterController(Settings settings, Backup backup) {
        this.settings = settings;
        this.backup = backup;
    }

    public String read() throws Exception {
        return checked(settings.read());
    }

    public String setSoundEnabled(boolean enabled) throws Exception {
        String original = read();
        if (backup.exists()) {
            checked(backup.read());
        } else {
            backup.save(original);
        }
        String desired = enabled ? "1" : "0";
        settings.write(desired);
        if (!desired.equals(read())) {
            throw new IllegalStateException("설정값이 유지되지 않았습니다. 원래 값 백업은 남겨 두었습니다.");
        }
        return desired;
    }

    public String restore() throws Exception {
        if (!backup.exists()) {
            throw new IllegalStateException("저장한 원래 설정이 없습니다.");
        }
        String original = checked(backup.read());
        if ("missing".equals(original)) {
            settings.delete();
        } else {
            settings.write("null".equals(original) ? null : original);
        }
        if (!original.equals(read())) {
            throw new IllegalStateException("복원값이 일치하지 않습니다. 원래 값 백업은 남겨 두었습니다.");
        }
        backup.clear();
        return original;
    }

    private static String checked(String value) {
        if (!"0".equals(value) && !"1".equals(value) && !"null".equals(value) && !"missing".equals(value)) {
            throw new IllegalStateException("예상하지 못한 설정값입니다. 변경 여부를 확인할 수 없습니다.");
        }
        return value;
    }
}
