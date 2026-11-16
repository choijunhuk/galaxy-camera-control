import kr.choijunhuk.galaxycamera.ShutterController;

public final class ShutterControllerTest {
    static final class Store implements ShutterController.Settings, ShutterController.Backup {
        String value = "1", original;
        boolean reject, ignore, failSave, unexpectedReadback;
        int writes;
        public String read() { return value; }
        public void write(String next) {
            if (reject) throw new IllegalStateException("denied");
            writes++;
            if (!ignore) value = unexpectedReadback ? "unexpected" : (next == null ? "null" : next);
        }
        public void delete() { writes++; if (!ignore) value = "missing"; }
        public boolean exists() { return original != null; }
        public void save(String next) {
            if (failSave) throw new IllegalStateException("disk full");
            original = next;
        }
        public void clear() { original = null; }
    }

    static ShutterController controller(Store store) {
        return new ShutterController(store, new ShutterController.Backup() {
            public boolean exists() { return store.exists(); }
            public String read() { return store.original; }
            public void save(String value) { store.save(value); }
            public void clear() { store.clear(); }
        });
    }

    interface Checked { void run() throws Exception; }
    static void fails(Checked action) throws Exception {
        try { action.run(); } catch (IllegalStateException expected) { return; }
        throw new AssertionError("Expected rejection");
    }

    public static void main(String[] args) throws Exception {
        int cases = 0;
        for (String initial : new String[]{"0", "1", "null", "missing"}) {
            Store s = new Store(); s.value = initial;
            ShutterController c = controller(s);
            assert "0".equals(c.setSoundEnabled(false));
            assert initial.equals(s.original);
            c.setSoundEnabled(true); c.setSoundEnabled(false);
            assert initial.equals(s.original);
            assert initial.equals(c.restore());
            assert !s.exists();
            cases++;
        }
        Store s = new Store(); ShutterController c = controller(s);
        fails(c::restore); assert s.writes == 0; cases++;
        s.value = "unexpected";
        fails(() -> c.setSoundEnabled(false)); assert s.writes == 0; cases++;
        s.value = "1"; s.original = "corrupt";
        fails(() -> c.setSoundEnabled(false)); assert s.writes == 0; cases++;
        fails(c::restore); assert s.writes == 0; cases++;
        s.original = null; s.failSave = true;
        fails(() -> c.setSoundEnabled(false)); assert s.writes == 0; cases++;
        s.failSave = false; s.reject = true;
        fails(() -> c.setSoundEnabled(false)); assert "1".equals(s.original); cases++;
        s.reject = false; s.ignore = true;
        fails(() -> c.setSoundEnabled(false)); assert "1".equals(s.original); cases++;
        s.ignore = false; c.setSoundEnabled(false); s.ignore = true;
        fails(c::restore); assert "1".equals(s.original); cases++;
        s.ignore = false; s.unexpectedReadback = true;
        try { c.setSoundEnabled(true); throw new AssertionError("Expected unexpected readback failure"); }
        catch (IllegalStateException expected) { assert expected.getMessage().contains("변경 여부를 확인할 수 없습니다"); }
        assert s.value.equals("unexpected"); assert s.original.equals("1"); cases++;
        System.out.println("PASS: " + cases + " controller cases");
    }
}
