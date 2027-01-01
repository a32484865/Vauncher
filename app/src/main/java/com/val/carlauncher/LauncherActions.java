package com.val.carlauncher;

import static com.val.carlauncher.core.LauncherState.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.os.Handler;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.widget.Toast;

import com.val.carlauncher.apps.AppInfo;
import com.val.carlauncher.apps.AppLauncher;
import com.val.carlauncher.core.LauncherController;
import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.navigation.NavigationController;
import com.val.carlauncher.settings.SettingsController;
import com.val.carlauncher.settings.SettingsEvents;
import com.val.carlauncher.ui.InputActions;
import com.val.carlauncher.ui.LauncherView;
import com.val.carlauncher.ui.TapAction;
import com.val.carlauncher.ui.ThemeManager;

final class LauncherActions implements InputActions, SettingsEvents {
    private final Activity activity;
    private final Dashboard data;
    private final Handler ticker;
    private final LauncherController controller;
    private final SettingsController settings;
    private final AppLauncher launcher;
    final LauncherView view;
    final NavigationController navigation;
    final ThemeManager themes;
    private Runnable pendingTab;

    LauncherActions(
            Activity activity,
            Dashboard data,
            LauncherController controller,
            Handler ticker,
            java.util.concurrent.ExecutorService worker) {
        this.activity = activity;
        this.data = data;
        this.controller = controller;
        this.ticker = ticker;
        launcher = new AppLauncher(activity);
        view = new LauncherView(activity, data, this);
        navigation =
                new NavigationController(
                        activity,
                        NavHostActivity.window(activity),
                        ticker,
                        () -> data.state().page == PAGE_HOME,
                        view::navigationBounds,
                        LauncherView::slideTime,
                        view::invalidate);
        themes = new ThemeManager(activity, view, ticker, worker);
        settings =
                new SettingsController(
                        activity,
                        view::invalidate,
                        data.repository,
                        data.access,
                        data.photos,
                        this);
    }

    public void cancelTransitions() {
        if (pendingTab != null) ticker.removeCallbacks(pendingTab);
        pendingTab = null;
        controller.stopTransitions();
    }

    public void resized() {
        themes.reload();
    }

    public void selectCard(int index) {
        controller.card(index);
        data.musicTick();
    }

    public void selectApps(int index) {
        controller.apps(index);
    }

    public void subpage(int sub) {
        if (sub == SUB_BLUETOOTH && !data.hasBluetoothAudio()) return;
        if (sub != SUB_NONE) view.resetSettingsScroll();
        controller.subpage(sub, SystemClock.uptimeMillis());
        view.invalidate();
    }

    public void longPress(AppInfo app) {
        settings.onAppLongPress(app);
    }

    public void languageChanged() {
        WakeService.start(activity);
        data.clock();
    }

    public void theme(String name) {
        themes.applyThemeFolder(name);
    }

    public String[] themes() {
        return themes.listThemeFolders();
    }

    public void bluetoothAudio(int mode) {
        if (mode < 0) data.btAudio.cancel();
        else data.btAudio.manual(mode);
    }

    public void musicChanged() {
        selectCard(0);
        data.refresh();
    }

    public void speedChanged() {
        data.updateDrive();
    }

    void back() {
        if (data.state().settingsSub != SUB_NONE) subpage(SUB_NONE);
        else if (data.state().page != PAGE_HOME) home();
    }

    void home() {
        view.resetMotion();
        changePage(PAGE_HOME, false);
    }

    private void switchTab(int target) {
        pendingTab = null;
        changePage(target, true);
    }

    private void changePage(int target, boolean animate) {
        controller.select(target, SystemClock.uptimeMillis(), animate);
        if (target == PAGE_HOME) navigation.scheduleNavigation();
        else navigation.closeNavWindow();
        data.musicTick();
        view.invalidate();
    }

    int currentTab() {
        int page = data.state().page;
        return page == PAGE_HOME ? 0 : page == PAGE_APPS ? 2 : 3;
    }

