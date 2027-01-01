package com.val.carlauncher.ui;

import android.graphics.Color;

/**
 * Central theme definition. All colours used by the launcher live here so a new theme only needs to
 * change this file (or, later, load values from a theme file). The default theme is the iOS 6
 * skeuomorphic hybrid style.
 */
final class Theme {
    private Theme() {}

    static String NAME = "iOS 6 Style";
    static boolean useImages = true;

    // Chrome
    static int STATUS_BAR_TOP = Color.rgb(86, 112, 148);
    static int STATUS_BAR_BOTTOM = Color.rgb(58, 82, 116);
    static int NAV_BAR_0 = Color.rgb(205, 218, 233);
    static int NAV_BAR_1 = Color.rgb(158, 180, 205);
    static int NAV_BAR_2 = Color.rgb(128, 154, 186);
    static int NAV_BAR_3 = Color.rgb(102, 130, 164);
    static int NAV_BAR_LINE = Color.rgb(52, 72, 98);
    static int TITLE_SHADOW = Color.rgb(70, 92, 120);
    static int TAB_BAR_0 = Color.rgb(72, 72, 76);
    static int TAB_BAR_1 = Color.rgb(42, 42, 46);
    static int TAB_BAR_2 = Color.rgb(24, 24, 28);
    static int TAB_BAR_3 = Color.rgb(8, 8, 10);
    static int PILL_0 = Color.rgb(110, 113, 120);
    static int PILL_1 = Color.rgb(58, 60, 66);
    static int PILL_2 = Color.rgb(32, 33, 38);

    // Text
    static int TEXT_PRIMARY = Color.WHITE;
    static int TEXT_SECONDARY = Color.rgb(188, 208, 230);
    static int TEXT_MUTED = Color.rgb(198, 212, 228);
    static int TAB_INACTIVE = Color.rgb(158, 158, 162);
    static int TAB_LABEL_INACTIVE = Color.rgb(168, 168, 172);
    static int ACCENT = Color.rgb(92, 190, 255);
    static int ACCENT_LIGHT = Color.rgb(140, 225, 255);

    // Cards / tiles
    static int CARD_0 = Color.rgb(72, 86, 104);
    static int CARD_1 = Color.rgb(46, 58, 74);
    static int CARD_2 = Color.rgb(28, 37, 50);
    static int TILE_0 = Color.rgb(96, 116, 142);
    static int TILE_1 = Color.rgb(62, 80, 102);
    static int TILE_2 = Color.rgb(40, 54, 72);
    static float CARD_RADIUS = 18f;
    static float TILE_RADIUS = 18f;

    // Navigation panel (deep blue)
    static int NAV_PANEL_TOP = Color.rgb(36, 66, 112);
    static int NAV_PANEL_BOTTOM = Color.rgb(20, 42, 78);
    static int NAV_BUTTON_TOP = Color.rgb(86, 170, 250);
    static int NAV_BUTTON_BOTTOM = Color.rgb(24, 110, 220);

    // Grouped list (permission / about pages)
    static int LIST_TOP = Color.rgb(253, 253, 255);
    static int LIST_BOTTOM = Color.rgb(232, 236, 242);
    static int LIST_LABEL = Color.rgb(28, 34, 44);
    static int LIST_VALUE = Color.rgb(96, 108, 126);
    static int LIST_CHEVRON = 0xFF96A0B0;
    static int LIST_PRESSED = 0x302985FF;
    static int SWITCH_ON_TOP = 0xFF56AAFA;
    static int SWITCH_ON_BOTTOM = 0xFF186EDC;
    static int SWITCH_OFF_TOP = 0xFFC4CAD2;
    static int SWITCH_OFF_BOTTOM = 0xFF949CA8;
    static int SWITCH_KNOB_TOP = 0xFFFFFFFF;
    static int SWITCH_KNOB_BOTTOM = 0xFFD0D8E2;
    static int SWITCH_ON_TEXT = 0xFFFFFFFF;
    static int SWITCH_OFF_TEXT = 0xFF354254;
    static int LIST_BORDER = 0x781E2838;
    static int SWITCH_BORDER = 0xA0141C28;
    static int SWITCH_KNOB_BORDER = 0xB46E7A8A;
    static int LIST_SEPARATOR = Color.rgb(190, 198, 210);

