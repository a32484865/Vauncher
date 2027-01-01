package com.val.carlauncher.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import com.val.carlauncher.localization.Strings;

public final class LauncherPreferences {
    public static final String PREFS = "launcher";
    public static final String KEY_BOOT_CARPLAY = "boot_carplay";
    public static final String KEY_CARPLAY_PKG = "carplay_pkg";
    public static final String KEY_NAV_PKG = "nav_pkg";
    public static final String KEY_HIDDEN = "hidden_apps";
    public static final String KEY_CAR_SCALE = "car_scale";
    public static final String KEY_BT_AUTO = "ts18_auto";
    public static final String KEY_BT_WAKE = "ts18_wake";
    public static final String KEY_BT_GUARD = "ts18_guard";
    public static final String KEY_MUSIC = "music_controller";
    public static final String KEY_SPEED_BG = "speed_background";
    public static final String KEY_THEME = "theme_name";
    public static final String DEFAULT_NAV_PKG = "com.google.android.apps.maps";

    public static final String KEY_WELCOME_DONE = "welcome_done",
            KEY_LANGUAGE = "language",
            STEP = "setup_step",
            MPH = "mph";

    private LauncherPreferences() {}

    public static SharedPreferences open(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean completed(Context c) {
        return open(c).getBoolean(KEY_WELCOME_DONE, false);
    }

    public static void loadLanguage(SharedPreferences prefs) {
        String stored = prefs.getString(KEY_LANGUAGE, Strings.CODES[0]);
        Strings.set(stored);
        if (!Strings.code().equals(stored))
            prefs.edit().putString(KEY_LANGUAGE, Strings.code()).apply();
    }
}
