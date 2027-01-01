package com.val.carlauncher.ui;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.media.PlaybackProgress;

final class HomeRenderer {
    private final RenderSurface v;
    private final ScreenData host;
    private final Paint p;

    HomeRenderer(RenderSurface view) {
        v = view;
        host = v.host;
        p = v.p;
    }

    final float[] lines = new float[260 * 4];
    final RectF metalBox = new RectF();
    final Path[] digitPaths = new Path[9];
    float digitWidth;
    final String[] digitsMap = {
        "abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abfgcd"
    };

    void drawHome(Canvas c) {
        v.topBar(c, "主畫面");
        drawMapCard(c, v.layout.navBox());
        drawSpeedCard(c, v.layout.speedBox());
        drawSwipeCard(c, v.layout.swipeCardBox());
        v.bottomBar(c, 0);
    }

    /**
     * Navigation panel: no fake map. Real Google navigation runs in the requested freeform window
     * when supported.
     */
    void drawMapCard(Canvas c, RectF box) {
        v.shadow(c, box, 18);
        v.grad(box, Theme.NAV_PANEL_TOP, Theme.NAV_PANEL_BOTTOM);
        v.rr(c, box, 18);
        v.stroke(c, box, 18, Color.argb(130, 150, 185, 225), 1);
        float cx = box.centerX();

        // bottom buttons
        RectF openBtn = v.rect(box.left + 28, box.bottom - 64, box.centerX() - 8, box.bottom - 18);
        RectF pipBtn = v.rect(box.centerX() + 8, box.bottom - 64, box.right - 28, box.bottom - 18);
        v.grad(openBtn, Color.rgb(86, 170, 250), Color.rgb(24, 110, 220));
        v.rr(c, openBtn, 12);
        v.gloss(c, openBtn, 12, 60);
        v.centeredText(c, "開啟導航視窗", openBtn.centerX(), openBtn.centerY(), 19, true, Color.WHITE);
        v.grad(pipBtn, Color.rgb(96, 110, 130), Color.rgb(52, 66, 86));
        v.rr(c, pipBtn, 12);
        v.gloss(c, pipBtn, 12, 50);
        v.centeredText(c, "全螢幕開啟", pipBtn.centerX(), pipBtn.centerY(), 19, true, Color.WHITE);

        v.hits.add(v.hit(openBtn, TapAction.NAV_OPEN, 0, null));
        v.hits.add(v.hit(pipBtn, TapAction.NAV_PIP_SETTINGS, 0, null));
    }

