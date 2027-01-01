package com.val.carlauncher.setup;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import com.val.carlauncher.R;
import com.val.carlauncher.localization.Strings;

import java.io.InputStream;

public final class WelcomeView extends View {
    private final SetupState flow;
    private final SetupActions actions;

    private static final String[] TITLES = {"語言", "選擇主題", "權限", "導航與 CarPlay", "歡迎使用"};
    private static final String[] THEMES = {"iOS 6 Style", "SYNC 3 Style"};
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint.FontMetrics metrics = new Paint.FontMetrics();
    final RectF frame = new RectF();
    LinearGradient header;
    long startTime;
    int shownStep = -1, slideFrom = -1;
    long slideStart;
    Bitmap background, car;
    Canvas canvas;
    float sx, sy;

    public WelcomeView(Context context, SetupState flow, SetupActions actions) {
        super(context);
        this.actions = actions;
        this.flow = flow;

        final float[] sizes = {26, 32, 38, 30};
        for (int i = 0; i < HELLOS.length; i++) {
            int row = i / 6, col = i % 6;
            java.util.Random rnd = new java.util.Random(row * 31 + col * 7);
            helloX[i] = col * (1700f / 6) + rnd.nextFloat() * 140f - 70f;
            helloY[i] = 110f + row * 105f + rnd.nextFloat() * 68f - 34f;
            helloSize[i] = sizes[(row + col) % sizes.length];
        }
        startTime = android.os.SystemClock.uptimeMillis();
        background = assetBitmap("Theme/iOS 6 Style/background@x1.jpg");
        try (java.io.InputStream in = getContext().getAssets().open("logo.png")) {
                car = BitmapFactory.decodeStream(in);
            } catch (Exception ignored) {
            }
    }

