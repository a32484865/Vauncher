package com.val.carlauncher.apps;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.widget.Toast;

import com.val.carlauncher.localization.Strings;

import java.util.List;
import java.util.Locale;

public final class AppLauncher {
    private final Activity activity;

    public AppLauncher(Activity activity) {
        this.activity = activity;
    }

    public boolean launchPackage(String pkg) {
        return launch(activity, pkg);
    }

    public void launchApp(AppInfo a) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setClassName(a.pkg, a.cls);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(i);
        } catch (Exception e) {
            if (!launchPackage(a.pkg)) {
                Toast.makeText(activity, Strings.t("無法開啟 ") + a.label, Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static boolean launch(Context context, String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        try {
            Intent launch = context.getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) return false;
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launch);
            return true;
        } catch (Exception e) {
            android.util.Log.w("Boot", "CarPlay launch failed", e);
            return false;
        }
    }

    public static String findZlink(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(intent, 0);
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString().toLowerCase(Locale.ROOT);
            String pkg = ri.activityInfo.packageName;
            if (label.contains("zlink") || pkg.toLowerCase(Locale.ROOT).contains("zlink")) {
                return pkg;
            }
        }
        return null;
    }
}
