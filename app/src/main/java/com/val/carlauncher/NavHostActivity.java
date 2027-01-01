package com.val.carlauncher;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.navigation.NavigationPlacement;
import com.val.carlauncher.navigation.NavigationWindow;

/** A separate launcher-owned task. Never remove the home task or an external Maps task. */
public final class NavHostActivity extends Activity {
    private static final int MAP = 41;
    private static int generation;
    private static java.lang.ref.WeakReference<NavHostActivity> current =
            new java.lang.ref.WeakReference<>(null);
    private static java.lang.ref.WeakReference<NavigationWindow.Owner> owner =
            new java.lang.ref.WeakReference<>(null);
    private int token;
    private boolean pending;
    private final Runnable openMap = this::openAfterLayout;

    static NavigationWindow window(Context context) {
        return new NavigationWindow() {
            public void openWindow(Owner home, Intent map, Rect panel) {
                close();
                owner = new java.lang.ref.WeakReference<>(home);
                launchHost(context, map, panel, false);
            }

            public void closeFor(Owner owner) {
                if (NavHostActivity.owner.get() == owner) close();
            }
        };
    }

    private static void launchHost(Context context, Intent map, Rect panel, boolean retry) {
        NavigationPlacement placement = new NavigationPlacement(panel, retry);
        Intent intent = new Intent(context, NavHostActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                .putExtra("generation", generation)
                .putExtra("panel", new Rect(panel))
                .putExtra("retry", retry)
                .putExtra("map", new Intent(map).setFlags(0));
        ActivityOptions options = ActivityOptions.makeBasic().setLaunchBounds(placement.hostBounds());
        try {
            ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class)
                    .invoke(options, 5); // WINDOWING_MODE_FREEFORM
        } catch (Exception e) {
            Log.d("NavHost", "Using public launch bounds", e);
        }
        context.startActivity(intent, options.toBundle());
    }

    static boolean active() {
        NavHostActivity task = current.get();
        return task != null && !task.isFinishing() && !task.isDestroyed();
    }

    static void close() {
        generation++;
        NavHostActivity old = current.get();
        current.clear();
        NavigationWindow.Owner home = owner.get();
        owner.clear();
        if (home != null) {
            home.closed();
        }
        if (old != null && !old.isFinishing()) old.dismissMap();
    }

    private void dismissMap() {
        if (!isTaskRoot()) {
            finish();
            return;
        }
        Log.i("NavHost", "Removing navigation task " + getTaskId());
        finishAndRemoveTask();
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        loadLanguage(open(this));
        token = getIntent().getIntExtra("generation", -1);
        NavigationWindow.Owner home = owner.get();
        if (token != generation
                || home == null
                || !home.canDisplay()
                || !isTaskRoot()
                || getTaskId() == home.taskId()) {
            // A cancelled generation must never tear down a newer navigation request.
            if (token == generation) close();
            finish();
            return;
        }
        current = new java.lang.ref.WeakReference<>(this);
        if (!isInMultiWindowMode()) {
            Toast.makeText(this, Strings.t("車機未提供分窗，請使用全螢幕開啟"), Toast.LENGTH_SHORT).show();
            close();
            return;
        }
        pending = state == null || state.getBoolean("pending", false);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (pending) {
            View decor = getWindow().getDecorView();
            decor.removeCallbacks(openMap);
            decor.post(openMap);
        }
    }

    @Override
    protected void onPause() {
        getWindow().getDecorView().removeCallbacks(openMap);
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("pending", pending);
        super.onSaveInstanceState(out);
    }

    private Rect actualBounds() {
        if (Build.VERSION.SDK_INT >= 30)
            return getWindowManager().getCurrentWindowMetrics().getBounds();
        View decor = getWindow().getDecorView();
        int[] xy = new int[2];
        decor.getLocationOnScreen(xy);
        return new Rect(xy[0], xy[1], xy[0] + decor.getWidth(), xy[1] + decor.getHeight());
    }

    private void openAfterLayout() {
        if (!pending || token != generation || current.get() != this || isFinishing()) return;
        View decor = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT < 30 && !decor.isLaidOut()) {
            decor.postOnAnimation(openMap);
            return;
        }
        pending = false;
        NavigationWindow.Owner home = owner.get();
        if (home == null || !home.canDisplay() || !isInMultiWindowMode()) {
            close();
            return;
        }
        Intent map = getIntent().getParcelableExtra("map");
        Rect panel = getIntent().getParcelableExtra("panel");
        try {
            NavigationPlacement placement =
                    new NavigationPlacement(panel, getIntent().getBooleanExtra("retry", false));
            Rect actual = actualBounds();
            Log.i("NavHost", "panel=" + panel + " requested=" + placement.hostBounds()
                    + " actual=" + actual + " map=" + placement.mapBounds());
            if (!placement.fits(actual)) {
                if (placement.canRetry()) {
                    // Replace only this empty host. Keep ownership and the navigation gate
                    // intact, and invalidate callbacks before the replacement is created.
                    generation++;
                    launchHost(this, map, panel, true);
                    current.clear();
                    dismissMap();
                } else {
                    Toast.makeText(this, Strings.t("導航視窗超出面板，請使用全螢幕開啟"),
                            Toast.LENGTH_SHORT).show();
                    close();
                }
                return;
            }
            // Preserve the same task and result callback. Don't let a new map activity
            // cascade from the host's position or reuse an older freeform rectangle.
            ActivityOptions options = ActivityOptions.makeBasic().setLaunchBounds(placement.mapBounds());
            startActivityForResult(map, MAP, options.toBundle());
        } catch (RuntimeException ex) {
            Log.w("NavHost", "Navigation unavailable", ex);
            close();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == MAP && current.get() == this) close();
    }

    @Override
    protected void onDestroy() {
        if (current.get() == this) {
            current.clear();
            if (!isChangingConfigurations()) close();
        }
        super.onDestroy();
    }
}