    /** Set the settled tab without a pageSlide (CarPlay exit slide drives it). */
    void setTabExternal(int tab) {
        int target = tab == 0 ? PAGE_HOME : tab == 2 ? PAGE_APPS : PAGE_SETTINGS;
        changePage(target, false);
    }

    private void openCarPlay() {
        ProjectionTrace.watch("CarPlay requested");
        navigation.closeNavWindow();
        String pkg = data.selection(KEY_CARPLAY_PKG, "");
        // Optional CarPlay module (DiPlay) when present and no external app
        // was explicitly selected; without the module this is skipped and
        // behavior is exactly the base version (Zlink / selected app).
        if (pkg == null || pkg.isEmpty()) {
            com.val.carlauncher.platform.CarPlayModule module =
                    com.val.carlauncher.platform.CarPlayModule.load();
            if (module != null && activity instanceof ProjectionHost) {
                ((ProjectionHost)activity).project(module.serviceName(), currentTab());
                return;
            }
            pkg = data.defaultCarplay();
        }
        if (pkg != null && launcher.launchPackage(pkg)) {
            navigation.returningFromCarPlay();
            return;
        }
        Toast.makeText(activity, Strings.t("找不到 CarPlay App，請在設定中選擇"), Toast.LENGTH_LONG).show();
        changePage(PAGE_SETTINGS, false);
    }

    public void tap(TapAction action, int index, AppInfo app) {
        switch (action) {
            case TAB:
                if (pendingTab != null) ticker.removeCallbacks(pendingTab);
                pendingTab = null;
                if (index == 1) {
                    if (data.state().settingsSub != SUB_NONE) {
                        // Same as other tabs: let the subpage pop finish first.
                        subpage(SUB_NONE);
                        pendingTab = this::openCarPlay;
                        ticker.postDelayed(pendingTab, LauncherView.pushTime());
                    } else {
                        openCarPlay();
                    }
                    return;
                }
                final int target = index == 0 ? PAGE_HOME : index == 2 ? PAGE_APPS : PAGE_SETTINGS;
                if (data.state().settingsSub != SUB_NONE) {
                    subpage(SUB_NONE);
                    if (target != data.state().page) {
                        pendingTab = () -> switchTab(target);
                        ticker.postDelayed(pendingTab, LauncherView.pushTime());
                    }
                } else if (target != data.state().page) {
                    switchTab(target);
                } else if (target == PAGE_HOME) {
                    navigation.scheduleNavigation();
                }
                view.invalidate();
                break;
            case BACK:
                subpage(SUB_NONE);
                break;
            case HOME_SETTING:
                settings.onHomeSettingTap(index);
                break;
            case BLUETOOTH_SETTING:
                settings.onBluetoothSettingTap(index);
                break;
            case PERM_ROW:
                data.access.requestPermissionRow(index);
                break;
            case ABOUT_ROW:
                int aboutCount = com.val.carlauncher.platform.CarPlayModule.load() != null ? 8 : 6;
                if (index == aboutCount - 1) settings.openOpenSource();
                else if (index == aboutCount) settings.restartSetup();
                break;
            case MUSIC_PREV:
                data.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                break;
            case MUSIC_PLAY:
                data.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                break;
            case MUSIC_NEXT:
                data.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
                break;
            case NAV_SEARCH:
                navigation.showDestinationDialog();
                break;
            case NAV_OPEN:
                navigation.openNavigation();
                break;
            case NAV_PIP_SETTINGS:
                navigation.closeNavWindow();
                {
                    String pkg = data.selection(KEY_NAV_PKG, DEFAULT_NAV_PKG);
                    if (!launcher.launchPackage(pkg)) launcher.launchPackage(DEFAULT_NAV_PKG);
                    break;
                }
            case APP:
                launcher.launchApp(app);
                break;
            case SETTING:
                settings.onSettingTap(index);
                break;
            case LAUNCHER_SETTING:
                settings.onLauncherSettingTap(index);
                break;
            case PERMISSIONS:
                data.access.requestMissingPermissions();
                break;
        }
    }
}
