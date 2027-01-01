package com.val.carlauncher.navigation;

public final class NavigationTest {
    static int count;

    static void check(boolean ok) {
        if (!ok) throw new AssertionError("navigation check " + (count + 1));
        count++;
    }

    public static void main(String[] args) {
        NavigationGate g = new NavigationGate();
        check(!g.ready(true));
        g.resume(true, false);
        check(g.shouldLaunch(true, true, false));
        check(!g.shouldLaunch(false, true, false));
        check(!g.shouldLaunch(true, false, false));
        check(!g.shouldLaunch(true, true, true));
        g.opened();
        check(!g.ready(true));
        g.closed();
        check(!g.ready(true));
        g.allow();
        check(g.ready(true));
        g.suppress();
        check(!g.ready(true));
        g.returningFromCarPlay(true);
        g.pause();
        check(!g.shouldLaunch(true, true, false));
        g.resume(true, false);
        check(g.ready(true));
        g.suppress();
        g.returningFromCarPlay(false);
        g.pause();
        g.resume(false, false);
        check(!g.ready(true));
        g.allow();
        g.pause();
        g.resume(true, true);
        check(!g.ready(true));
        g.allow();
        g.opened();
        g.pause();
        g.resume(true, false);
        check(!g.ready(true));
        g.closed();
        g.allow();
        check(g.blockForProjection(true));
        check(!g.blockForProjection(true));
        g.pause();
        g.resume(true, false);
        g.allow();
        check(!g.shouldLaunch(true, true, false)); // connected even on Home
        check(g.blockForProjection(false));
        check(!g.shouldLaunch(false, true, false)); // still on another tab
        check(g.shouldLaunch(true, true, false));
        g.blockForProjection(true);
        g.pause();
        g.blockForProjection(false);
        g.allow();
        check(!g.ready(true));
        g.resume(true, false);
        check(g.ready(true));
        System.out.println("PASS: " + count + " navigation checks");
    }
}
