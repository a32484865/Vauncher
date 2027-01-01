package com.val.carlauncher.ui;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.val.carlauncher.apps.AppInfo;
import com.val.carlauncher.localization.Strings;

import java.util.ArrayList;
import java.util.List;

abstract class RenderSurface extends View {
    final ScreenData host;
    final SettingRow.Press press = new SettingRow.Press();

    RenderSurface(Context context, ScreenData host) {
        super(context);
        this.host = host;
    }

    private static final float[][] GEAR = {
        {0, -23}, {0, 23}, {-23, 0}, {23, 0}, {-16, -16}, {16, -16}, {-16, 16}, {16, 16}
    };
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Layout layout = new Layout();

    float DW() {
        return layout.width;
    }

    // Each frame owns distinct rectangles until the next draw. A touch callback
    // must snapshot its payload if it survives beyond that frame.
    private final List<RectF> geometry = new ArrayList<>();
    private final List<HitTarget> targets = new ArrayList<>();
    int cursor;

    RectF rect(float l, float t, float r, float b) {
        if (cursor == geometry.size()) geometry.add(new RectF());
        RectF result = geometry.get(cursor++);
        result.set(l, t, r, b);
        return result;
    }

    HitTarget hit(RectF r, TapAction action, int index, AppInfo app) {
        int n = hits.size();
        if (n == targets.size()) targets.add(new HitTarget());
        HitTarget h = targets.get(n);
        h.rect = r;
        h.action = action;
        h.index = index;
        h.app = app;
        return h;
    }

    final List<HitTarget> hits = new ArrayList<>();
    float scale = 1f, offX = 0f, offY = 0f;
    Bitmap linenCache;
    Bitmap topStatusBmp, dockBmp, dockSelectedBmp, subBgBmp;
    final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint reflection = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Matrix reflectionMatrix = new Matrix();
    final Paint.FontMetrics fm = new Paint.FontMetrics();
    final Path scratch = new Path();

    Path pathBuffer() {
        scratch.rewind();
        return scratch;
    }

    final RectF screen = new RectF();
    Runnable cardFrame, appsFrame;
    boolean ignoreGesture;
    float downX, downY;
    float dragOffset = 0f; // apps page slide offset (design px)

    boolean appsAnimating = false;
    float cardDrag = 0f;
    float listScroll;
    float listBase;
    int listRows;
    boolean cardAnimating = false;
    boolean cardTouch = false;
    long downAt;
    boolean longPressed;
    final Handler touchHandler = new Handler(Looper.getMainLooper());
    Runnable longPressTask;

    // ----- paint helpers (design coordinates 1024x600) -----

    String fit(String text, float maxWidth) {
        if (p.measureText(text) <= maxWidth) return text;
        int n = p.breakText(text, true, Math.max(0, maxWidth - p.measureText("…")), null);
        if (n > 0 && Character.isHighSurrogate(text.charAt(n - 1))) n--;
        return text.substring(0, n) + "…";
    }

