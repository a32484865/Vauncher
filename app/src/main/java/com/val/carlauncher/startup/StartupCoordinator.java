package com.val.carlauncher.startup;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import com.val.carlauncher.apps.AppLauncher;

/** Boot and ignition events share one main-thread retry queue. */
public final class StartupCoordinator {
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static Runnable finish;
    private static boolean pending, car, foreground, focus, visible;
    private static long bootAt = -30000;

    public static void cancel() {
        main.removeCallbacksAndMessages(null);
        pending = false;
        car = false;
        Runnable done = finish;
        finish = null;
        if (done != null) done.run();
    }

    public static boolean pending() {
        return pending;
    }

    public static void resumed(boolean active) {
        foreground = active;
        if (!active) focus = false;
    }

    public static void focused(boolean active) {
        focus = active;
    }

    public static void visible(boolean active) {
        visible = active;
    }

    public static boolean wantsCar() {
        return pending && car;
    }

    public static void begin(Context context, boolean boot, Runnable done) {
        long now = SystemClock.elapsedRealtime();
        SharedPreferences p = open(context);
        if (!p.getBoolean(KEY_WELCOME_DONE, false) || (now - bootAt < 10000 && (boot || pending))) {
            if (done != null) done.run();
            return;
        }
        cancel();
        if (boot) bootAt = now;
        Context app = context.getApplicationContext();
        car = boot && p.getBoolean(KEY_BOOT_CARPLAY, false);
        finish = done;
        pending = true;
        long[] delays = boot ? new long[] {2000, 4000, 7000} : new long[] {800, 2000, 4000, 7000};
        for (long delay : delays) {
            boolean last = delay == delays[delays.length - 1];
            main.postDelayed(
                    () -> {
                        try {
                            if (!p.getBoolean(KEY_WELCOME_DONE, false)
                                    || !app.getSystemService(PowerManager.class).isInteractive())
                                return;
                            if (car) {
                                String pkg = p.getString(KEY_CARPLAY_PKG, "");
                                if (pkg.isEmpty() && com.val.carlauncher.platform.CarPlayModule.load() != null) {
                                    app.startActivity(homeIntent(app)
                                            .putExtra(com.val.carlauncher.platform.ProjectionProtocol.EXTRA_TAB, com.val.carlauncher.platform.ProjectionProtocol.TAB_CARPLAY)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                    | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION));
                                    cancel();
                                    return;
                                }
                                if (pkg.isEmpty()) pkg = AppLauncher.findZlink(app);
                                if (pkg != null && AppLauncher.launch(app, pkg)) {
                                    cancel();
                                    return;
                                }
                                if (!last) return;
                                car = false;
                            }
                            // A transient resume must not discard later checks. A Maps
                            // child can legitimately own focus while home remains visible.
                            if (WakeGate.homeShown(
                                    foreground, focus, visible, mapActive.getAsBoolean())) {
                                Log.i("Wake", "Home visible at " + delay + "ms");
                                return;
                            }
                            if (!boot && Build.VERSION.SDK_INT >= 29) {
                                android.app.role.RoleManager roles =
                                        app.getSystemService(android.app.role.RoleManager.class);
                                if (roles != null
                                        && roles.isRoleAvailable(
                                                android.app.role.RoleManager.ROLE_HOME)
                                        && !roles.isRoleHeld(
                                                android.app.role.RoleManager.ROLE_HOME)) {
                                    Log.w("Wake", "Not default HOME, skipping");
                                    return;
                                }
                            }
                            bringHome(app);
                        } catch (RuntimeException e) {
                            Log.w("Startup", "Launch failed", e);
                        } finally {
                            if (last) cancel();
                        }
                    },
                    delay);
        }
    }

    private static Class<? extends Activity> home;
    private static java.util.function.BooleanSupplier mapActive;

    public static void install(
            Class<? extends Activity> target, java.util.function.BooleanSupplier active) {
        home = target;
        mapActive = active;
    }

    public static Intent homeIntent(Context context) {
        return new Intent(context, home);
    }

    static void bringHome(Context context) {
        if (!open(context).getBoolean(KEY_WELCOME_DONE, false)) return;
        try {
            Intent i = homeIntent(context);
            i.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            Log.i("Wake", "Requesting Launcher foreground");
            context.startActivity(i);
        } catch (Exception ex) {
            android.util.Log.w("Wake", "Wake service operation failed", ex);
        }
    }
}
