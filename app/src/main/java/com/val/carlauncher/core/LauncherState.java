package com.val.carlauncher.core;

/** Immutable snapshot shared by layout, gestures and navigation. */
public final class LauncherState {
    public static final int APPS_PER_PAGE = 8;

    public static int pageCount(int count) {
        return count <= 0 ? 1 : 1 + (count - 1) / APPS_PER_PAGE;
    }

    public static final int PAGE_HOME = 0, PAGE_APPS = 1, PAGE_SETTINGS = 2;
    public static final int SUB_NONE = 0,
            SUB_HOME = 1,
            SUB_PERM = 2,
            SUB_ABOUT = 3,
            SUB_LAUNCHER = 4,
            SUB_BLUETOOTH = 5;
    public final int page, pageFrom, settingsSub, subAnimFrom, appsPage, cardPage;
    public final long pageAnimStart, subAnimStart;

    LauncherState(
            int page, int from, int sub, int previous, int apps, int card, long start, long push) {
        this.page = page;
        pageFrom = from;
        settingsSub = sub;
        subAnimFrom = previous;
        appsPage = apps;
        cardPage = card;
        pageAnimStart = start;
        subAnimStart = push;
    }

    public boolean switching(long now, long duration) {
        return pageFrom != page && now - pageAnimStart < duration;
    }

    public boolean pushing(long now, long duration) {
        return subAnimFrom != settingsSub && now - subAnimStart < duration;
    }
}
