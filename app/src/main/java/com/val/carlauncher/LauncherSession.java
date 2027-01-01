package com.val.carlauncher;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.val.carlauncher.core.LauncherController;
import com.val.carlauncher.startup.StartupCoordinator;
import com.val.carlauncher.ui.LauncherView;

final class LauncherSession {
    private final Activity activity;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService worker =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Dashboard data;
    private final LauncherActions actions;
    private boolean welcomePending, serviceRequested, resumed;

    LauncherSession(Activity activity) {
        this.activity = activity;
        LauncherController controller = new LauncherController();
        data = new Dashboard(activity, controller, ticker, worker, this::redraw);
        actions = new LauncherActions(activity, data, controller, ticker, worker);
        welcomePending = !completed(activity);
        activity.setContentView(actions.view);
    }

    private void redraw() {
        actions.view.invalidate();
    }

    void start() {
        StartupCoordinator.visible(true);
        data.start();
    }

    void resume() {
        resumed = true;
        if (!completed(activity)) {
            showSetup();
            return;
        }
        if (welcomePending) {
            welcomePending = false;
            loadLanguage(data.prefs);
            LauncherView view = actions.view;
            if (view.getWidth() > 0) actions.themes.reload();
            data.clock();
            view.setTranslationX(view.getWidth());
            view.animate()
                    .translationX(0f)
                    .setDuration(300)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }

        if (!serviceRequested) {
            WakeService.start(activity);
            serviceRequested = true;
        }
        StartupCoordinator.resumed(true);
        StartupCoordinator.focused(activity.hasWindowFocus());
        data.btAudio.resume();
        data.refresh();
        actions.navigation.resume();
    }

    void blockNavigation(boolean blocked) {
        actions.navigation.blockForProjection(blocked);
    }

    void pause() {
        data.btAudio.pause();
        resumed = false;
        StartupCoordinator.resumed(false);
        actions.navigation.pause();
        actions.view.resetMotion();
    }

    void stop() {
        StartupCoordinator.visible(false);
        data.stop();
    }

    void close() {
        actions.navigation.closeNavWindow();
        data.close();
        worker.shutdownNow();
        ticker.removeCallbacksAndMessages(null);
    }

    private void showSetup() {
        StartupCoordinator.cancel();
        actions.navigation.pause();
        welcomePending = true;
        activity.startActivity(new Intent(activity, WelcomeActivity.class));
    }

    void selectTab(int tab) {
        actions.cancelTransitions();
        actions.tap(com.val.carlauncher.ui.TapAction.TAB, tab, null);
    }

    com.val.carlauncher.ui.ScreenData screenData() {
        return data;
    }

    int currentTab() {
        return actions.currentTab();
    }

    /** CarPlay overlay sliding in: current page slides out underneath. */
    void beginCarPlayEnter(int fromTab, long startUptime, boolean projecting) {
        int dir = fromTab < 1 ? 1 : -1;
        actions.view.beginExternalSlide(
                LauncherView.tabPage(fromTab), false,
                LauncherView.tabTitle(fromTab), "CarPlay", dir, 1, startUptime, !projecting);
    }

    /** CarPlay overlay sliding out: target page slides in underneath. */
    void beginCarPlayExit(int toTab, long startUptime, boolean projecting) {
        int dir = toTab > 1 ? 1 : -1;
        actions.setTabExternal(toTab);
        actions.view.beginExternalSlide(
                LauncherView.tabPage(toTab), true,
                "CarPlay", LauncherView.tabTitle(toTab), dir, toTab, startUptime, !projecting);
    }

    void clearExternalSlide() {
        actions.view.clearExternalSlide();
    }

    void onHome() {
        if (completed(activity)) actions.home();
        else if (resumed) showSetup();
    }

    void back() {
        actions.back();
    }

    void interact() {
        StartupCoordinator.cancel();
        actions.navigation.interact();
    }

    void focus(boolean focused) {
        StartupCoordinator.focused(focused);
        actions.navigation.onWindowFocusChanged(focused);
    }

    void result(int code, int result, Intent intent) {
        data.photos.onActivityResult(code, result, intent);
    }

    void permissionsChanged() {
        data.refresh();
    }
}