    void drawSpeedCard(Canvas c, RectF box) {
        v.shadow(c, box, 18);
        v.grad3(box, Theme.SPEED_CARD_0, Theme.SPEED_CARD_1, Theme.SPEED_CARD_2);
        v.rr(c, box, 18);
        // brushed metal lines
        p.setShader(null);
        p.setStrokeWidth(1);
        if (!metalBox.equals(box)) {
            metalBox.set(box);
            java.util.Random rnd = new java.util.Random(6);
            for (int i = 0; i < lines.length; i += 4) {
                float y = box.top + 4 + rnd.nextFloat() * (box.height() - 8);
                float x = box.left + 4 + rnd.nextFloat() * (box.width() - 64);
                lines[i] = x;
                lines[i + 1] = y;
                lines[i + 2] = x + 20 + rnd.nextFloat() * 35;
                lines[i + 3] = y;
            }
        }
        p.setColor(Color.argb(12, 255, 255, 255));
        c.drawLines(lines, p);
        for (int corner = 0; corner < 4; corner++) {
            float screwX = (corner & 1) == 0 ? box.left + 16 : box.right - 16;
            float screwY = corner < 2 ? box.top + 16 : box.bottom - 16;
            v.fill(Color.rgb(170, 182, 196));
            c.drawCircle(screwX, screwY, 6, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1);
            p.setColor(Color.rgb(40, 50, 62));
            c.drawCircle(screwX, screwY, 6, p);
            p.setStrokeWidth(2);
            p.setColor(Color.rgb(70, 84, 100));
            c.drawLine(screwX - 4, screwY, screwX + 4, screwY, p);
            p.setStyle(Paint.Style.FILL);
        }
        float cx = box.centerX();
        v.centeredText(c, "時速", cx - 14, box.top + 28, 24, true, Color.WHITE);
        v.drawStatusMark(c, cx + 34, box.top + 28, host.fixed());
        v.text(
                c,
                host.heading(),
                box.right - 26,
                box.top + 28,
                17,
                true,
                Color.rgb(205, 220, 235),
                Paint.Align.RIGHT,
                true);

        // matte LCD window, no gloss
        RectF lcd = v.rect(box.left + 42, box.top + 58, box.right - 42, box.bottom - 22);
        if (host.option(KEY_SPEED_BG, true)) {
            v.grad(lcd, Theme.LCD_TOP, Theme.LCD_BOTTOM);
            v.rr(c, lcd, 14);
            v.stroke(c, lcd, 14, Color.argb(170, 0, 0, 0), 2);
        }

        String digits = host.speed() < 0 ? "---" : String.valueOf(Math.min(host.speed(), 999));
        float lcdCx = lcd.centerX(), lcdCy = lcd.centerY();
        float unitW = lcd.width() / 282f;

        int start = 3 - digits.length();
        for (int i = 0; i < digits.length(); i++) {
            drawNineSegment(
                    c,
                    lcdCx + (-112 + 64 * (start + i)) * unitW,
                    lcdCy,
                    50 * unitW,
                    80,
                    host.speed() < 0 ? -1 : digits.charAt(i) - '0',
                    Theme.ACCENT_LIGHT);
        }
        v.centeredText(
                c,
                host.option(MPH, false) ? "mph" : "km/h",
                lcdCx + 94 * unitW,
                lcdCy + 22,
                21,
                true,
                Color.rgb(150, 205, 240));
    }

    /** Nine-segment digit; unlit segments are not drawn (no dark ghost). */
    void drawNineSegment(Canvas c, float cx, float cy, float w, float h, int digit, int color) {
        // segments: a top, b upper-right, c lower-right, d bottom,
        // e lower-left, f upper-left, g middle, h/i inner diagonals
        if (digitPaths[0] == null || digitWidth != w) buildSegments(w, h);
        String lit = digit < 0 ? "g" : digitsMap[digit];
        v.fill(color);
        c.save();
        c.translate(cx, cy);
        for (int i = 0; i < lit.length(); i++) c.drawPath(digitPaths[lit.charAt(i) - 'a'], p);
        c.restore();
    }

