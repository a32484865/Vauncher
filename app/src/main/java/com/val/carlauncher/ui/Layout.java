package com.val.carlauncher.ui;

import android.graphics.Rect;
import android.graphics.RectF;

/**
 * Responsive layout in design units. The design height is always 600 units; the design width
 * follows the real screen aspect ratio, so the interface fills any landscape head unit (1024x600,
 * 1920x1080, 20:9, 21:9, ...) without letterbox bars.
 */
final class Layout {
    public static final float DESIGN_HEIGHT = 600f;
    public static final float PAD = 14f;
    public static final float GAP = 12f;
    public static final float STATUS_H = 40f;
    public static final float NAV_BAR_H = 56f;
    public static final float TAB_BAR_H = 92f;
    public static final float MAIN_Y = 108f;
    public static final float MAIN_H = 388f;

    /** Right column never grows wider than this; extra width goes to nav. */
    public static final float RIGHT_MAX_W = 366f;

    public float width; // design width for the current screen

    public void update(float viewWidth, float viewHeight) {
        if (viewHeight <= 0) {
            width = 1024f;
            return;
        }
        width = DESIGN_HEIGHT * viewWidth / viewHeight;
    }

    public float scale(float viewHeight) {
        return viewHeight / DESIGN_HEIGHT;
    }

    /** Keep the 16:9 target when the controls still fit. */
    RectF navBox() {
        float minNavW = MAIN_H * 16f / 9f;
        float available = width - PAD * 2 - GAP;
        float minRight = Math.min(284f, available * .44f);
        float rightW = Math.max(minRight, Math.min(RIGHT_MAX_W, available - minNavW));
        float navW = width - PAD * 2 - GAP - rightW;
        return new RectF(PAD, MAIN_Y, PAD + navW, MAIN_Y + MAIN_H);
    }

    Rect navScreenBounds(int height, int x, int y) {
        RectF box = navBox();
        float factor = scale(height);
        return new Rect(
                x + Math.round(box.left * factor),
                y + Math.round(box.top * factor),
                x + Math.round(box.right * factor),
                y + Math.round(box.bottom * factor));
    }

    RectF speedBox() {
        RectF nav = navBox();
        float x = nav.right + GAP;
        float cardH = (MAIN_H - GAP) / 2f;
        return new RectF(x, MAIN_Y, width - PAD, MAIN_Y + cardH);
    }

    RectF swipeCardBox() {
        RectF speed = speedBox();
        return new RectF(speed.left, speed.bottom + GAP, speed.right, MAIN_Y + MAIN_H);
    }

    public float tabWidth() {
        return width / 4f;
    }

    /** Up to eight settings tiles in two rows, clear of the top and bottom bars. */
    RectF tileBox(int index) {
        float tileW = (width - PAD * 2 - GAP * 3) / 4f;
        float tileH = (MAIN_H - GAP) / 2f;
        float x = PAD + (index % 4) * (tileW + GAP);
        float y = MAIN_Y + (index / 4) * (tileH + GAP);
        return new RectF(x, y, x + tileW, y + tileH);
    }

    RectF listBox(int rows) {
        float margin = Math.max(62f, width * 0.06f);
        float top = SettingRow.top(rows, DESIGN_HEIGHT - TAB_BAR_H);
        return new RectF(margin, top, width - margin, top + SettingRow.HEIGHT * rows);
    }
}
