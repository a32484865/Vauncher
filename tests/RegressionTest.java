package com.val.carlauncher;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.setup.SetupLayout;
import com.val.carlauncher.startup.WakeGate;

public final class RegressionTest {
    private static int checks;

    private static void check(boolean result) {
        if (!result) throw new AssertionError("Regression " + (checks + 1));
        checks++;
    }

    public static void main(String[] args) {
        check(Strings.CODES.length == 2 && Strings.NAMES.length == 2);
        Strings.set("en");
        check(Strings.name().equals("繁體中文"));
        check(Strings.code().equals("zh-TW"));
        Strings.set("zh-CN");
        check(Strings.name().equals("简体中文"));
        check(Strings.t("設定").equals("设置"));
        Strings.set(null);
        check(Strings.index() == 0);
        for (String language : Strings.CODES) {
            Strings.set(language);
            check("繁體中文".equals(Strings.t(Strings.NAMES[0])));
            check("简体中文".equals(Strings.t(Strings.NAMES[1])));
        }
        Strings.set(null);
        for (int rows : new int[] {2, 3, 5}) {
            int top = rows == 2 ? 268 : 170;
            check(SetupLayout.menuTop(rows) == top);
            check(SetupLayout.groupRow(211, top, rows) == -1);
            check(SetupLayout.groupRow(813, top, rows) == -1);
            for (int row = 0; row < rows; row++) {
                check(SetupLayout.rowCenter(row, rows) == top + 32 + row * 64);
                check(SetupLayout.groupRow(512, top + row * 64 - 0.01f, rows) == row - 1);
            }
            for (int y = 0; y < 600; y++) {
                int expected = y < top || y >= top + rows * 64 ? -1 : (y - top) / 64;
                check(SetupLayout.groupRow(212, y, rows) == expected);
                check(SetupLayout.groupRow(812, y, rows) == expected);
                if (rows == 2) check(SetupLayout.languageRow(512, y) == expected);
            }
        }
        WakeGate gate = new WakeGate();
        gate.sleep(10000, false);
        check(gate.wake(20000));
        gate.sleep(20500, true);
        gate.sleep(20503, false);
        check(gate.wake(21500));
        check(!gate.wake(21600));
        gate.sleep(23000, false);
        check(!gate.wake(24000));
        gate.sleep(25000, true);
        check(gate.wake(25100));
        check(!gate.wake(25101));
        System.out.println("PASS: " + checks + " regression checks including menu hit tests");
    }
}