    Bitmap assetBitmap(String path) {
        try (InputStream in = getContext().getAssets().open(path)) {
            return BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    float x(float v) {
        return v * sx;
    }

    float y(float v) {
        return v * sy;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        sx = w / 1024f;
        sy = h / 600f;
        frame.set(0, 0, w, h);
        header =
                new LinearGradient(
                        0,
                        0,
                        0,
                        y(64),
                        Color.rgb(70, 78, 92),
                        Color.rgb(18, 22, 30),
                        Shader.TileMode.CLAMP);
    }

    void text(String s, float cx, float cy, float size, int color, boolean bold) {
        s = Strings.t(s);
        paint.setColor(color);
        paint.setTextSize(y(size));
        paint.setFakeBoldText(bold);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.getFontMetrics(metrics);
        canvas.drawText(s, x(cx), y(cy) - (metrics.ascent + metrics.descent) / 2f, paint);
    }

    void textLeft(String s, float lx, float cy, float size, int color, boolean bold) {
        paint.setColor(color);
        paint.setTextSize(y(size));
        paint.setFakeBoldText(bold);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.getFontMetrics(metrics);
        canvas.drawText(s, x(lx), y(cy) - (metrics.ascent + metrics.descent) / 2f, paint);
    }

    void textRight(String s, float rx, float cy, float size, int color, boolean bold) {
        paint.setColor(color);
        paint.setTextSize(y(size));
        paint.setFakeBoldText(bold);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.getFontMetrics(metrics);
        int end = paint.breakText(s, true, x(300), null);
        if (end < s.length()) {
            if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
            s = s.substring(0, end) + "…";
        }
        canvas.drawText(s, x(rx), y(cy) - (metrics.ascent + metrics.descent) / 2f, paint);
    }

    @Override
    protected void onDraw(Canvas c) {
        canvas = c;
        paint.setAlpha(255);
        if (background != null) {
            c.drawBitmap(background, null, frame, paint);
        } else {
            c.drawColor(Color.rgb(88, 98, 112));
        }
        drawNavBar();
        int step = flow.step();
        if (shownStep != step) {
            if (shownStep >= 0) { slideFrom = shownStep; slideStart = android.os.SystemClock.uptimeMillis(); }
            shownStep = step;
        }
        float slide = 0;
        if (slideFrom >= 0) {
            float t = Math.min(1f, (android.os.SystemClock.uptimeMillis() - slideStart) / 300f);
            slide = (1 - (1 - t) * (1 - t)) ;
            int dir = step > slideFrom ? -1 : 1;
            c.save(); c.translate(dir * (slide - 1) * getWidth(), 0); drawStep(step); c.restore();
            c.save(); c.translate(dir * slide * getWidth(), 0); drawStep(slideFrom); c.restore();
            if (t >= 1) slideFrom = -1; else postInvalidateOnAnimation();
        } else drawStep(step);
        canvas = null;
    }

    void drawStep(int step) {
        switch (step) {
            case 0:
                drawLanguage();
                break;
            case 1:
                drawTheme();
                break;
            case 2:
                drawPermissions();
                break;
            case 3:
                drawNavCarPlay();
                break;
            default:
                drawThanks();
                break;
        }
    }

    void drawNavBar() {
        paint.setShader(header);
        canvas.drawRect(0, 0, getWidth(), y(64), paint);
        paint.setShader(null);
        text(TITLES[flow.step()], 512, 32, 28, Color.WHITE, true);
        if (flow.step() > 0) {
            paint.setColor(Color.rgb(45, 52, 64));
            canvas.drawRoundRect(new RectF(x(16), y(12), x(116), y(52)), x(9), y(9), paint);
            text("返回", 66, 32, 20, Color.WHITE, true);
        }
        if (flow.step() < TITLES.length - 1) {
            paint.setColor(Color.rgb(20, 110, 230));
            canvas.drawRoundRect(new RectF(x(888), y(12), x(1008), y(52)), x(9), y(9), paint);
            text("下一步", 948, 32, 19, Color.WHITE, true);
        }
    }

    void drawGroup(String[] labels, String[] values, int checkIndex) {
        float left = SetupLayout.LEFT, right = SetupLayout.RIGHT;
        float top = SetupLayout.menuTop(labels.length), rowH = SetupLayout.ROW_HEIGHT;
        paint.setColor(Color.rgb(232, 242, 252));
        canvas.drawRoundRect(
                new RectF(x(left), y(top), x(right), y(top + rowH * labels.length)),
                x(14),
                y(14),
                paint);
        for (int i = 0; i < labels.length; i++) {
            float cy = SetupLayout.rowCenter(i, labels.length);
            if (i > 0) {
                paint.setColor(Color.rgb(190, 205, 220));
                canvas.drawLine(
                        x(left + 18), y(top + i * rowH), x(right - 18), y(top + i * rowH), paint);
            }
            textLeft(Strings.t(labels[i]), left + 26, cy, 24, Color.rgb(35, 45, 60), true);
            if (values != null && values[i] != null && !values[i].isEmpty()) {
                textRight(
                        values[i],
                        right - (checkIndex >= 0 ? 70 : 26),
                        cy,
                        22,
                        Color.rgb(110, 125, 145),
                        false);
            }
            if (i == checkIndex) {
                textRight("✓", right - 26, cy, 26, Color.rgb(35, 45, 60), true);
            }
        }
    }

    // iOS 6 Setup Assistant: greetings in many languages drift right to
    // left across the linen background, evenly spread in a grid, with a
    // drop shadow, behind the language list.
    final String[] HELLOS = {
        "您好", "你好", "こんにちは", "안녕하세요", "Bonjour", "Hallo",
        "Hola", "Ciao", "Olá", "Привет", "Hej", "Merhaba",
        "Γεια", "שלום", "مرحبا", "नमस्ते", "สวัสดี", "Xin chào",
        "Halo", "Cześć", "Hei", "Salut", "Ahoj", "Szia"
    };

    final float[] helloX = new float[HELLOS.length],
            helloY = new float[HELLOS.length],
            helloSize = new float[HELLOS.length];

    void drawLanguage() {
        long elapsed = android.os.SystemClock.uptimeMillis() - startTime;
        float offset = (float) ((elapsed * 0.0675) % 1700);
        for (int i = 0; i < HELLOS.length; i++) {
            float xx = (helloX[i] - offset + 3400f) % 1700f - 340f;
            if (xx < -160 || xx > 1184) continue;
            text(HELLOS[i], xx + 2, helloY[i] + 3, helloSize[i], Color.argb(160, 20, 28, 40), true);
            text(HELLOS[i], xx, helloY[i], helloSize[i], Color.argb(175, 228, 238, 250), true);
        }
        drawGroup(Strings.NAMES, null, Strings.index());
        if (hasWindowFocus()) postInvalidateDelayed(33);
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) invalidate();
    }

    void drawTheme() {
        text("選擇你喜歡的主題，之後可在設定中變更。", 512, 118, 23, Color.rgb(225, 233, 243), false);
        String current = actions.selection(KEY_THEME, THEMES[0]);
        int check = THEMES[1].equals(current) ? 1 : 0;
        drawGroup(THEMES, null, check);
    }

    void drawPermissions() {
        text("請確保所有權限均已允許，以確保Launcher執行正常", 512, 118, 23, Color.rgb(225, 233, 243), false);
        boolean[] state = actions.permissionState();
        String[] values = new String[5];
        for (int i = 0; i < 4; i++) values[i] = Strings.t(state[i] ? "已允許" : "點選申請");
        values[4] = Strings.t(actions.isDefaultHome() ? "已允許" : "點選申請");
        drawGroup(
                new String[] {"定位", "藍芽", "上層顯示", "通知存取", "預設桌面"}, values, -1);
    }

    void drawNavCarPlay() {
        text("選擇導航 App 與 CarPlay 來源。", 512, 118, 23, Color.rgb(225, 233, 243), false);
        String nav =
                actions.appLabel(actions.selection(KEY_NAV_PKG, DEFAULT_NAV_PKG), "Google Maps");
        String carplay = actions.selection(KEY_CARPLAY_PKG, "");
        carplay = carplay.isEmpty() ? Strings.t(com.val.carlauncher.platform.CarPlayModule.defaultLabel())
                : actions.appLabel(carplay, carplay);
        drawGroup(
                new String[] {"導航 App", "CarPlay", "開機自動開啟 CarPlay"},
                new String[] {nav, carplay, ""},
                -1);
        boolean on = actions.carPlayEnabled();
        float cy = SetupLayout.rowCenter(2, 3);
        paint.setColor(on ? Color.rgb(64, 156, 255) : Color.rgb(170, 178, 188));
        canvas.drawRoundRect(
                new RectF(x(686), y(cy - 20), x(786), y(cy + 20)), x(20), y(20), paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(x(on ? 766 : 706), y(cy), x(17), paint);
        text(on ? "ON" : "OFF", on ? 722 : 750, cy, 18, Color.WHITE, true);
    }

    void drawThanks() {
        text("你的車機已設定完成。", 512, 130, 27, Color.WHITE, false);
        text("準備開始使用 ValPyenCarLauncher。", 512, 172, 24, Color.rgb(215, 224, 236), false);
        if (car != null) {
            float w = 480, h = w * car.getHeight() / car.getWidth();
            if (h > 200) {
                h = 200;
                w = h * car.getWidth() / car.getHeight();
            }
            canvas.drawBitmap(
                    car,
                    null,
                    new RectF(x(512 - w / 2), y(206), x(512 + w / 2), y(206 + h)),
                    paint);
        }
        paint.setColor(Color.rgb(232, 242, 252));
        canvas.drawRoundRect(new RectF(x(212), y(452), x(812), y(522)), x(14), y(14), paint);
        text("開始使用", 512, 487, 27, Color.rgb(35, 45, 60), true);
    }

    private float downX, downY;
    private boolean tapping;

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (flow.finishing() || sx <= 0 || sy <= 0) return true;
        float px = e.getX() / sx, py = e.getY() / sy;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = px;
            downY = py;
            tapping = true;
            return true;
        }
        if (e.getPointerCount() != 1
                || e.getActionMasked() == MotionEvent.ACTION_CANCEL
                || Math.abs(px - downX) > 24
                || Math.abs(py - downY) > 24) tapping = false;
        if (!tapping || e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        tapping = false;
        if (py <= 64) {
            if (downY > 64) return true;
            if (px < 140 && flow.step() > 0) {
                actions.back();
                invalidate();
            } else if (px > 870 && flow.step() < TITLES.length - 1) {
                actions.next();
            }
            return true;
        }
        if (downY <= 64) return true;
        switch (flow.step()) {
            case 0:
                {
                    int row = SetupLayout.languageRow(px, py);
                    if (row != SetupLayout.languageRow(downX, downY)) return true;
                    if (row >= 0) {
                        actions.change(KEY_LANGUAGE, Strings.CODES[row]);

                        invalidate();
                    }
                    break;
                }
            case 1:
                {
                    int row = SetupLayout.groupRow(px, py, THEMES.length);
                    if (row != SetupLayout.groupRow(downX, downY, THEMES.length)) return true;
                    if (row >= 0) {
                        actions.change(KEY_THEME, THEMES[row]);
                        invalidate();
                    }
                    break;
                }
            case 2:
                {
                    int row = SetupLayout.groupRow(px, py, 5);
                    if (row != SetupLayout.groupRow(downX, downY, 5)) return true;
                    if (row >= 0 && row < 4) actions.requestPermissionRow(row);
                    else if (row == 4 && !actions.isDefaultHome()) actions.requestDefaultHome();
                    break;
                }
            case 3:
                {
                    int row = SetupLayout.groupRow(px, py, 3);
                    if (row != SetupLayout.groupRow(downX, downY, 3)) return true;
                    if (row == 0) {
                        actions.pickApp("選擇導航 App", KEY_NAV_PKG);
                    } else if (row == 1) {
                        actions.pickApp("選擇 CarPlay 來源", KEY_CARPLAY_PKG);
                    } else if (row == 2) {
                        actions.toggleCarPlay();
                        invalidate();
                    }
                    break;
                }
            default:
                if (px >= 212
                        && px <= 812
                        && py >= 452
                        && py <= 522
                        && downX >= 212
                        && downX <= 812
                        && downY >= 452
                        && downY <= 522) {
                    actions.finishFlow();
                }
                break;
        }
        return true;
    }
}
