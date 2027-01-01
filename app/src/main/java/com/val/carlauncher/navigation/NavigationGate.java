package com.val.carlauncher.navigation;

/** Main-thread policy. Delayed requests recheck live eligibility before launching. */
final class NavigationGate {
    private boolean resumed, windowOpen, suppressed, restore;

    private boolean blocked;

    boolean blockForProjection(boolean value) {
        if (blocked == value) return false;
        blocked = value;
        return true;
    }

    boolean blocked() { return blocked; }

    void resume(boolean home, boolean carPending) {
        resumed = true;
        if (restore && home) suppressed = false;
        restore = false;
        if (carPending) suppressed = true;
    }

    void pause() {
        resumed = false;
    }

    void opened() {
        windowOpen = true;
    }

    void closed() {
        windowOpen = false;
        suppressed = true;
    }

    void suppress() {
        suppressed = true;
    }

    void returningFromCarPlay(boolean home) {
        restore = home;
    }

    void allow() {
        suppressed = false;
    }

    boolean ready(boolean eligible) {
        return !blocked && resumed && eligible && !windowOpen && !suppressed;
    }

    boolean shouldLaunch(boolean eligible, boolean focused, boolean carPending) {
        return ready(eligible) && focused && !carPending;
    }
}
