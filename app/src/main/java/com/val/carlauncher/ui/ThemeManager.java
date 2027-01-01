package com.val.carlauncher.ui;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Handler;

import java.io.File;

public final class ThemeManager {
    private final Activity activity;
    private final SharedPreferences prefs;
    private final Handler ticker;
    private final java.util.concurrent.ExecutorService worker;
    private final LauncherView view;
    private int themeVersion;

    public ThemeManager(
            Activity activity,
            LauncherView view,
            Handler ticker,
            java.util.concurrent.ExecutorService worker) {
        this.activity = activity;
        this.view = view;
        this.ticker = ticker;
        this.worker = worker;
        prefs = open(activity);
    }

    public void reload() {
        applyThemeFolder(prefs.getString(KEY_THEME, ThemeAssets.DEFAULT));
    }

    File externalThemeDir() {
        return new File(ThemeAssets.directory(activity), "Theme");
    }

    public String[] listThemeFolders() {
        // Built-in themes from assets/Theme plus any folders the user drops
        // into the app-specific files/Theme directory — both appear in the menu
        // immediately, no rebuild needed.
        java.util.TreeSet<String> names = new java.util.TreeSet<>();
        try {
            String[] builtIn = activity.getAssets().list("Theme");
            if (builtIn != null) java.util.Collections.addAll(names, builtIn);
        } catch (Exception ex) {
            android.util.Log.d("Launcher", "Optional operation unavailable", ex);
        }
        java.io.File[] external = externalThemeDir().listFiles();
        if (external != null) {
            for (java.io.File f : external) if (f.isDirectory()) names.add(f.getName());
        }
        if (names.isEmpty()) return new String[] {"iOS 6 Style", "SYNC 3 Style"};
        return names.toArray(new String[0]);
    }

    public void applyThemeFolder(String name) {
        if (!completed(activity)) return;
        final int id = ++themeVersion;
        int width = view.designWidth();
        worker.execute(
                () -> {
                    ThemeAssets bundle;
                    try {
                        bundle = new ThemeAssets(activity, name, width);
                    } catch (Exception e) {
                        android.util.Log.w("Theme", "Using built-in default", e);
                        try {
                            bundle = new ThemeAssets(activity, ThemeAssets.DEFAULT, width, true);
                        } catch (Exception invalid) {
                            android.util.Log.e("Theme", "Unavailable", invalid);
                            return;
                        }
                    }
                    ThemeAssets assets = bundle;
                    org.json.JSONObject effects = Effects.load(activity);
                    ticker.post(
                            () -> {
                                if (activity.isDestroyed() || themeVersion != id) return;
                                assets.apply();
                                Effects.apply(effects);
                                prefs.edit().putString(KEY_THEME, assets.name).apply();
                                view.apply(assets);
                            });
                });
    }
}
