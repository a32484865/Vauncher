package com.val.carlauncher;

import static com.val.carlauncher.core.AppIdentity.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.startup.StartupCoordinator;
import com.val.carlauncher.startup.WakeGate;

public class WakeService extends Service implements DisplayManager.DisplayListener {
    private DisplayManager displays;
    private int displayState = Display.STATE_UNKNOWN;

    private void sleep() {
        gate.sleep(android.os.SystemClock.elapsedRealtime(), StartupCoordinator.pending());
        StartupCoordinator.cancel();
    }

    private void wake(String source) {
        if (!gate.wake(android.os.SystemClock.elapsedRealtime())) return;
        Log.i("Wake", "Wake via " + source + ", overlay=" + Settings.canDrawOverlays(this));
        StartupCoordinator.begin(this, false, null);
    }

    @Override
    public void onDisplayAdded(int id) {}

    @Override
    public void onDisplayRemoved(int id) {}

    @Override
    public void onDisplayChanged(int id) {
        if (id != Display.DEFAULT_DISPLAY) return;
        Display display = displays.getDisplay(id);
        if (display == null) return;
        int previous = displayState;
        displayState = display.getState();
        if (previous == displayState) return;
        if (displayState == Display.STATE_OFF) sleep();
        else if (gate.asleep() && displayState == Display.STATE_ON) wake("display");
    }

    private final WakeGate gate = new WakeGate();
    private final BroadcastReceiver screenReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    String action = intent.getAction();
                    if (Intent.ACTION_SCREEN_OFF.equals(action)) sleep();
                    else if (Intent.ACTION_SCREEN_ON.equals(action)
                            || (Intent.ACTION_USER_PRESENT.equals(action) && gate.asleep())
                            || (Intent.ACTION_POWER_CONNECTED.equals(action)
                                    && gate.asleep()
                                    && getSystemService(android.os.PowerManager.class)
                                            .isInteractive())) wake(action);
                }
            };

    static void start(Context context) {
        try {
            Intent i = new Intent(context, WakeService.class);
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i);
            else context.startService(i);
        } catch (Exception ex) {
            android.util.Log.w("Wake", "Wake service operation failed", ex);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        loadLanguage(open(this));
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        displays = getSystemService(DisplayManager.class);
        if (displays != null) {
            displays.registerDisplayListener(this, null);
            onDisplayChanged(Display.DEFAULT_DISPLAY);
        }
        registerReceiver(screenReceiver, filter);
    }

    private Notification buildNotification() {
        String channelId = "launcher_wake_min";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(channelId) == null) {
                NotificationChannel ch =
                        new NotificationChannel(
                                channelId,
                                Strings.t("Launcher 喚醒"),
                                NotificationManager.IMPORTANCE_MIN);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
        Intent open = StartupCoordinator.homeIntent(this);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b =
                Build.VERSION.SDK_INT >= 26
                        ? new Notification.Builder(this, channelId)
                        : new Notification.Builder(this);
        return b.setOnlyAlertOnce(true)
                .setContentTitle(LAUNCHER_NAME)
                .setContentText(Strings.t("轉開鑰匙時自動回到主畫面"))
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) Log.i("Wake", "Service restarted, listening for screen on");
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, buildNotification(), 0x00000001); else startForeground(1, buildNotification());
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        try {
            if (displays != null) displays.unregisterDisplayListener(this);
            unregisterReceiver(screenReceiver);
        } catch (Exception ex) {
            android.util.Log.w("Wake", "Wake service operation failed", ex);
        }
        StartupCoordinator.cancel();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