    // Status
    static int OK = Color.rgb(46, 140, 240);
    static int ERROR = Color.rgb(222, 56, 44);
    static int BT_CONNECTED = Color.rgb(92, 190, 255);
    static int BT_DISCONNECTED = Color.rgb(150, 158, 168);
    static int LETTERBOX = Color.rgb(30, 39, 51);

    static void apply(String name) {
        // Restore every default before applying a partial palette.
        STATUS_BAR_TOP = Color.rgb(86, 112, 148);
        STATUS_BAR_BOTTOM = Color.rgb(58, 82, 116);
        NAV_BAR_0 = Color.rgb(205, 218, 233);
        NAV_BAR_1 = Color.rgb(158, 180, 205);
        NAV_BAR_2 = Color.rgb(128, 154, 186);
        NAV_BAR_3 = Color.rgb(102, 130, 164);
        NAV_BAR_LINE = Color.rgb(52, 72, 98);
        TITLE_SHADOW = Color.rgb(70, 92, 120);
        TAB_BAR_0 = Color.rgb(72, 72, 76);
        TAB_BAR_1 = Color.rgb(42, 42, 46);
        TAB_BAR_2 = Color.rgb(24, 24, 28);
        TAB_BAR_3 = Color.rgb(8, 8, 10);
        PILL_0 = Color.rgb(110, 113, 120);
        PILL_1 = Color.rgb(58, 60, 66);
        PILL_2 = Color.rgb(32, 33, 38);
        TEXT_SECONDARY = Color.rgb(188, 208, 230);
        TEXT_MUTED = Color.rgb(198, 212, 228);
        TAB_INACTIVE = Color.rgb(158, 158, 162);
        TAB_LABEL_INACTIVE = Color.rgb(168, 168, 172);
        ACCENT = Color.rgb(92, 190, 255);
        ACCENT_LIGHT = Color.rgb(140, 225, 255);
        CARD_0 = Color.rgb(72, 86, 104);
        CARD_1 = Color.rgb(46, 58, 74);
        CARD_2 = Color.rgb(28, 37, 50);
        TILE_0 = Color.rgb(96, 116, 142);
        TILE_1 = Color.rgb(62, 80, 102);
        TILE_2 = Color.rgb(40, 54, 72);
        NAV_PANEL_TOP = Color.rgb(36, 66, 112);
        NAV_PANEL_BOTTOM = Color.rgb(20, 42, 78);
        NAV_BUTTON_TOP = Color.rgb(86, 170, 250);
        NAV_BUTTON_BOTTOM = Color.rgb(24, 110, 220);
        LIST_TOP = Color.rgb(253, 253, 255);
        LIST_BOTTOM = Color.rgb(232, 236, 242);
        LIST_LABEL = Color.rgb(28, 34, 44);
        LIST_VALUE = Color.rgb(96, 108, 126);
        LIST_CHEVRON = 0xFF96A0B0;
        LIST_PRESSED = 0x302985FF;
        SWITCH_ON_TOP = 0xFF56AAFA;
        SWITCH_ON_BOTTOM = 0xFF186EDC;
        SWITCH_OFF_TOP = 0xFFC4CAD2;
        SWITCH_OFF_BOTTOM = 0xFF949CA8;
        SWITCH_KNOB_TOP = 0xFFFFFFFF;
        SWITCH_KNOB_BOTTOM = 0xFFD0D8E2;
        SWITCH_ON_TEXT = 0xFFFFFFFF;
        SWITCH_OFF_TEXT = 0xFF354254;
        LIST_BORDER = 0x781E2838;
        SWITCH_BORDER = 0xA0141C28;
        SWITCH_KNOB_BORDER = 0xB46E7A8A;
        LIST_SEPARATOR = Color.rgb(190, 198, 210);
        OK = Color.rgb(46, 140, 240);
        ERROR = Color.rgb(222, 56, 44);
        BT_CONNECTED = Color.rgb(92, 190, 255);
        BT_DISCONNECTED = Color.rgb(150, 158, 168);
        LETTERBOX = Color.rgb(30, 39, 51);
        ACCENT_SELECTED = Color.rgb(64, 156, 255);
        TAB_INACTIVE_ICON = Color.rgb(170, 170, 175);
        BACK_BUTTON = Color.rgb(96, 122, 156);
        BACK_BUTTON_LINE = Color.rgb(52, 72, 98);
        SPEED_CARD_0 = Color.rgb(96, 108, 122);
        SPEED_CARD_1 = Color.rgb(62, 74, 90);
        SPEED_CARD_2 = Color.rgb(38, 48, 62);
        LCD_TOP = Color.rgb(16, 22, 30);
        LCD_BOTTOM = Color.rgb(8, 12, 18);
        BG_TOP = Color.rgb(64, 76, 92);
        BG_BOTTOM = Color.rgb(36, 46, 60);
        DATE_TEXT = Color.rgb(220, 232, 246);
        NAME = name;
        boolean sync3 = "SYNC 3 Style".equals(name);
        useImages = !sync3;
        if (sync3) {
            STATUS_BAR_TOP = Color.rgb(16, 42, 84);
            STATUS_BAR_BOTTOM = Color.rgb(10, 30, 64);
            NAV_BAR_0 = Color.rgb(24, 58, 110);
            NAV_BAR_1 = Color.rgb(20, 50, 98);
            NAV_BAR_2 = Color.rgb(16, 44, 88);
            NAV_BAR_3 = Color.rgb(14, 38, 78);
            TAB_BAR_0 = Color.rgb(18, 48, 96);
            TAB_BAR_1 = Color.rgb(14, 40, 82);
            TAB_BAR_2 = Color.rgb(10, 32, 68);
            TAB_BAR_3 = Color.rgb(8, 26, 58);
            PILL_0 = Color.rgb(38, 96, 168);
            PILL_1 = Color.rgb(30, 80, 146);
            PILL_2 = Color.rgb(22, 64, 124);
            CARD_0 = Color.rgb(30, 70, 128);
            CARD_1 = Color.rgb(20, 52, 102);
            CARD_2 = Color.rgb(12, 36, 76);
            TILE_0 = Color.rgb(36, 82, 146);
            TILE_1 = Color.rgb(26, 62, 118);
            TILE_2 = Color.rgb(16, 44, 90);
        } else {
            STATUS_BAR_TOP = Color.rgb(86, 112, 148);
            STATUS_BAR_BOTTOM = Color.rgb(58, 82, 116);
            NAV_BAR_0 = Color.rgb(205, 218, 233);
            NAV_BAR_1 = Color.rgb(158, 180, 205);
            NAV_BAR_2 = Color.rgb(128, 154, 186);
            NAV_BAR_3 = Color.rgb(102, 130, 164);
            TAB_BAR_0 = Color.rgb(72, 72, 76);
            TAB_BAR_1 = Color.rgb(42, 42, 46);
            TAB_BAR_2 = Color.rgb(24, 24, 28);
            TAB_BAR_3 = Color.rgb(8, 8, 10);
            PILL_0 = Color.rgb(110, 113, 120);
            PILL_1 = Color.rgb(58, 60, 66);
            PILL_2 = Color.rgb(32, 33, 38);
            CARD_0 = Color.rgb(72, 86, 104);
            CARD_1 = Color.rgb(46, 58, 74);
            CARD_2 = Color.rgb(28, 37, 50);
            TILE_0 = Color.rgb(96, 116, 142);
            TILE_1 = Color.rgb(62, 80, 102);
            TILE_2 = Color.rgb(40, 54, 72);
        }
    }

