package com.val.carlauncher.ui;

import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;

import com.val.carlauncher.apps.AppInfo;
import com.val.carlauncher.core.LauncherState;

import java.util.List;

public interface ScreenData {
    LauncherState state();

    boolean bluetooth();

    boolean hasBluetoothAudio();

    String runtimeStandard();

    String dateText();

    String timeText();

    int speed();

    boolean fixed();

    String heading();

    boolean permission(int index);

    boolean approximate();

    boolean hasCarPhoto();

    Bitmap carBitmap();

    List<AppInfo> visibleApps();

    Bitmap iconFor(AppInfo app);

    String hiddenLabel();

    String defaultCarplay();

    String label(String pkg, String fallback);

    boolean option(String key, boolean defaultValue);

    String selection(String key, String fallback);

    float carScale();

    MediaMetadata metadata();

    PlaybackState playback();

    boolean playing();

    String player();
}
