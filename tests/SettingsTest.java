package com.val.carlauncher.ui;

public class SettingsTest {
    private static int checks;

    private static void check(boolean pass, String why) {
        checks++;
        if (!pass) throw new AssertionError(why);
    }

    public static void main(String[] args) {
        float top = SettingRow.top(5, 508);
        check(top - 96 == 16, "header gap");
        check(508 - top - 5 * SettingRow.HEIGHT == 16, "dock gap");
        check(SettingRow.top(4, 508) == 112, "four-row compatibility");
        check(SettingRow.center(top, 2) == 302, "speed toggle center");
        check(SettingRow.center(top, 3) == 378, "media toggle center");
        check(SettingRow.center(top, 4) == 454, "unit center");
        float cx = SettingRow.trackCenter(962);
        check(cx + SettingRow.TRACK_HALF == 934, "right padding");
        check(SettingRow.knob(cx, 1) - SettingRow.knob(cx, 0) == 48, "knob travel");
        SettingRow.Press p = new SettingRow.Press();
        check(SettingRow.tileSlot(2, false) == -1, "hide BT");
        check(SettingRow.tileSlot(3, false) == 2 && SettingRow.tileSlot(5,false) == 4, "compact");
        check(SettingRow.tileSlot(2, true) == 2, "BT position");
        Layout layout = new Layout();
        for (int width : new int[]{1024, 1280, 1920}) {
            layout.update(width, 600);
            for (int i = 0; i < 6; i++) {
                android.graphics.RectF tile = layout.tileBox(i);
                check(tile.left >= 0 && tile.right <= width && tile.top >= 96 && tile.bottom <= 508,
                        "settings grid within viewport");
                if (i % 4 != 0) check(tile.left > layout.tileBox(i - 1).right, "tile gap");
                if (i >= 4) check(tile.top > layout.tileBox(i - 4).bottom, "row gap");
            }
        }
        for (int i = 0; i < 5; i++) {
            p.begin(TapAction.BLUETOOTH_SETTING, i, 300, SettingRow.center(top, i));
            check(p.matches(TapAction.BLUETOOTH_SETTING, i), "bluetooth row");
            check(!p.matches(TapAction.HOME_SETTING, i), "separate home action");
        }
        p.begin(TapAction.HOME_SETTING, 2, 300, 302);
        check(p.matches(TapAction.HOME_SETTING, 2), "pressed state");
        check(!p.move(TapAction.HOME_SETTING, 2, 303, 303), "minor movement");
        check(p.move(TapAction.HOME_SETTING, 3, 303, 304), "cross boundary");
        check(!p.matches(TapAction.HOME_SETTING, 2), "return after exit");
        p.begin(TapAction.HOME_SETTING, 2, 300, 302);
        check(p.move(TapAction.HOME_SETTING, 2, 325, 302), "drag");
        p.begin(TapAction.HOME_SETTING, 2, 300, 302);
        check(!p.matches(TapAction.LAUNCHER_SETTING, 2), "other page");
        p.cancel();
        check(!p.matches(TapAction.HOME_SETTING, 2), "cancel");
        for (String curve : new String[] {"linear", "easeInOutCubic", "easeOutCubic"}) {
            SettingRow row = new SettingRow("test", "key", false);
            row.sync(false);
            check(row.position(10, curve) == 0, "initial off");
            row.toggle(false, 100, 180, curve);
            row.sync(true);
            check(row.running(100), "motion begins");
            float progress = row.position(190, curve);
            check(progress > 0 && progress < 1, "intermediate position");
            row.toggle(true, 190, 180, curve);
            check(row.position(190, curve) == progress, "smooth reversal");
            check(row.position(370, curve) == 0, "back off");
            row.toggle(false, 400, 180, curve);
            check(row.position(580, curve) == 1 && !row.running(580), "finish on");
            row.toggle(true, 600, 180, curve);
            row.toggle(false, 600, 180, curve);
            check(row.position(600, curve) == 1, "same frame double tap");
        }
        SettingRow observed = new SettingRow("test", "key", false);
        observed.observe(false, 0, 180, "linear");
        observed.observe(true, 10, 180, "linear");
        observed.observe(true, 100, 180, "linear");
        check(observed.position(100, "linear") == 0.5f, "redraw must not restart switch");
        observed.observe(false, 100, 180, "linear");
        check(observed.position(190, "linear") == 0, "observed reverse");
        System.out.println("PASS: " + checks + " settings checks");
    }
}
