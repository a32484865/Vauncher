package com.val.carlauncher;

import static com.val.carlauncher.core.LauncherState.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import android.os.Handler;

import com.val.carlauncher.apps.AppInfo;
import com.val.carlauncher.apps.AppRepository;
import com.val.carlauncher.bluetooth.BluetoothMonitor;
import com.val.carlauncher.platform.PlatformManager;
import com.val.carlauncher.platform.AudioModule;
import com.val.carlauncher.core.LauncherController;
import com.val.carlauncher.core.LauncherState;
import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.media.MediaFeed;
import com.val.carlauncher.permissions.PermissionManager;
import com.val.carlauncher.ui.ScreenData;
import com.val.carlauncher.vehicle.DriveMonitor;
import com.val.carlauncher.vehicle.VehicleImageManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

final class Dashboard implements ScreenData {
    private final Activity activity;
    private final LauncherController controller;
    private final Runnable redraw;
    private final Handler ticker;
    final SharedPreferences prefs;
    final AppRepository repository;
    final PermissionManager access;
    final VehicleImageManager photos;
    private final BluetoothMonitor bluetooth;
    private final PlatformManager platform;
    final AudioModule btAudio;
    public boolean hasBluetoothAudio() { return platform.hasAudio(); }
    public String runtimeStandard() { return platform.standard(); }

    private final MediaFeed media;
    private boolean visible, approximate;
    private boolean[] permissions = new boolean[5];
    private final DriveMonitor drive;
    private String dateText = "", timeText = "";

    private final Runnable tick = this::clock;

    Dashboard(
            Activity activity,
            LauncherController controller,
            Handler ticker,
            java.util.concurrent.ExecutorService worker,
            Runnable redraw) {
        this.activity = activity;
        this.controller = controller;
        this.redraw = redraw;
        this.ticker = ticker;
        prefs = open(activity);
        loadLanguage(prefs);
        access = new PermissionManager(activity);
        media = new MediaFeed(activity, ticker, this::musicTick, MediaListenerService.class);
        repository = new AppRepository(activity, ticker, this::catalogChanged, redraw);
        photos = new VehicleImageManager(activity, ticker, worker, redraw);
        bluetooth = new BluetoothMonitor(activity, ticker, redraw);
        platform = new PlatformManager(activity, ticker, redraw,
                () -> option(KEY_BT_AUTO, false), () -> option(KEY_BT_WAKE, false),
                () -> option(KEY_BT_GUARD, true), () -> option(KEY_BOOT_CARPLAY, false),
                text -> android.widget.Toast.makeText(activity, Strings.t(text),
                        android.widget.Toast.LENGTH_LONG).show());
        btAudio = platform.audio;
        drive =
                new DriveMonitor(
                        activity,
                        ticker,
                        () -> option(MPH, false),
                        () -> {
                            if (state().page == PAGE_HOME) redraw.run();
                        });
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_DATE_CHANGED);
        activity.registerReceiver(timeReceiver, f);
    }

    private void catalogChanged() {
        controller.catalogChanged(visibleApps().size());
        redraw.run();
    }

    public LauncherState state() {
        return controller.state();
    }

    public boolean bluetooth() {
        Integer status = btAudio.status();
        return status == null ? bluetooth.connected() : status != 0;
    }

    public String dateText() {
        return dateText;
    }

    public String timeText() {
        return timeText;
    }

    public int speed() {
        return drive.speed();
    }

    public boolean fixed() {
        return drive.fixed();
    }

    public String heading() {
        return drive.heading();
    }

    public boolean permission(int i) {
        return permissions[i];
    }

    public boolean approximate() {
        return approximate;
    }

    public boolean hasCarPhoto() {
        return photos.custom();
    }

    public Bitmap carBitmap() {
        return photos.carBitmap();
    }

    public List<AppInfo> visibleApps() {
        return repository.visibleApps();
    }

    public Bitmap iconFor(AppInfo app) {
        return repository.iconFor(app);
    }

    public String hiddenLabel() {
        return repository.hiddenCount() + Strings.t(" 個");
    }

    public String defaultCarplay() {
        return repository.defaultCarplay();
    }

    public String label(String pkg, String fallback) {
        return repository.label(pkg, fallback);
    }

    public boolean option(String key, boolean fallback) {
        return prefs.getBoolean(key, fallback);
    }

    public String selection(String key, String fallback) {
        return prefs.getString(key, fallback);
    }

    public float carScale() {
        return prefs.getFloat(KEY_CAR_SCALE, 0.82f);
    }

    public MediaMetadata metadata() {
        return media.metadata();
    }

    public PlaybackState playback() {
        return media.playback();
    }

    public boolean playing() {
        return media.playing();
    }

    public String player() {
        return media.player();
    }

    void start() {
        visible = true;
        drive.start(access.hasLocationPermission());
        clock();
    }

    void stop() {
        visible = false;
        drive.stop();
        media.stop();
        ticker.removeCallbacks(tick);
        ticker.removeCallbacks(progress);
    }

    void close() {
        stop();
        btAudio.close();
        bluetooth.close();
        activity.unregisterReceiver(timeReceiver);
        repository.close();
    }

    void refresh() {
        permissions = access.snapshot();
        approximate = access.approximate();
        if (visible && permissions[3] && prefs.getBoolean(KEY_MUSIC, true)) media.start();
        else media.stop();

        btAudio.refresh();
        bluetooth.refresh(permissions[1]);
        if (visible) drive.start(permissions[0]);
        redraw.run();
    }

    private final BroadcastReceiver timeReceiver =
            new BroadcastReceiver() {
                public void onReceive(Context c, Intent i) {
                    clock();
                }
            };

    void clock() {
        ticker.removeCallbacks(tick);
        if (!visible) return;
        Date now = new Date();
        dateText = new SimpleDateFormat(Strings.datePattern(), Strings.locale()).format(now);
        timeText = new SimpleDateFormat("HH:mm", Strings.locale()).format(now);
        redraw.run();
        ticker.postDelayed(tick, 60000 - now.getTime() % 60000);
        musicTick();
    }

    private final Runnable progress = this::musicTick;

    void musicTick() {
        ticker.removeCallbacks(progress);
        if (!visible
                || state().page != PAGE_HOME
                || state().cardPage != 0
                || !prefs.getBoolean(KEY_MUSIC, true)) return;
        redraw.run();
        if (media.playing()) ticker.postDelayed(progress, 1000);
    }

    void updateDrive() {
        drive.update();
    }

    void sendMediaKey(int code) {
        media.sendMediaKey(code);
    }
}
