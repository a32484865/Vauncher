package com.val.carlauncher.ui;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;

final class Effects {
    static long pageSlideMs = 240,
            subPushMs = 253,
            cardSwipeMs = 173,
            appsSwipeMs = 173,
            switchMs = 180;
    static float subParallax = .3f;
    static final String[] curves = {
        "easeInOutCubic", "easeInOutCubic", "easeOutCubic", "easeOutCubic", "easeOutCubic"
    };

    static float ease(int index, float t) {
        t = Math.max(0, Math.min(t, 1));
        switch (curves[index]) {
            case "linear":
                return t;
            case "easeOutCubic":
                return 1 - (1 - t) * (1 - t) * (1 - t);
            default:
                return t < .5f ? 4 * t * t * t : 1 - 4 * (1 - t) * (1 - t) * (1 - t);
        }
    }

    static JSONObject load(Context c) {
        File f = new File(ThemeAssets.directory(c), "effects.json");
        if (f.isFile())
            try {
                return ThemeAssets.read(new FileInputStream(f));
            } catch (Exception e) {
                Log.w("Effects", "Invalid override", e);
            }
        try {
            return ThemeAssets.read(c.getAssets().open("effects.json"));
        } catch (Exception e) {
            Log.w("Effects", "Using defaults", e);
            return new JSONObject();
        }
    }

    static void apply(JSONObject config) {
        pageSlideMs = duration(config, "pageSlide", 240, 0);
        subPushMs = duration(config, "subPush", 253, 1);
        cardSwipeMs = duration(config, "cardSwipe", 173, 2);
        appsSwipeMs = duration(config, "appsSwipe", 173, 3);
        switchMs = duration(config, "switchToggle", 180, 4);
        JSONObject push = config.optJSONObject("subPush");
        double p = push == null ? .3 : push.optDouble("parallax", .3);
        subParallax = p >= 0 && p <= 1 ? (float) p : .3f;
    }

    private static long duration(JSONObject root, String name, long fallback, int index) {
        JSONObject obj = root.optJSONObject(name);
        String def = index < 2 ? "easeInOutCubic" : "easeOutCubic";
        String curve = obj == null ? def : obj.optString("easing", def);
        curves[index] =
                curve.equals("linear")
                                || curve.equals("easeInOutCubic")
                                || curve.equals("easeOutCubic")
                        ? curve
                        : def;
        long ms = obj == null ? fallback : obj.optLong("durationMs", fallback);
        return ms >= 1 && ms <= 2000 ? ms : fallback;
    }
}
