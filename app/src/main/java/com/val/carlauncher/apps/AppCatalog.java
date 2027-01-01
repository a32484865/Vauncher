package com.val.carlauncher.apps;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.util.Log;
import android.util.LruCache;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Only the main thread publishes snapshots and touches the icon cache. */
final class AppCatalog extends BroadcastReceiver {
    interface Listener {
        void loaded(List<AppInfo> items);

        void iconReady();
    }

    private final Listener listener;
    private final Context host;
    private final Handler ui;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Set<ComponentName> pending = new HashSet<>(), failed = new HashSet<>();
    private int generation;
    private final LruCache<ComponentName, Bitmap> icons =
            new LruCache<ComponentName, Bitmap>(4 * 1024 * 1024) {
                protected int sizeOf(ComponentName key, Bitmap b) {
                    return b.getAllocationByteCount();
                }
            };

    AppCatalog(Context host, Handler ui, Listener listener) {
        this.listener = listener;
        this.host = host;
        this.ui = ui;
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        host.registerReceiver(this, f);
        refresh();
    }

    private final Runnable scan = this::refresh;
    private final Set<String> changedPackages = new HashSet<>();
    private boolean resetAll;

    public void onReceive(Context c, Intent i) {
        String pkg = i.getData() == null ? null : i.getData().getSchemeSpecificPart();
        if (pkg == null) resetAll = true;
        else changedPackages.add(pkg);
        ui.removeCallbacks(scan);
        ui.postDelayed(scan, 250);
    }

    void close() {
        ui.removeCallbacks(scan);
        host.unregisterReceiver(this);
        generation++;
        io.shutdownNow();
        icons.evictAll();
    }

    private void refresh() {
        final int id = ++generation;
        pending.clear();
        failed.clear();
        if (resetAll) icons.evictAll();
        else if (!changedPackages.isEmpty()) {
            for (ComponentName component : icons.snapshot().keySet())
                if (changedPackages.contains(component.getPackageName())) icons.remove(component);
        }
        changedPackages.clear();
        resetAll = false;
        io.execute(
                () -> {
                    try {
                        List<AppInfo> list = new ArrayList<>();
                        PackageManager pm = host.getPackageManager();
                        Intent i =
                                new Intent(Intent.ACTION_MAIN)
                                        .addCategory(Intent.CATEGORY_LAUNCHER);
                        Set<ComponentName> seen = new HashSet<>();
                        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
                            ComponentName component =
                                    new ComponentName(
                                            r.activityInfo.packageName, r.activityInfo.name);
                            if (component.getPackageName().equals(host.getPackageName())
                                    || !seen.add(component)) continue;
                            CharSequence label = r.loadLabel(pm);
                            list.add(
                                    new AppInfo(
                                            component,
                                            label == null || label.length() == 0
                                                    ? component.getPackageName()
                                                    : label.toString()));
                        }
                        Collator collator = Collator.getInstance(Locale.TAIWAN);
                        Collections.sort(list, (a, b) -> collator.compare(a.label, b.label));
                        ui.post(
                                () -> {
                                    if (id == generation) {
                                        listener.loaded(Collections.unmodifiableList(list));
                                    }
                                });
                    } catch (RuntimeException e) {
                        Log.w("Apps", "Scan", e);
                    }
                });
    }

    Bitmap get(AppInfo a) {
        ComponentName key = a.component;
        Bitmap cached = icons.get(key);
        if (cached != null || failed.contains(key) || io.isShutdown() || !pending.add(key))
            return cached;
        int id = generation;
        io.execute(
                () -> {
                    Bitmap result = null;
                    try {
                        Drawable d = host.getPackageManager().getActivityIcon(key);
                        Bitmap b = Bitmap.createBitmap(112, 112, Bitmap.Config.ARGB_8888);
                        d.setBounds(0, 0, 112, 112);
                        d.draw(new Canvas(b));
                        result = b;
                    } catch (Exception e) {
                        Log.w("Apps", "Icon unavailable", e);
                    }
                    Bitmap icon = result;
                    ui.post(
                            () -> {
                                if (id != generation) return;
                                pending.remove(key);
                                if (icon != null) icons.put(key, icon);
                                else failed.add(key);
                                listener.iconReady();
                            });
                });
        return null;
    }
}