    static int ACCENT_SELECTED = Color.rgb(64, 156, 255);
    static int TAB_INACTIVE_ICON = Color.rgb(170, 170, 175);
    static int BACK_BUTTON = Color.rgb(96, 122, 156);
    static int BACK_BUTTON_LINE = Color.rgb(52, 72, 98);
    static int SPEED_CARD_0 = Color.rgb(96, 108, 122);
    static int SPEED_CARD_1 = Color.rgb(62, 74, 90);
    static int SPEED_CARD_2 = Color.rgb(38, 48, 62);
    static int LCD_TOP = Color.rgb(16, 22, 30);
    static int LCD_BOTTOM = Color.rgb(8, 12, 18);
    static int BG_TOP = Color.rgb(64, 76, 92);
    static int BG_BOTTOM = Color.rgb(36, 46, 60);
    static int DATE_TEXT = Color.rgb(220, 232, 246);

    static void applyColors(org.json.JSONObject c) {
        STATUS_BAR_TOP = color(c, "statusBarTop", STATUS_BAR_TOP);
        STATUS_BAR_BOTTOM = color(c, "statusBarBottom", STATUS_BAR_BOTTOM);
        NAV_BAR_0 = color(c, "navBar0", NAV_BAR_0);
        NAV_BAR_1 = color(c, "navBar1", NAV_BAR_1);
        NAV_BAR_2 = color(c, "navBar2", NAV_BAR_2);
        NAV_BAR_3 = color(c, "navBar3", NAV_BAR_3);
        TAB_BAR_0 = color(c, "tabBar0", TAB_BAR_0);
        TAB_BAR_1 = color(c, "tabBar1", TAB_BAR_1);
        TAB_BAR_2 = color(c, "tabBar2", TAB_BAR_2);
        TAB_BAR_3 = color(c, "tabBar3", TAB_BAR_3);
        PILL_0 = color(c, "pill0", PILL_0);
        PILL_1 = color(c, "pill1", PILL_1);
        PILL_2 = color(c, "pill2", PILL_2);
        CARD_0 = color(c, "card0", CARD_0);
        CARD_1 = color(c, "card1", CARD_1);
        CARD_2 = color(c, "card2", CARD_2);
        TILE_0 = color(c, "tile0", TILE_0);
        TILE_1 = color(c, "tile1", TILE_1);
        TILE_2 = color(c, "tile2", TILE_2);
        ACCENT_SELECTED = color(c, "accentSelected", ACCENT_SELECTED);
        TAB_INACTIVE_ICON = color(c, "tabInactive", TAB_INACTIVE_ICON);
        BACK_BUTTON = color(c, "backButton", BACK_BUTTON);
        BACK_BUTTON_LINE = color(c, "backButtonLine", BACK_BUTTON_LINE);
        SPEED_CARD_0 = color(c, "speedCard0", SPEED_CARD_0);
        SPEED_CARD_1 = color(c, "speedCard1", SPEED_CARD_1);
        SPEED_CARD_2 = color(c, "speedCard2", SPEED_CARD_2);
        LCD_TOP = color(c, "lcdTop", LCD_TOP);
        LCD_BOTTOM = color(c, "lcdBottom", LCD_BOTTOM);
        BG_TOP = color(c, "backgroundTop", BG_TOP);
        BG_BOTTOM = color(c, "backgroundBottom", BG_BOTTOM);
        DATE_TEXT = color(c, "dateText", DATE_TEXT);
        LIST_TOP = color(c, "listTop", LIST_TOP);
        LIST_BOTTOM = color(c, "listBottom", LIST_BOTTOM);
        LIST_LABEL = color(c, "listLabel", LIST_LABEL);
        LIST_SEPARATOR = color(c, "listSeparator", LIST_SEPARATOR);
        LIST_CHEVRON = color(c, "listChevron", LIST_CHEVRON);
        LIST_PRESSED = color(c, "listPressed", LIST_PRESSED);
        SWITCH_ON_TOP = color(c, "switchOnTop", SWITCH_ON_TOP);
        SWITCH_ON_BOTTOM = color(c, "switchOnBottom", SWITCH_ON_BOTTOM);
        SWITCH_OFF_TOP = color(c, "switchOffTop", SWITCH_OFF_TOP);
        SWITCH_OFF_BOTTOM = color(c, "switchOffBottom", SWITCH_OFF_BOTTOM);
        SWITCH_KNOB_TOP = color(c, "switchKnobTop", SWITCH_KNOB_TOP);
        SWITCH_KNOB_BOTTOM = color(c, "switchKnobBottom", SWITCH_KNOB_BOTTOM);
        SWITCH_ON_TEXT = color(c, "switchOnText", SWITCH_ON_TEXT);
        SWITCH_OFF_TEXT = color(c, "switchOffText", SWITCH_OFF_TEXT);
        LIST_BORDER = color(c, "listBorder", LIST_BORDER);
        SWITCH_BORDER = color(c, "switchBorder", SWITCH_BORDER);
        SWITCH_KNOB_BORDER = color(c, "switchKnobBorder", SWITCH_KNOB_BORDER);
        LIST_VALUE = color(c, "listValue", LIST_VALUE);
        TEXT_SECONDARY = color(c, "textSecondary", TEXT_SECONDARY);
    }

    private static int color(org.json.JSONObject c, String key, int fallback) {
        try {
            String v = c.optString(key, "");
            return v.isEmpty() ? fallback : Color.parseColor(v);
        } catch (Exception e) {
            return fallback;
        }
    }
}
