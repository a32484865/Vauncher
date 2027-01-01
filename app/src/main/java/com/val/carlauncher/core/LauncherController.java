package com.val.carlauncher.core;

import static com.val.carlauncher.core.LauncherState.*;

public final class LauncherController {

    private LauncherState current =
            new LauncherState(PAGE_HOME, PAGE_HOME, SUB_NONE, SUB_NONE, 0, 0, 0, 0);
    private int lastAppPage;

    public LauncherState state() {
        return current;
    }

    public void select(int target, long now, boolean animate) {
        if (target < PAGE_HOME || target > PAGE_SETTINGS)
            throw new IllegalArgumentException("page");
        current =
                new LauncherState(
                        target,
                        animate ? current.page : target,
                        SUB_NONE,
                        SUB_NONE,
                        current.appsPage,
                        current.cardPage,
                        now,
                        0);
    }

    public void subpage(int sub, long now) {
        if (current.page != PAGE_SETTINGS || sub < 0 || sub > SUB_BLUETOOTH) return;
        current =
                new LauncherState(
                        current.page,
                        current.page,
                        sub,
                        current.settingsSub,
                        current.appsPage,
                        current.cardPage,
                        current.pageAnimStart,
                        now);
    }

    public void stopTransitions() {
        LauncherState s = current;
        current =
                new LauncherState(
                        s.page, s.page, s.settingsSub, s.settingsSub, s.appsPage, s.cardPage, 0, 0);
    }

    public void catalogChanged(int count) {
        lastAppPage = pageCount(count) - 1;
        apps(current.appsPage);
    }

    public void apps(int index) {
        update(Math.min(lastAppPage, Math.max(0, index)), current.cardPage);
    }

    public void card(int index) {
        update(current.appsPage, Math.max(0, Math.min(1, index)));
    }

    private void update(int apps, int card) {
        LauncherState s = current;
        if (s.appsPage != apps || s.cardPage != card)
            current =
                    new LauncherState(
                            s.page,
                            s.pageFrom,
                            s.settingsSub,
                            s.subAnimFrom,
                            apps,
                            card,
                            s.pageAnimStart,
                            s.subAnimStart);
    }
}
