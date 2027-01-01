package com.val.carlauncher;

import static com.val.carlauncher.core.LauncherState.*;

import com.val.carlauncher.core.LauncherController;
import com.val.carlauncher.core.LauncherState;
import com.val.carlauncher.setup.SetupState;

public final class StateTest {
    static int count;

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("state check " + (count + 1));
        count++;
    }

    public static void main(String[] args) {
        LauncherController c = new LauncherController();
        LauncherState original = c.state();
        check(original.page == PAGE_HOME);
        c.subpage(SUB_LAUNCHER, 1);
        check(c.state().settingsSub == SUB_NONE);
        c.select(PAGE_SETTINGS, 100, true);
        check(original.page == PAGE_HOME && c.state().pageFrom == PAGE_HOME);
        check(c.state().switching(299, 200) && !c.state().switching(300, 200));
        c.subpage(SUB_PERM, 301);
        check(c.state().pushing(400, 100) && !c.state().pushing(401, 100));
        c.stopTransitions();
        check(c.state().settingsSub == SUB_PERM && !c.state().pushing(401, 1000));
        c.subpage(SUB_NONE, 402);
        check(c.state().subAnimFrom == SUB_PERM);
        c.subpage(SUB_BLUETOOTH, 410);
        check(c.state().settingsSub == SUB_BLUETOOTH);
        c.subpage(SUB_BLUETOOTH + 1, 420);
        check(c.state().settingsSub == SUB_BLUETOOTH);
        c.subpage(SUB_NONE, 430);
        check(c.state().settingsSub == SUB_NONE && c.state().subAnimFrom == SUB_BLUETOOTH);
        c.select(PAGE_APPS, 502, true);
        check(c.state().settingsSub == SUB_NONE && !c.state().pushing(503, 100));
        c.catalogChanged(17);
        c.apps(9);
        check(c.state().appsPage == 2);
        c.catalogChanged(16);
        check(c.state().appsPage == 1);
        c.catalogChanged(0);
        check(c.state().appsPage == 0);
        c.catalogChanged(100);
        c.apps(-1);
        check(c.state().appsPage == 0);
        c.card(2);
        check(c.state().cardPage == 1);
        c.select(PAGE_HOME, 550, false);
        check(c.state().cardPage == 1 && !c.state().switching(550, 500));
        c.card(-1);
        check(c.state().cardPage == 0);
        try {
            c.select(20, 551, true);
            throw new AssertionError("invalid page accepted");
        } catch (IllegalArgumentException expected) {
            check(c.state().page == PAGE_HOME);
        }
        SetupState setup = new SetupState(-9);
        setup.back();
        check(setup.step() == 0 && !setup.finish());
        setup.next();
        setup.next();
        setup = new SetupState(setup.step());
        check(setup.step() == 2);
        for (int i = 0; i < 10; i++) setup.next();
        check(setup.step() == SetupState.LAST);
        check(setup.finish() && !setup.finish());
        setup.back();
        check(setup.finishing() && setup.step() == SetupState.LAST);
        check(new SetupState(99).step() == SetupState.LAST);
        System.out.println("PASS: " + count + " state checks");
    }
}
