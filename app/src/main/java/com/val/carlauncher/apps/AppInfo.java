package com.val.carlauncher.apps;

import android.content.ComponentName;

public final class AppInfo {
    public final String pkg, cls, label;
    public final ComponentName component;

    public AppInfo(ComponentName component, String label) {
        this.component = component;
        pkg = component.getPackageName();
        cls = component.getClassName();
        this.label = label;
    }
}
