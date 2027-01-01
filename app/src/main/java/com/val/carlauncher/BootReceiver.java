package com.val.carlauncher;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.val.carlauncher.startup.StartupCoordinator;

/**
 * On boot, bring this launcher to the front. TS18/Topway firmware launches its stock launcher after
 * boot even when another app is the default home, so we wait a few seconds for the firmware to
 * settle, then take over. If "開機開啟 CarPlay" is enabled, the CarPlay app is opened instead.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }
        if (!open(context).getBoolean(KEY_WELCOME_DONE, false)) return;
        WakeService.start(context);
        final PendingResult task = goAsync();
        StartupCoordinator.begin(context, true, task::finish);
    }
}
