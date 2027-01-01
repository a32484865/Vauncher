package com.val.carlauncher.setup;

import com.val.carlauncher.localization.Strings;

public final class SetupLayout {

    public static final int LEFT = 212, RIGHT = 812, ROW_HEIGHT = 64;

    public static int menuTop(int count) {
        // Center short menus between the navigation bar and the bottom of the canvas.
        return count == 2 ? 64 + (600 - 64 - count * ROW_HEIGHT) / 2 : 170;
    }

    public static float rowCenter(int row, int count) {
        return menuTop(count) + (row + 0.5f) * ROW_HEIGHT;
    }

    public static int groupRow(float x, float y, int count) {
        int top = menuTop(count);
        if (x < LEFT || x > RIGHT || y < top || y >= top + ROW_HEIGHT * count) return -1;
        return (int) ((y - top) / ROW_HEIGHT);
    }

    public static int languageRow(float x, float y) {
        return groupRow(x, y, Strings.NAMES.length);
    }
}
