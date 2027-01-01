package com.val.carlauncher.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Log;

import com.val.carlauncher.images.Images;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

final class ThemeAssets {
    static final String DEFAULT = "iOS 6 Style";
    final String name;
    final JSONObject json;
    final Bitmap background, top, dock, selected, sub;

    static File directory(Context c) {
        File root = c.getExternalFilesDir(null);
        return root != null ? root : c.getFilesDir();
    }

    static JSONObject read(InputStream in) throws Exception {
        try (InputStream source = in;
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = source.read(buf)) != -1) {
                if (out.size() + n > 65536) throw new IOException("Settings too large");
                out.write(buf, 0, n);
            }
            return new JSONObject(out.toString("UTF-8"));
        }
    }

    private static InputStream open(Context ctx, String path) throws IOException {
        File f = new File(directory(ctx), path);
        return f.isFile() ? new FileInputStream(f) : ctx.getAssets().open(path);
    }

    private Bitmap picture(Context c, String key, int limit) {
        if (!json.optBoolean("useImages", true)) return null;
        String path = "Theme/" + name + "/" + key + "@x1.jpg";
        try {
            return Images.load(() -> open(c, path), limit);
        } catch (IOException | RuntimeException e) {
            Log.w("Theme", "Missing image: " + key);
            return null;
        }
    }

    ThemeAssets(Context c, String requested, int width) throws Exception {
        this(c, requested, width, false);
    }

    ThemeAssets(Context c, String requested, int width, boolean builtIn) throws Exception {
        if (requested.contains("/") || requested.startsWith("."))
            throw new IOException("Theme name");
        name = requested;
        String path = "Theme/" + name + "/theme.json";
        json = read(builtIn ? c.getAssets().open(path) : open(c, path));
        top = picture(c, "topstatus", 2048);
        dock = picture(c, "dock", 2048);
        selected = picture(c, "dock-selected", 512);
        sub = picture(c, "subbackground", 2048);
        Bitmap src = picture(c, "background", 2048);
        if (src == null) {
            background = null;
            return;
        }
        int w = src.getWidth(), h = src.getHeight();
        float scale = Math.max(width / (float) w, 600f / h);
        int cw = Math.min(w, Math.round(width / scale)), ch = Math.min(h, Math.round(600 / scale));
        int x = (w - cw) / 2, y = (h - ch) / 2;
        background = Bitmap.createBitmap(width, 600, Bitmap.Config.ARGB_8888);
        new Canvas(background)
                .drawBitmap(
                        src,
                        new Rect(x, y, x + cw, y + ch),
                        new Rect(0, 0, width, 600),
                        new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    void apply() {
        Theme.apply(name);
        Theme.useImages = json.optBoolean("useImages", true);
        JSONObject colors = json.optJSONObject("colors");
        if (colors != null) Theme.applyColors(colors);
    }
}
