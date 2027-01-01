package com.val.carlauncher;

import com.val.carlauncher.platform.ProjectionProtocol;
import com.val.carlauncher.startup.StartupCoordinator;

public final class LauncherApplication extends android.app.Application {
    /** Tab-selection extra; single definition in {@link ProjectionProtocol}. */
    public static final String TAB = ProjectionProtocol.EXTRA_TAB;

    @Override
    public void onCreate() {
        super.onCreate();
        if (android.os.Build.VERSION.SDK_INT >= 28 &&
                android.app.Application.getProcessName().equals(getPackageName() + ":carplay")) {
            registerActivityLifecycleCallbacks(new ProjectionTrace());
            ProjectionTrace.watch("receiver process started");
            return;
        }
        StartupCoordinator.install(MainActivity.class, NavHostActivity::active);
    }
}
