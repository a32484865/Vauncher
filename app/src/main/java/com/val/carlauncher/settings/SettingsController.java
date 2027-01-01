package com.val.carlauncher.settings;

import static com.val.carlauncher.core.AppIdentity.*;
import static com.val.carlauncher.core.LauncherState.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import com.val.carlauncher.apps.AppInfo;
import com.val.carlauncher.apps.AppRepository;
import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.permissions.PermissionManager;
import com.val.carlauncher.vehicle.VehicleImageManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SettingsController {

    private final Activity activity;
    private final SharedPreferences prefs;
    private final Runnable redraw;
    private final AppRepository repository;
    private final PermissionManager permissions;
    private final VehicleImageManager photos;
    private final SettingsEvents events;

    public SettingsController(
            Activity activity,
            Runnable redraw,
            AppRepository repository,
            PermissionManager permissions,
            VehicleImageManager photos,
            SettingsEvents events) {
        this.activity = activity;
        this.redraw = redraw;
        this.repository = repository;
        this.permissions = permissions;
        this.photos = photos;
        this.events = events;
        prefs = open(activity);
    }

    private void toggleSetting(String key, boolean fallback) {
        prefs.edit().putBoolean(key, !prefs.getBoolean(key, fallback)).apply();
        if (KEY_MUSIC.equals(key)) events.musicChanged();
        redraw.run();
    }

    public void restartSetup() {
        new AlertDialog.Builder(activity)
                .setMessage(Strings.t("你確定要進行初次設定嗎？"))
                .setNegativeButton(Strings.t("取消"), null)
                .setPositiveButton(
                        Strings.t("確定"),
                        (d, w) -> {
                            prefs.edit().putBoolean(KEY_WELCOME_DONE, false).apply();
                            Intent i = new Intent();
                            i.setClassName(activity, "com.val.carlauncher.WelcomeActivity");
                            activity.startActivity(i);
                        })
                .show();
    }

    public void openOpenSource() {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_SOURCE_URL));
        i.setPackage("com.android.chrome");
        try {
            activity.startActivity(i);
        } catch (Exception e) {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_SOURCE_URL)));
            } catch (Exception ex) {
                android.util.Log.d("Launcher", "Optional operation unavailable", ex);
            }
        }
    }

    public void pickApp(String title, final String prefKey) {
        final List<AppInfo> apps = new ArrayList<>(repository.all());
        boolean carPlay = KEY_CARPLAY_PKG.equals(prefKey);
        if (carPlay) apps.removeIf(info -> activity.getPackageName().equals(info.pkg));
        int offset = carPlay && com.val.carlauncher.platform.CarPlayModule.load() != null ? 1 : 0;
        if (apps.isEmpty() && offset == 0) {
            Toast.makeText(activity, Strings.t("應用程式清單尚未就緒"), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[apps.size() + offset];
        if (offset == 1) labels[0] = Strings.t("內建 CarPlay");
        for (int i = 0; i < apps.size(); i++) labels[i + offset] = apps.get(i).label;
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setItems(
                        labels,
                        (dialog, which) -> {
                            prefs.edit().putString(prefKey, which < offset ? "" : apps.get(which - offset).pkg).apply();
                            Toast.makeText(
                                            activity,
                                            Strings.t("已設定為 ") + labels[which],
                                            Toast.LENGTH_SHORT)
                                    .show();
                            redraw.run();
                        })
                .setNegativeButton(Strings.t("取消"), null)
                .show();
    }

    public void onLauncherSettingTap(int index) {
        switch (index) {
            case 0:
                toggleSetting(KEY_BOOT_CARPLAY, false);
                break;
            case 1:
                pickApp(Strings.t("選擇 CarPlay 來源"), KEY_CARPLAY_PKG);
                break;
            case 2:
                {
                    final Set<String> hidden = repository.hiddenApps();
                    if (hidden.isEmpty()) {
                        Toast.makeText(activity, Strings.t("目前沒有隱藏的應用程式"), Toast.LENGTH_SHORT)
                                .show();
                        break;
                    }
                    final List<AppInfo> hiddenList = new ArrayList<>();
                    for (AppInfo a : repository.all())
                        if (hidden.contains(a.pkg)) hiddenList.add(a);
                    String[] labels = new String[hiddenList.size()];
                    for (int i = 0; i < hiddenList.size(); i++) labels[i] = hiddenList.get(i).label;
                    new AlertDialog.Builder(activity)
                            .setTitle(Strings.t("點按恢復顯示"))
                            .setItems(
                                    labels,
                                    (dialog, which) -> {
                                        repository.hide(hiddenList.get(which).pkg, false);
                                        redraw.run();
                                    })
                            .setNegativeButton(Strings.t("取消"), null)
                            .show();
                    break;
                }
            case 3:
                {
                    // Theme menu is driven by the folders inside assets/Theme:
                    // add a folder there and it appears here automatically.
                    final String[] items = events.themes();
                    new AlertDialog.Builder(activity)
                            .setTitle(Strings.t("主題"))
                            .setItems(
                                    items,
                                    (dialog, which) -> {
                                        events.theme(items[which]);
                                    })
                            .setNegativeButton(Strings.t("取消"), null)
                            .show();
                    break;
                }
            case 4:
                new AlertDialog.Builder(activity)
                        .setTitle(Strings.t("語言"))
                        .setItems(
                                Strings.NAMES,
                                (dialog, which) -> {
                                    prefs.edit()
                                            .putString(KEY_LANGUAGE, Strings.CODES[which])
                                            .apply();
                                    Strings.set(Strings.CODES[which]);
                                    events.languageChanged();
                                    redraw.run();
                                })
                        .setNegativeButton(Strings.t("取消"), null)
                        .show();
                break;
        }
    }

    public void onSettingTap(int index) {
        switch (index) {
            case 0:
                events.subpage(SUB_LAUNCHER);
                break;
            case 1:
                events.subpage(SUB_HOME);
                break;
            case 2:
                events.subpage(SUB_BLUETOOTH);
                break;
            case 3:
                events.subpage(SUB_PERM);
                break;
            case 4:
                try {
                    activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
                } catch (Exception ex) {
                    android.util.Log.d("Launcher", "Optional operation unavailable", ex);
                }
                break;

            case 5:
                events.subpage(SUB_ABOUT);
                break;
        }
    }

    public void onHomeSettingTap(int index) {
        switch (index) {
            case 0:
                {
                    String[] items = {
                        Strings.t("更換車圖照片"),
                        Strings.t("車圖放大"),
                        Strings.t("車圖縮小"),
                        Strings.t("恢復預設車圖")
                    };
                    new AlertDialog.Builder(activity)
                            .setTitle(Strings.t("主畫面車圖"))
                            .setItems(
                                    items,
                                    (dialog, which) -> {
                                        float scale = prefs.getFloat(KEY_CAR_SCALE, 0.82f);
                                        if (which == 0) {
                                            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                            i.addCategory(Intent.CATEGORY_OPENABLE);
                                            i.setType("image/*");
                                            try {
                                                activity.startActivityForResult(i, REQ_PICK_CAR);
                                            } catch (Exception e) {
                                                Toast.makeText(
                                                                activity,
                                                                Strings.t("無法開啟圖片選擇器"),
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        } else if (which == 1) {
                                            prefs.edit()
                                                    .putFloat(
                                                            KEY_CAR_SCALE,
                                                            Math.min(1.0f, scale + 0.06f))
                                                    .apply();
                                        } else if (which == 2) {
                                            prefs.edit()
                                                    .putFloat(
                                                            KEY_CAR_SCALE,
                                                            Math.max(0.4f, scale - 0.06f))
                                                    .apply();
                                        } else {
                                            photos.reset();
                                            prefs.edit().putFloat(KEY_CAR_SCALE, 0.82f).apply();
                                        }
                                        redraw.run();
                                    })
                            .setNegativeButton(Strings.t("取消"), null)
                            .show();
                    break;
                }
            case 1:
                pickApp(Strings.t("選擇導航 App"), KEY_NAV_PKG);
                break;
            case 2:
            case 3:
                toggleSetting(index == 2 ? KEY_SPEED_BG : KEY_MUSIC, true);
                break;
            case 4:
                prefs.edit().putBoolean(MPH, !prefs.getBoolean(MPH, false)).apply();
                events.speedChanged();
                redraw.run();
                break;
        }
    }

    public void onBluetoothSettingTap(int index) {
        switch (index) {
            case 0:
                events.bluetoothAudio(0);
                break;
            case 1:
            case 2:
            case 3:
                toggleSetting(index == 1 ? KEY_BT_AUTO : index == 2 ? KEY_BT_WAKE : KEY_BT_GUARD, index == 3);
                events.bluetoothAudio(-1);
                if (prefs.getBoolean(KEY_BT_GUARD, true))
                    Toast.makeText(activity, Strings.t("CarPlay 狀態不明時只允許手動切換"), Toast.LENGTH_LONG).show();
                break;
            case 4:
                new AlertDialog.Builder(activity)
                        .setTitle(Strings.t("藍芽備用控制"))
                        .setItems(new String[]{Strings.t("XT 補連目前手機"), Strings.t("DoFun 播放／暫停")},
                                (dialog, which) -> events.bluetoothAudio(which + 1))
                        .setNegativeButton(Strings.t("取消"), null).show();
                redraw.run();
                break;
        }
    }

    public void onAppLongPress(final AppInfo app) {
        String[] items = {Strings.t("隱藏此應用程式"), Strings.t("App 資訊"), Strings.t("解除安裝")};
        new AlertDialog.Builder(activity)
                .setTitle(app.label)
                .setItems(
                        items,
                        (dialog, which) -> {
                            if (which == 0) {
                                repository.hide(app.pkg, true);
                                redraw.run();
                            } else if (which == 1) {
                                try {
                                    Intent i =
                                            new Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                    i.setData(Uri.parse("package:" + app.pkg));
                                    activity.startActivity(i);
                                } catch (Exception ex) {
                                    android.util.Log.d(
                                            "Launcher", "Optional operation unavailable", ex);
                                }
                            } else {
                                try {
                                    Intent i = new Intent(Intent.ACTION_DELETE);
                                    i.setData(Uri.parse("package:" + app.pkg));
                                    activity.startActivity(i);
                                } catch (Exception ex) {
                                    android.util.Log.d(
                                            "Launcher", "Optional operation unavailable", ex);
                                }
                            }
                        })
                .setNegativeButton(Strings.t("取消"), null)
                .show();
    }
}
