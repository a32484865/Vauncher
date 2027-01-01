package com.val.carlauncher.ui;

import static com.val.carlauncher.core.LauncherState.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.val.carlauncher.apps.AppInfo;

import java.util.List;

final class AppsRenderer {
    private final RenderSurface v;
    private final ScreenData host;
    private final Paint p;

    AppsRenderer(RenderSurface view) {
        v = view;
        host = v.host;
        p = v.p;
    }

    void drawApps(Canvas c) {
        v.topBar(c, "應用程式");
        List<AppInfo> apps = host.visibleApps();
        int pages = pageCount(apps.size());
        // sliding pages: current page follows the finger, neighbours
        // slide in from the sides
        c.save();
        c.clipRect(0, 96, v.DW(), 500);
        for (int pg = host.state().appsPage - 1; pg <= host.state().appsPage + 1; pg++) {
            if (pg < 0 || pg >= pages) continue;
            float offset = v.dragOffset + (pg - host.state().appsPage) * v.DW();
            if (Math.abs(offset) >= v.DW()) continue;
            drawAppsGridPage(c, apps, pg, offset, pg == host.state().appsPage && v.dragOffset == 0);
        }
        c.restore();
        if (apps.isEmpty()) {
            v.centeredText(c, "找不到應用程式", v.DW() / 2, 320, 22, true, Color.rgb(198, 212, 228));
        }
        // page dots
        for (int i = 0; i < pages; i++) {
            float cx = v.DW() / 2 + (i - (pages - 1) / 2f) * 26;
            v.fill(i == host.state().appsPage ? Color.WHITE : Color.argb(90, 255, 255, 255));
            c.drawCircle(cx, 486, 5, p);
        }
        v.bottomBar(c, 2);
    }

    void drawAppsGridPage(
            Canvas c, List<AppInfo> apps, int pg, float offsetX, boolean registerHits) {
        int start = pg * APPS_PER_PAGE;
        for (int i = 0; i < APPS_PER_PAGE && start + i < apps.size(); i++) {
            AppInfo app = apps.get(start + i);
            int col = i % 4, row = i / 4;
            float cx = v.layout.tabWidth() / 2 + col * v.layout.tabWidth() + offsetX;
            float cy = 196 + row * 168;
            if (cx < -120 || cx > v.DW() + 120) continue;
            RectF iconBox = v.rect(cx - 46, cy - 46, cx + 46, cy + 46);
            v.shadow(c, iconBox, 20);
            Bitmap icon = host.iconFor(app);
            if (icon != null) {
                c.save();
                Path clip = v.pathBuffer();
                clip.addRoundRect(iconBox, 20, 20, Path.Direction.CW);
                c.clipPath(clip);
                c.drawBitmap(icon, null, iconBox, v.bitmapPaint);
                c.restore();
            } else {
                v.grad(iconBox, Color.rgb(90, 110, 140), Color.rgb(50, 66, 90));
                v.rr(c, iconBox, 20);
                v.centeredText(
                        c,
                        app.label.substring(0, app.label.offsetByCodePoints(0, 1)),
                        cx,
                        cy,
                        40,
                        true,
                        Color.WHITE);
            }
            v.gloss(c, iconBox, 20, 64);
            v.stroke(c, iconBox, 20, Color.argb(90, 0, 0, 0), 1);
            String label = app.label;
            p.setTextSize(20);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            label = v.fit(label, v.layout.tabWidth() - 26);

            v.rawText(c, label, cx, cy + 78, 20, true, Color.WHITE, Paint.Align.CENTER, true);
            if (registerHits) {
                v.hits.add(
                        v.hit(
                                v.rect(
                                        cx - v.layout.tabWidth() / 2 + 8,
                                        cy - 60,
                                        cx + v.layout.tabWidth() / 2 - 8,
                                        cy + 92),
                                TapAction.APP,
                                start + i,
                                app));
            }
        }
    }
}
