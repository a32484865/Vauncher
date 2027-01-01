package com.val.carlauncher.apps;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Handler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class AppRepository {

    private final SharedPreferences prefs;
    private final Runnable changed;
    private final AppCatalog catalog;
    private List<AppInfo> allApps = Collections.emptyList(), filtered = Collections.emptyList();
    private final Map<String, String> labels = new HashMap<>();
    private String defaultCarplay;
    private int hiddenCount;

    public AppRepository(Context context, Handler ui, Runnable changed, Runnable iconReady) {
        this.changed = changed;
        prefs = open(context);
        hiddenCount = hiddenApps().size();
        catalog =
                new AppCatalog(
                        context,
                        ui,
                        new AppCatalog.Listener() {
                            public void loaded(List<AppInfo> items) {
                                allApps = items;
                                filterApps();
                            }

                            public void iconReady() {
                                iconReady.run();
                            }
                        });
    }

    public void close() {
        catalog.close();
    }

    public List<AppInfo> all() {
        return allApps;
    }

    public String label(String pkg, String fallback) {
        return labels.getOrDefault(pkg, fallback);
    }

    public String defaultCarplay() {
        return defaultCarplay;
    }

    public int hiddenCount() {
        return hiddenCount;
    }

    public Bitmap iconFor(AppInfo a) {
        return catalog.get(a);
    }

    public void hide(String pkg, boolean hide) {
        Set<String> changed = hiddenApps();
        if (hide) changed.add(pkg);
        else changed.remove(pkg);
        prefs.edit().putStringSet(KEY_HIDDEN, changed).apply();
        filterApps();
    }

    private void filterApps() {

        defaultCarplay = findZlinkPackage();
        labels.clear();
        for (AppInfo a : allApps) labels.put(a.pkg, a.label);
        filtered = Collections.unmodifiableList(computeVisible());
        changed.run();
    }

    public List<AppInfo> visibleApps() {
        return filtered;
    }

    public Set<String> hiddenApps() {
        return new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<>()));
    }

    List<AppInfo> computeVisible() {
        Set<String> hidden = hiddenApps();
        hiddenCount = hidden.size();
        List<AppInfo> out = new ArrayList<>();
        for (AppInfo a : allApps) {
            if (hidden.contains(a.pkg)) continue;
            out.add(a);
        }
        return out;
    }

    private String findZlinkPackage() {
        for (AppInfo a : allApps) {
            if (a.label.toLowerCase(Locale.ROOT).contains("zlink")
                    || a.pkg.toLowerCase(Locale.ROOT).contains("zlink")) {
                return a.pkg;
            }
        }
        return null;
    }
}