    void fill(int color) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.clearShadowLayer();
    }

    // Bounded, per-view shader cache. Theme colours and coordinates are part of each key.
    private LinearGradient navShader, backShader;
    private float backTop, backBottom;
    private int nav0, nav1, nav2, nav3;
    private static final float[] BAR_STOPS = {0f, 0.45f, 0.55f, 1f};
    private final Gradient[] gradients = new Gradient[48];
    private int nextGradient;

    private static final class Gradient {
        float top, bottom, stop;
        int a, b, c;
        LinearGradient shader;
    }

    void grad(RectF rect, int a, int b) {
        gradient(rect, a, b, b, 0);
    }

    void grad3(RectF rect, int a, int b, int c) {
        gradient(rect, a, b, c, .5f);
    }

    void gradient(RectF rect, int a, int b, int c, float stop) {
        p.setStyle(Paint.Style.FILL);
        p.clearShadowLayer();
        p.setAlpha(255);
        for (Gradient entry : gradients) {
            if (entry == null) break;
            if (entry.a == a
                    && entry.b == b
                    && entry.c == c
                    && entry.stop == stop
                    && entry.top == rect.top
                    && entry.bottom == rect.bottom) {
                p.setShader(entry.shader);
                return;
            }
        }
        Gradient entry = gradients[nextGradient];
        if (entry == null) gradients[nextGradient] = entry = new Gradient();
        nextGradient = (nextGradient + 1) % gradients.length;
        entry.top = rect.top;
        entry.bottom = rect.bottom;
        entry.stop = stop;
        entry.a = a;
        entry.b = b;
        entry.c = c;
        entry.shader =
                stop == 0
                        ? new LinearGradient(
                                0, rect.top, 0, rect.bottom, a, b, Shader.TileMode.CLAMP)
                        : new LinearGradient(
                                0,
                                rect.top,
                                0,
                                rect.bottom,
                                new int[] {a, b, c},
                                new float[] {0, stop, 1},
                                Shader.TileMode.CLAMP);
        p.setShader(entry.shader);
    }

    void rr(Canvas c, RectF r, float radius) {
        c.drawRoundRect(r, radius, radius, p);
    }

    void stroke(Canvas c, RectF r, float radius, int color, float width) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        p.clearShadowLayer();
        c.drawRoundRect(r, radius, radius, p);
        p.setStyle(Paint.Style.FILL);
    }

    void gloss(Canvas c, RectF r, float radius, int alpha) {
        c.save();
        Path clip = pathBuffer();
        clip.addRoundRect(r, radius, radius, Path.Direction.CW);
        c.clipPath(clip);
        fill(Color.argb(alpha, 255, 255, 255));
        RectF oval =
                rect(
                        r.left - r.width() * 0.25f,
                        r.top - r.height() * 1.15f,
                        r.right + r.width() * 0.25f,
                        r.top + r.height() * 0.62f);
        c.drawArc(oval, 0, 180, true, p);
        c.restore();
    }

    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    void shadow(Canvas c, RectF r, float radius) {
        Paint p = shadowPaint;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.TRANSPARENT);
        p.setShadowLayer(10, 0, 5, Color.argb(150, 0, 0, 0));
        RectF s = rect(r.left, r.top + 2, r.right, r.bottom + 2);
        c.drawRoundRect(s, radius, radius, p);
        p.clearShadowLayer();
    }

    void text(
            Canvas c,
            String s,
            float x,
            float y,
            float size,
            boolean bold,
            int color,
            Paint.Align align,
            boolean withShadow) {
        rawText(c, Strings.t(s), x, y, size, bold, color, align, withShadow);
    }

    void rawText(
            Canvas c,
            String s,
            float x,
            float y,
            float size,
            boolean bold,
            int color,
            Paint.Align align,
            boolean withShadow) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(size);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextAlign(align);
        if (withShadow) {
            p.setColor(Color.argb(170, 0, 0, 0));
            c.drawText(s, x, y + 1.5f, p);
        }
        p.setColor(color);
        c.drawText(s, x, y, p);
    }

    void centeredText(Canvas c, String s, float cx, float cy, float size, boolean bold, int color) {

        p.setTextSize(size);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.getFontMetrics(fm);
        float y = cy - (fm.ascent + fm.descent) / 2f;
        text(c, s, cx, y, size, bold, color, Paint.Align.CENTER, true);
    }

    // ----- background / chrome -----

    void topBar(Canvas c, String title) {
        topBarMorph(c, title, null, 1f);
    }

    /**
     * Title bar; when morph < 1 the "設定" title is travelling into the back-button position while
     * the subpage title fades in.
     */
    void topBarMorph(Canvas c, String title, String backLabel, float morph) {

        if (topStatusBmp != null) {
            c.drawBitmap(topStatusBmp, null, rect(0, 0, DW(), 96), bitmapPaint);
        } else {
            RectF bar = rect(0, 0, DW(), 40);
            grad(bar, Theme.STATUS_BAR_TOP, Theme.STATUS_BAR_BOTTOM);
            c.drawRect(bar, p);
        }
        String date = host.dateText();
        text(c, date, 24, 26, 16, true, Theme.DATE_TEXT, Paint.Align.LEFT, true);
        String time = host.timeText();
        centeredText(c, time, DW() / 2, 20, 20, true, Color.WHITE);
        int col = host.bluetooth() ? Color.rgb(92, 190, 255) : Color.rgb(150, 158, 168);
        drawBluetooth(c, DW() - 34, 20, col);
        RectF nav = rect(0, 40, DW(), 96);
        if (topStatusBmp == null) {
            if (navShader == null
                    || nav0 != Theme.NAV_BAR_0
                    || nav1 != Theme.NAV_BAR_1
                    || nav2 != Theme.NAV_BAR_2
                    || nav3 != Theme.NAV_BAR_3) {
                nav0 = Theme.NAV_BAR_0;
                nav1 = Theme.NAV_BAR_1;
                nav2 = Theme.NAV_BAR_2;
                nav3 = Theme.NAV_BAR_3;
                navShader =
                        new LinearGradient(
                                0,
                                40,
                                0,
                                96,
                                new int[] {nav0, nav1, nav2, nav3},
                                BAR_STOPS,
                                Shader.TileMode.CLAMP);
            }
            p.setShader(navShader);
            p.setAlpha(255);
            p.setStyle(Paint.Style.FILL);
            c.drawRect(nav, p);
            p.setShader(null);
            p.setStrokeWidth(1);
            p.setColor(Color.argb(130, 255, 255, 255));
            c.drawLine(0, 40, DW(), 40, p);
            p.setStrokeWidth(2);
            p.setColor(Color.rgb(52, 72, 98));
            c.drawLine(0, 95, DW(), 95, p);
        }

        if (backLabel == null) {
            embossedTitle(c, title, DW() / 2, 32, 255);
            return;
        }
        // back button fades in as the parent title shrinks into it
        int btnAlpha = (int) (255 * morph);
        if (btnAlpha > 0) drawBackButton(c, btnAlpha);
        float sx = DW() / 2 + (59 - DW() / 2) * morph;
        float size = 32 + (22 - 32) * morph;
        int alpha = 255;
        embossedTitle(c, backLabel, sx, size, alpha);
        if (morph > 0.25f) {
            float t2 = Math.min(1f, (morph - 0.25f) / 0.75f);
            int a2 = (int) (255 * t2);
            float x2 = DW() / 2 + 60 * (1 - t2);
            embossedTitle(c, title, x2, 32, a2);
        }
        if (morph >= 1f) {
            hits.add(hit(rect(8, 42, 112, 96), TapAction.BACK, 0, null));
        }
    }

    void embossedTitle(Canvas c, String title, float cx, float size, int alpha) {
        title = Strings.t(title);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(size);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = p.getFontMetrics();
        float y = 68 - (fm.ascent + fm.descent) / 2f;
        p.setColor(Color.argb((int) (alpha * 0.86f), 70, 92, 120));
        c.drawText(title, cx, y + 1.5f, p);
        p.setColor(Color.argb(alpha, 255, 255, 255));
        c.drawText(title, cx, y, p);
    }

    /**
     * iOS 6 arrow back button; label is the parent menu name, centred on the whole button including
     * the arrow.
     */
    void drawBackButton(Canvas c, int alpha) {
        float x0 = 14, y0 = 47, x1 = 104, y1 = 89, depth = 20, r = 11;
        Path path = pathBuffer();
        path.moveTo(x0, (y0 + y1) / 2);
        path.lineTo(x0 + depth, y0);
        path.lineTo(x1 - r, y0);
        path.quadTo(x1, y0, x1, y0 + r);
        path.lineTo(x1, y1 - r);
        path.quadTo(x1, y1, x1 - r, y1);
        path.lineTo(x0 + depth, y1);
        path.close();
        c.save();
        c.clipPath(path);
        RectF box = rect(x0, y0, x1, y1);
        p.setStyle(Paint.Style.FILL);
        if (backShader == null || backTop != y0 || backBottom != y1) {
            backTop = y0;
            backBottom = y1;
            backShader =
                    new LinearGradient(
                            0,
                            y0,
                            0,
                            y1,
                            new int[] {
                                Color.rgb(110, 138, 172), Color.rgb(78, 106, 142),
                                Color.rgb(58, 84, 120), Color.rgb(44, 68, 100)
                            },
                            BAR_STOPS,
                            Shader.TileMode.CLAMP);
        }
        p.setAlpha(alpha);
        p.setShader(backShader);
        c.drawRect(box, p);
        p.setShader(null);
        fill(Color.argb((int) (alpha * 0.22f), 255, 255, 255));
        c.drawRect(x0, y0, x1, y0 + (y1 - y0) * 0.45f, p);
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(Color.argb(alpha, 52, 72, 98));
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private Bitmap bluetoothIcon;

    void drawBluetooth(Canvas c, float cx, float cy, int col) {
        if (bluetoothIcon == null) {
            try (java.io.InputStream in = getContext().getAssets().open("bluetooth.png")) {
                bluetoothIcon = android.graphics.BitmapFactory.decodeStream(in);
            } catch (Exception ignored) {
            }
        }
        if (bluetoothIcon == null) return;
        float h = 22, w = h * bluetoothIcon.getWidth() / bluetoothIcon.getHeight();
        for (int pass = 0; pass < 2; pass++) {
            float oy = pass == 0 ? 1 : 0;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColorFilter(
                    new android.graphics.PorterDuffColorFilter(
                            pass == 0 ? Color.argb(150, 0, 0, 0) : col,
                            android.graphics.PorterDuff.Mode.SRC_IN));
            c.drawBitmap(bluetoothIcon, null, rect(cx - w / 2, cy - h / 2 + oy, cx + w / 2, cy + h / 2 + oy), p);
        }
        p.setColorFilter(null);
    }

    void tabGlyph(Canvas c, int idx, float cx, float cy, int color) {
        fill(color);
        p.setStrokeJoin(Paint.Join.ROUND);
        if (idx == 0) {
            Path path = pathBuffer();
            float[][] pts = {
                {-19, 1}, {0, -20}, {19, 1}, {13, 1}, {13, 18}, {4, 18}, {4, 7}, {-4, 7}, {-4, 18},
                {-13, 18}, {-13, 1}
            };
            path.moveTo(cx + pts[0][0], cy + pts[0][1]);
            for (int i = 1; i < pts.length; i++) path.lineTo(cx + pts[i][0], cy + pts[i][1]);
            path.close();
            c.drawPath(path, p);
        } else if (idx == 1) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4);
            c.drawRoundRect(rect(cx - 24, cy - 17, cx + 24, cy + 17), 8, 8, p);
            p.setStyle(Paint.Style.FILL);
            Path tri = pathBuffer();
            tri.moveTo(cx - 7, cy - 10);
            tri.lineTo(cx - 7, cy + 10);
            tri.lineTo(cx + 11, cy);
            tri.close();
            c.drawPath(tri, p);
        } else if (idx == 2) {
            for (float dx = -18; dx <= 3; dx += 21) {
                for (float dy = -18; dy <= 3; dy += 21) {
                    c.drawRoundRect(rect(cx + dx, cy + dy, cx + dx + 16, cy + dy + 16), 4, 4, p);
                }
            }
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4);
            c.drawCircle(cx, cy, 17, p);
            c.drawCircle(cx, cy, 6, p);
            for (float[] pt : GEAR) {
                c.drawLine(cx + pt[0] * 0.72f, cy + pt[1] * 0.72f, cx + pt[0], cy + pt[1], p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }

    int lerpColor(int a, int b, float t) {
        return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    void bottomBar(Canvas c, int selected) {
        float by = 508;
        float tabW = layout.tabWidth();
        if (dockBmp != null) {
            c.drawBitmap(dockBmp, null, rect(0, by, DW(), 600), bitmapPaint);
        } else {
            RectF bar = rect(0, by, DW(), 600);
            grad3(bar, Theme.TAB_BAR_0, Theme.TAB_BAR_2, Theme.TAB_BAR_3);
            c.drawRect(bar, p);
        }
        int target = selected;

        if (dockSelectedBmp != null) {
            c.drawBitmap(
                    dockSelectedBmp,
                    null,
                    rect(target * tabW, by, (target + 1) * tabW, 600),
                    bitmapPaint);
        } else {
            RectF sel = rect(target * tabW, by, (target + 1) * tabW, 600);
            grad3(sel, Theme.PILL_0, Theme.PILL_1, Theme.PILL_2);
            c.drawRect(sel, p);
        }
        String[] labels = {"主畫面", "CarPlay", "應用程式", "設定"};
        for (int i = 0; i < 4; i++) {
            float cx = i * tabW + tabW / 2;
            int col = i == target ? Theme.ACCENT_SELECTED : Theme.TAB_INACTIVE_ICON;
            tabGlyph(c, i, cx, by + 33, col);
            text(c, labels[i], cx, by + 78, 16, true, col, Paint.Align.CENTER, true);
            hits.add(hit(rect(i * tabW, by, (i + 1) * tabW, 600), TapAction.TAB, i, null));
        }
    }

    void topBarSlide(Canvas c, String fromTitle, String toTitle, int dir, float eased) {

        if (topStatusBmp != null) {
            c.drawBitmap(topStatusBmp, null, rect(0, 0, DW(), 96), bitmapPaint);
        } else {
            RectF bar = rect(0, 0, DW(), 40);
            grad(bar, Theme.STATUS_BAR_TOP, Theme.STATUS_BAR_BOTTOM);
            c.drawRect(bar, p);
            RectF nav = rect(0, 40, DW(), 96);
            grad3(nav, Theme.NAV_BAR_0, Theme.NAV_BAR_2, Theme.NAV_BAR_3);
            c.drawRect(nav, p);
        }
        String date = host.dateText();
        text(c, date, 24, 26, 16, true, Theme.DATE_TEXT, Paint.Align.LEFT, true);
        String time = host.timeText();
        centeredText(c, time, DW() / 2, 20, 20, true, Color.WHITE);
        int col = host.bluetooth() ? Color.rgb(92, 190, 255) : Color.rgb(150, 158, 168);
        drawBluetooth(c, DW() - 34, 20, col);
        c.save();
        c.clipRect(0, 40, DW(), 96);
        embossedTitle(c, fromTitle, DW() / 2 - dir * eased * DW(), 32, 255);
        embossedTitle(c, toTitle, DW() / 2 + dir * (1f - eased) * DW(), 32, 255);
        c.restore();
    }

    String navAppLabel() {
        String pkg = host.selection(KEY_NAV_PKG, DEFAULT_NAV_PKG);
        return host.label(pkg, "Google Maps");
    }

    /** Blue check = GPS ok, red cross = GPS error. */
    void drawStatusMark(Canvas c, float cx, float cy, boolean ok) {
        fill(ok ? Color.rgb(46, 140, 240) : Color.rgb(222, 56, 44));
        c.drawCircle(cx, cy, 10, p);
        stroke(
                c,
                rect(cx - 10, cy - 10, cx + 10, cy + 10),
                10,
                ok ? Color.rgb(200, 228, 255) : Color.rgb(255, 205, 198),
                2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(Color.WHITE);
        if (ok) {
            Path check = pathBuffer();
            check.moveTo(cx - 4.5f, cy);
            check.lineTo(cx - 1, cy + 4);
            check.lineTo(cx + 5.5f, cy - 4.5f);
            c.drawPath(check, p);
        } else {
            c.drawLine(cx - 4, cy - 4, cx + 4, cy + 4, p);
            c.drawLine(cx + 4, cy - 4, cx - 4, cy + 4, p);
        }
        p.setStyle(Paint.Style.FILL);
    }
}
