package com.val.carlauncher.platform;

import android.app.Activity;
import android.graphics.Point;
import android.os.Handler;
import android.util.Log;
import java.io.FileInputStream;
import java.util.Properties;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Only optional providers know the vendor services, native API and broadcasts. */
public final class PlatformManager {
    private final RuntimeProfile profile;
    public final AudioModule audio;
    private final Activity activity;

    public PlatformManager(Activity a, Handler handler, Runnable changed,
            BooleanSupplier auto, BooleanSupplier wake, BooleanSupplier guard,
            BooleanSupplier boot, Consumer<String> feedback) {
        activity = a;
        String device = detect();
        profile = new RuntimeProfile(device);
        AudioModule selected = new AudioModule() {};
        if ("TS18ser".equals(device)) {
            try {
                AudioModule candidate = Class.forName("com.val.carlauncher.platform.ts18.BluetoothAudio")
                        .asSubclass(AudioModule.class).getConstructor().newInstance();
                if (candidate.attach(a, handler, changed, auto, wake, guard, boot, feedback)) {
                    selected = candidate;
                    profile.register("BT", RuntimeProfile.Stage.Release);
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                Log.i("Platform", "Optional audio module unavailable", ex);
            }
        }
        audio = selected;
        Log.i("Platform", standard());
    }

    public boolean hasAudio() { return profile.has("BT"); }

    public String standard() {
        Point size = new Point();
        activity.getWindowManager().getDefaultDisplay().getRealSize(size);
        return profile.format(size.x, size.y);
    }

    private static String detect() {
        Properties props = new Properties();
        try (FileInputStream input = new FileInputStream("/system/build.prop")) {
            props.load(input);
        } catch (Exception e) {
            Log.d("Platform", "System build properties unavailable");
        }
        String tw = props.getProperty("ro.tw.version", "");
        String fota = props.getProperty("ro.fota.version", "");
        if (tw.isEmpty() && fota.isEmpty()) {
            try {
                java.lang.reflect.Method read = Class.forName("android.os.SystemProperties")
                        .getMethod("get", String.class, String.class);
                tw = (String) read.invoke(null, "ro.tw.version", "");
                fota = (String) read.invoke(null, "ro.fota.version", "");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Unknown devices retain only portable Android features.
            }
        }
        return RuntimeProfile.identify(tw, fota);
    }
}