    void buildSegments(float w, float h) {
        float cx = 0, cy = 0;
        digitWidth = w;
        float t = 11;
        float x0 = cx - w / 2, x1 = cx + w / 2;
        float y0 = cy - h / 2, ym = cy, y1 = cy + h / 2;
        float[][][] segs = new float[9][][];
        segs[0] =
                new float[][] {{x0 + 3, y0}, {x1 - 3, y0}, {x1 - t, y0 + t}, {x0 + t, y0 + t}}; // a
        segs[1] =
                new float[][] {{x1, y0 + 3}, {x1, ym - 1}, {x1 - t, ym - 3}, {x1 - t, y0 + t}}; // b
        segs[2] =
                new float[][] {{x1, ym + 1}, {x1, y1 - 3}, {x1 - t, y1 - t}, {x1 - t, ym + 3}}; // c
        segs[3] =
                new float[][] {{x0 + t, y1 - t}, {x1 - t, y1 - t}, {x1 - 3, y1}, {x0 + 3, y1}}; // d
        segs[4] =
                new float[][] {{x0, ym + 1}, {x0 + t, ym + 3}, {x0 + t, y1 - t}, {x0, y1 - 3}}; // e
        segs[5] =
                new float[][] {{x0, y0 + 3}, {x0 + t, y0 + t}, {x0 + t, ym - 3}, {x0, ym - 1}}; // f
        segs[6] =
                new float[][] {
                    {x0 + 3, ym},
                    {x0 + t, ym - t / 2},
                    {x1 - t, ym - t / 2},
                    {x1 - 3, ym},
                    {x1 - t, ym + t / 2},
                    {x0 + t, ym + t / 2}
                }; // g
        segs[7] =
                new float[][] {
                    {cx - 14, y0 + t + 2}, {cx - 4, y0 + t + 2}, {cx + 14, ym - 7}, {cx + 4, ym - 7}
                }; // h diagonal
        segs[8] =
                new float[][] {
                    {cx - 14, ym + 7}, {cx - 4, ym + 7}, {cx + 14, y1 - t - 2}, {cx + 4, y1 - t - 2}
                }; // i diagonal
        for (int i = 0; i < 9; i++) {
            Path path = digitPaths[i] = new Path();
            for (int j = 0; j < segs[i].length; j++) {
                float x = segs[i][j][0] + 6f * (y1 - segs[i][j][1]) / h;
                float y = segs[i][j][1];
                if (j == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            path.close();
        }
    }

    void drawCarCard(Canvas c, RectF box) {
        v.shadow(c, box, 18);
        v.gradient(box, Theme.CARD_0, Theme.CARD_1, Theme.CARD_2, .55f);
        p.setStyle(Paint.Style.FILL);
        v.rr(c, box, 18);
        p.setShader(null);
        p.setStrokeWidth(2);
        p.setColor(Color.argb(70, 255, 255, 255));
        c.drawLine(box.left + 10, box.bottom - 42, box.right - 10, box.bottom - 42, p);
        v.text(c, "車輛", box.left + 24, box.top + 34, 22, true, Color.WHITE, Paint.Align.LEFT, true);
        v.text(
                c,
                "FIESTA Mk7",
                box.right - 24,
                box.top + 32,
                16,
                true,
                Color.rgb(188, 208, 230),
                Paint.Align.RIGHT,
                true);

        Bitmap car = host.carBitmap();
        if (car != null) {
            float scalePref = host.carScale();
            float carW = (box.width() - 24) * scalePref;
            float carH = car.getHeight() * carW / car.getWidth();
            float maxH = box.height() - 56;
            if (carH > maxH) {
                carH = maxH;
                carW = car.getWidth() * carH / car.getHeight();
            }
            float carX = box.centerX() - carW / 2;
            float carTop = box.top + 46 + Math.max(0, (maxH - carH) / 2);
            c.save();
            Path clip = v.pathBuffer();
            clip.addRoundRect(box, 18, 18, Path.Direction.CW);
            c.clipPath(clip);
            // v.reflection
            Matrix m = v.reflectionMatrix;
            m.setScale(carW / car.getWidth(), -carH / car.getHeight());
            m.postTranslate(carX, carTop + 2 * carH);
            Paint reflPaint = v.reflection;
            reflPaint.setAlpha(76);
            c.drawBitmap(car, m, reflPaint);
            // floor shadow
            v.fill(Color.argb(55, 0, 0, 0));
            c.drawOval(
                    v.rect(box.left + 58, carTop + carH - 10, box.right - 58, carTop + carH + 8),
                    p);
            c.drawBitmap(
                    car, null, v.rect(carX, carTop, carX + carW, carTop + carH), v.bitmapPaint);
            c.restore();
        }
        v.stroke(c, box, 18, Color.argb(140, 20, 30, 42), 2);
    }

    /**
     * Bottom-right card: swipeable music / vehicle pages when the music controller is on; vehicle
     * only when off.
     */
    void drawSwipeCard(Canvas c, RectF box) {
        boolean musicOn = host.option(KEY_MUSIC, true);
        if (!musicOn) {
            drawCarCard(c, box);
            return;
        }
        c.save();
        Path clip = v.pathBuffer();
        clip.addRoundRect(box, 18, 18, Path.Direction.CW);
        c.clipPath(clip);
        for (int pg = 0; pg < 2; pg++) {
            float offset = v.cardDrag + (pg - host.state().cardPage) * box.width();
            if (Math.abs(offset) >= box.width()) continue;
            RectF shifted = v.rect(box.left + offset, box.top, box.right + offset, box.bottom);
            if (pg == 0) drawMusicCard(c, shifted, offset == 0);
            else drawCarCard(c, shifted);
        }
        c.restore();
        // page dots
        for (int i = 0; i < 2; i++) {
            v.fill(i == host.state().cardPage ? Color.WHITE : Color.argb(90, 255, 255, 255));
            c.drawCircle(box.right - 36 + i * 18, box.bottom - 16, 4.5f, p);
        }
    }

    void drawMusicCard(Canvas c, RectF box, boolean registerHits) {
        v.shadow(c, box, 18);
        v.gradient(box, Theme.CARD_0, Theme.CARD_1, Theme.CARD_2, .55f);
        p.setStyle(Paint.Style.FILL);
        v.rr(c, box, 18);
        p.setShader(null);

        MediaMetadata meta = host.metadata();
        PlaybackState state = host.playback();
        boolean playing = host.playing();
        String title = meta != null ? meta.getString(MediaMetadata.METADATA_KEY_TITLE) : null;
        String artist = meta != null ? meta.getString(MediaMetadata.METADATA_KEY_ARTIST) : null;
        String source = host.label(host.player(), "");
        v.rawText(
                c,
                source,
                box.right - 24,
                box.top + 32,
                16,
                true,
                Color.rgb(150, 225, 180),
                Paint.Align.RIGHT,
                true);

        // album art
        RectF art = v.rect(box.left + 24, box.top + 20, box.left + 94, box.top + 90);
        Bitmap artBmp = meta != null ? meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) : null;
        if (artBmp == null && meta != null) {
            artBmp = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
        }
        if (artBmp == null && meta != null) {
            artBmp = meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        }
        v.shadow(c, art, 10);
        if (artBmp != null) {
            c.save();
            Path clip = v.pathBuffer();
            clip.addRoundRect(art, 10, 10, Path.Direction.CW);
            c.clipPath(clip);
            c.drawBitmap(artBmp, null, art, v.bitmapPaint);
            c.restore();
        } else {
            v.grad(art, Color.rgb(252, 110, 150), Color.rgb(214, 44, 92));
            v.rr(c, art, 10);
            v.fill(Color.WHITE);
            float nx = art.centerX() - 4, ny = art.centerY() - 24;
            p.setStrokeWidth(6);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.WHITE);
            c.drawLine(nx, ny, nx, ny + 38, p);
            c.drawLine(nx, ny, nx + 24, ny + 8, p);
            c.drawLine(nx + 24, ny + 8, nx + 24, ny + 44, p);
            p.setStyle(Paint.Style.FILL);
            c.drawOval(v.rect(nx - 17, ny + 34, nx + 3, ny + 50), p);
            c.drawOval(v.rect(nx + 7, ny + 40, nx + 27, ny + 56), p);
        }
        v.gloss(c, art, 10, 50);
        v.stroke(c, art, 10, Color.argb(90, 0, 0, 0), 1);

        float tx = box.left + 110;
        String songTitle = title != null && !title.isEmpty() ? title : Strings.t("未播放");
        String songArtist =
                artist != null ? artist : (host.permission(3) ? "" : Strings.t("允許通知存取可顯示歌名"));
        p.setTextSize(20);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        songTitle = v.fit(songTitle, box.right - tx - 16);
        v.rawText(c, songTitle, tx, box.top + 62, 20, true, Color.WHITE, Paint.Align.LEFT, true);
        p.setTextSize(16);
        p.setTypeface(Typeface.DEFAULT);
        v.rawText(
                c,
                v.fit(songArtist, box.right - tx - 16),
                tx,
                box.top + 86,
                16,
                false,
                Color.rgb(188, 208, 230),
                Paint.Align.LEFT,
                true);

        // progress
        long duration = meta != null ? meta.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0;
        long position =
                state == null
                        ? 0
                        : PlaybackProgress.progress(
                                state.getPosition(),
                                state.getLastPositionUpdateTime(),
                                android.os.SystemClock.elapsedRealtime(),
                                state.getPlaybackSpeed(),
                                playing,
                                duration);
        float barY = box.top + 104;
        RectF track = v.rect(box.left + 24, barY, box.right - 24, barY + 6);
        v.fill(Color.argb(70, 255, 255, 255));
        v.rr(c, track, 3);
        float frac = duration > 0 ? position / (float) duration : 0f;
        if (frac > 0) {
            v.fill(Color.WHITE);
            v.rr(
                    c,
                    v.rect(track.left, track.top, track.left + track.width() * frac, track.bottom),
                    3);
            v.fill(Color.WHITE);
            c.drawCircle(track.left + track.width() * frac, track.centerY(), 7, p);
        }
        v.text(
                c,
                formatTime(position),
                box.left + 24,
                barY + 20,
                13,
                false,
                Color.rgb(188, 208, 230),
                Paint.Align.LEFT,
                true);
        v.text(
                c,
                formatTime(duration),
                box.right - 24,
                barY + 20,
                13,
                false,
                Color.rgb(188, 208, 230),
                Paint.Align.RIGHT,
                true);

        // controls
        float cy = box.top + 148;
        float playCx = box.centerX();
        drawSkipButton(c, playCx - 72, cy, true);
        drawSkipButton(c, playCx + 72, cy, false);
        RectF playBtn = v.rect(playCx - 27, cy - 27, playCx + 27, cy + 27);
        v.shadow(c, playBtn, 27);
        v.grad(playBtn, Color.rgb(96, 180, 252), Color.rgb(22, 104, 218));
        c.drawCircle(playCx, cy, 27, p);
        v.gloss(c, playBtn, 27, 70);
        v.stroke(c, playBtn, 27, Color.argb(120, 200, 228, 255), 1);
        v.fill(Color.WHITE);
        if (playing) {
            c.drawRect(playCx - 11, cy - 13, playCx - 3, cy + 13, p);
            c.drawRect(playCx + 3, cy - 13, playCx + 11, cy + 13, p);
        } else {
            Path tri = v.pathBuffer();
            tri.moveTo(playCx - 8, cy - 14);
            tri.lineTo(playCx - 8, cy + 14);
            tri.lineTo(playCx + 15, cy);
            tri.close();
            c.drawPath(tri, p);
        }
        if (registerHits) {
            v.hits.add(
                    v.hit(
                            v.rect(playCx - 108, cy - 30, playCx - 40, cy + 30),
                            TapAction.MUSIC_PREV,
                            0,
                            null));
            v.hits.add(v.hit(playBtn, TapAction.MUSIC_PLAY, 0, null));
            v.hits.add(
                    v.hit(
                            v.rect(playCx + 40, cy - 30, playCx + 108, cy + 30),
                            TapAction.MUSIC_NEXT,
                            0,
                            null));
        }
        v.stroke(c, box, 18, Color.argb(140, 20, 30, 42), 2);
    }

    String formatTime(long ms) {
        if (ms <= 0) return "0:00";
        long sec = ms / 1000;
        return (sec / 60) + (sec % 60 < 10 ? ":0" : ":") + (sec % 60);
    }

    void drawSkipButton(Canvas c, float cx, float cy, boolean prev) {
        v.fill(Color.WHITE);
        float dir = prev ? -1 : 1;
        for (int i = 0; i < 2; i++) {
            float bx = cx + dir * (i * 18 - 9);
            Path tri = v.pathBuffer();
            tri.moveTo(bx - dir * 10, cy - 13);
            tri.lineTo(bx - dir * 10, cy + 13);
            tri.lineTo(bx + dir * 10, cy);
            tri.close();
            c.drawPath(tri, p);
        }
        c.drawRect(cx + dir * 22 - 2.5f, cy - 13, cx + dir * 22 + 2.5f, cy + 13, p);
    }
}
