package com.val.carlauncher.navigation;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.widget.EditText;
import android.widget.Toast;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.startup.StartupCoordinator;

public final class NavigationController implements NavigationWindow.Owner {
    private final Activity activity;
    private final SharedPreferences prefs;
    private final Handler ticker;
    private final NavigationWindow window;
    private final java.util.function.BooleanSupplier home;
    private final java.util.function.Supplier<Rect> geometry;
    private final java.util.function.LongSupplier delay;
    private final Runnable changed;
    private final NavigationGate gate = new NavigationGate();

    public NavigationController(
            Activity activity,
            NavigationWindow window,
            Handler ticker,
            java.util.function.BooleanSupplier home,
            java.util.function.Supplier<Rect> geometry,
            java.util.function.LongSupplier delay,
            Runnable changed) {
        this.activity = activity;
        this.window = window;
        this.ticker = ticker;
        this.home = home;
        this.geometry = geometry;
        this.delay = delay;
        this.changed = changed;
        prefs = open(activity);
    }

    public void blockForProjection(boolean blocked) {
        if (!gate.blockForProjection(blocked)) return;
        if (blocked) closeNavWindow();
        else if (canDisplay()) scheduleNavigation();
    }

    public boolean canDisplay() {
        return !gate.blocked() && !activity.isDestroyed() && home.getAsBoolean() && completed(activity);
    }

    public int taskId() {
        return activity.getTaskId();
    }

    public void closed() {
        gate.closed();
    }

    public void interact() {
        ticker.removeCallbacks(autoNav);
        gate.suppress();
    }

    public void pause() {
        gate.pause();
        ticker.removeCallbacks(autoNav);
    }

    public void returningFromCarPlay() {
        gate.returningFromCarPlay(home.getAsBoolean());
    }

    public void resume() {
        gate.resume(home.getAsBoolean(), StartupCoordinator.wantsCar());
        if (gate.ready(canDisplay())) {
            ticker.removeCallbacks(autoNav);
            ticker.postDelayed(autoNav, 900);
        }
    }

    private final Runnable autoNav = this::tryAuto;

    private void tryAuto() {
        if (gate.shouldLaunch(
                canDisplay(), activity.hasWindowFocus(), StartupCoordinator.wantsCar()))
            openNavigation();
    }

    private boolean launchNavWindow(Intent intent) {
        if (gate.blocked() || !completed(activity)
                || !home.getAsBoolean()
                || activity.getPackageName().equals(intent.getPackage())
                || (intent.getComponent() != null
                        && activity.getPackageName().equals(intent.getComponent().getPackageName()))
                || intent.resolveActivity(activity.getPackageManager()) == null) return false;
        Rect bounds = geometry.get();
        if (bounds != null) {
            try {
                window.openWindow(this, intent, bounds);
                gate.opened();
                return true;
            } catch (RuntimeException e) {
                window.closeFor(this);
                android.util.Log.w("Navigation", "Window request failed", e);
            }
        }
        // Firmware without freeform would open fullscreen and cover the launcher;
        // do not launch. User can still use the fullscreen button explicitly.
        android.util.Log.w("Navigation", "Freeform unsupported, window launch skipped");
        return false;
    }

    public void scheduleNavigation() {
        if (!completed(activity)) return;
        ticker.removeCallbacks(autoNav);
        gate.allow();
        if (gate.ready(canDisplay())) ticker.postDelayed(autoNav, delay.getAsLong());
    }

    public void closeNavWindow() {
        ticker.removeCallbacks(autoNav);
        gate.suppress();
        window.closeFor(this);
    }

    public void onWindowFocusChanged(boolean focus) {

        if (focus
                && gate.ready(canDisplay())
                && (Build.VERSION.SDK_INT < 29 || !ticker.hasCallbacks(autoNav)))
            scheduleNavigation();
    }

    private boolean launchNavPackage(String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        Intent i = activity.getPackageManager().getLaunchIntentForPackage(pkg);
        return i != null && launchNavWindow(i);
    }

    public boolean openNavigation() {
        if (gate.blocked()) return false;
        String pkg = prefs.getString(KEY_NAV_PKG, DEFAULT_NAV_PKG);
        if (launchNavPackage(pkg)
                || (!DEFAULT_NAV_PKG.equals(pkg) && launchNavPackage(DEFAULT_NAV_PKG))) return true;
        Toast.makeText(
                        activity,
                        activity.getPackageManager()
                                        .hasSystemFeature(
                                                PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
                                ? Strings.t("找不到導航 App，請在設定中選擇")
                                : Strings.t("此車機不支援視窗模式，請用「全螢幕開啟」"),
                        Toast.LENGTH_LONG)
                .show();
        gate.suppress();
        changed.run();
        return false;
    }

    private void startGoogleNavigation(String destination) {
        String pkg = prefs.getString(KEY_NAV_PKG, DEFAULT_NAV_PKG);
        try {
            Intent i =
                    new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(
                                    "google.navigation:q=" + Uri.encode(destination) + "&mode=d"));
            i.setPackage(pkg);
            if (launchNavWindow(i)) return;
        } catch (Exception ex) {
            android.util.Log.d("Launcher", "Optional operation unavailable", ex);
        }
        try {
            Intent i =
                    new Intent(
                            Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(destination)));
            i.setPackage(DEFAULT_NAV_PKG);
            if (!launchNavWindow(i))
                Toast.makeText(activity, Strings.t("無法開啟 Google 導航"), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(activity, Strings.t("無法開啟 Google 導航"), Toast.LENGTH_LONG).show();
        }
    }

    public void showDestinationDialog() {
        closeNavWindow();
        final EditText input = new EditText(activity);
        input.setHint(Strings.t("輸入目的地（地址或地點名稱）"));
        input.setSingleLine(true);
        new AlertDialog.Builder(activity)
                .setTitle(Strings.t("Google 導航"))
                .setView(input)
                .setPositiveButton(
                        Strings.t("開始導航"),
                        (dialog, which) -> {
                            String dest = input.getText().toString().trim();
                            if (!dest.isEmpty()) startGoogleNavigation(dest);
                        })
                .setNegativeButton(Strings.t("取消"), null)
                .show();
    }
}
