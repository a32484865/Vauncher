package com.val.carlauncher.startup;

public final class WakeGate {
    private boolean interrupted;
    private long off = -1;
    private long lastWake = -100000;

    public static boolean homeShown(boolean resumed, boolean focus, boolean visible, boolean map) {
        return visible && ((resumed && focus) || map);
    }

    public void sleep(long now) {
        sleep(now, false);
    }

    public void sleep(long now, boolean hadRetries) {
        // DisplayManager and SCREEN_OFF can report the same event.
        if (off < 0) off = now;
        interrupted |= hadRetries;
    }

    public boolean asleep() {
        return off >= 0;
    }

    public boolean wake(long now) {
        long start = off;
        off = -1;
        if (start < 0 && now - lastWake < 10000) return false;
        boolean should = interrupted || start < 0 || now - start >= 3000;
        interrupted = false;
        lastWake = now;
        return should;
    }
}
