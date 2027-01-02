package com.val.carlauncher.ui;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;

import com.val.carlauncher.localization.Strings;

/**
 * Launcher-owned CarPlay page chrome: same linen background, top bar and dock
 * as the other tabs, a grouped-list card on the left and a status card plus
 * connect button on the right (design coordinates 1024x600, responsive width
 * like the main pages). While projecting, the video fills 0-508, the top bar
 * disappears and only the dock remains; control page and projection
 * cross-fade. Tapping a left-card row pushes the options inside the
 * card only: the right column, background, top bar and dock stay fixed
 * while the card content slides and the card stretches downward to give
 * the subpage list room, shrinking back when the subpage pops. The
 * receiver itself is a headless
 * service; this view only renders state pushed in by the projection page and
 * reports taps through {@link Actions}. No receiver classes are referenced.
 */
public final class ProjectionChrome extends RenderSurface {
    public interface Actions {
        void onTab(int tab);

        /** Left-card row tapped (0 mode, 1 Bluetooth, 2 auth). */
        void onRow(int row);

        /** Option picked inside a pushed subpage. */
        void onPick(int sub, int index);

        /** Bluetooth subpage: 0 toggle, 1 scan, 2 pair discovered[index]. */
        void onBluetooth(int action, int index);

        /** Save button of the auth form subpage. */
        void onSaveForm(int sub);

        void onConnect();

        /** A pushed subpage finished sliding in (settled state). */
        void onSubpageSettled(int sub);

        /** Leaving a form subpage: hide the overlaid text fields now. */
        void onLeaveForm();
    }

    public static final int SUB_NONE = 0,
            SUB_MODE = 1,
            SUB_BT = 2,
            SUB_AUTH = 3,
            SUB_AUTH_FORM = 4;

    private static final String[] ROW_LABELS = {"連線方式", "藍芽", "認證方式"};
    // Display order; the page maps these to protocol mode values.
    private static final String[] MODE_NAMES = {"Wi-Fi Direct", "手動熱點", "USB"};

    private final Activity host;
    private final Actions actions;
    private String loadedFolder;
    private String loadingFolder;
    private int loadedWidth;
    private int loadingWidth;
    private int themeGeneration;

    // Snapshot pushed by the projection page on every state change.
    public final String[] rowValues = {"", "", ""};
    // Manual-hotspot credentials shown under the left card (that mode only).
    public boolean wifiInfo;
    public String wifiName = "", wifiPass = "";
    // Bluetooth subpage snapshot.
    public boolean btAvailable, btEnabled, btScanning;
    public String btStatus = "";
    public String[] btBonded = new String[0];
    public String[] btFound = new String[0];
    public String statusText = "";
    public String summaryText = "";
    public String formTitle = "";
    public boolean formToken;
    public boolean running, ready, video, menu, rowsEnabled;
    public int statusKind; // 0 normal, 1 connected, 2 error
    public int mode, authIndex; // mode = index into MODE_NAMES
    public String[] authNames = new String[0];

    // Box-internal push state.
    private int sub = SUB_NONE;
    private int animFrom = SUB_NONE, animTo = SUB_NONE, animDir;
    private long animStart;
    private float listScroll;

    // Whole-tab slide state (content slides, chrome drawn by LauncherView).
    private boolean tabSliding;
    private int tabDir;
    private boolean tabEntering;
    private long tabStart;

    // Control page <-> full-screen projection cross-fade: 0 = control page
    // (background, top bar and controls opaque), 1 = projecting (video fills
    // 0-508, only the dock is drawn). The dock never fades.
    private float projectionFade;
    private float fadeFrom, fadeTo;
    private long fadeStart;
    private boolean fading;

    private int pressed = -1;
    private int downHit = -1;
    private float downX, downY, scrollAtDown;
    private boolean dragged;

    public ProjectionChrome(Activity host, ScreenData data, Actions actions) {
        super(host, data);
        this.host = host;
        this.actions = actions;
        setClickable(true);
        loadThemeIfChanged();
    }

    public static long slideMs() {
        return Effects.pageSlideMs;
    }

    public static float pageEase(float t) {
        return Effects.ease(0, t);
    }

    public int subpage() {
        return sub;
    }

    public boolean animating() {
        return animDir != 0;
    }

    private boolean controlsVisible() {
        return menu || !video;
    }

    /** True while the video owns 0-508 and only the dock remains. */
    public boolean projecting() {
        return video && !menu;
    }

    /**
     * Move between the control page and full-screen projection. Animated
     * changes cross-fade background/top bar/controls over the video with the
     * pageSlide timing; the dock stays put. Snapped changes (page shown or
     * tab-sliding) apply instantly so no fade leaks into the slide.
     */
    public void setProjecting(boolean projecting, boolean animate) {
        float target = projecting ? 1f : 0f;
        float current = fadeProgress();
        if (!animate || current == target) {
            fading = false;
            projectionFade = target;
            invalidate();
            return;
        }
        if (fading && fadeTo == target) return;
        fadeFrom = current;
        fadeTo = target;
        fadeStart = SystemClock.uptimeMillis();
        fading = true;
        invalidate();
    }

    private float fadeProgress() {
        if (!fading) return projectionFade;
        float t = (SystemClock.uptimeMillis() - fadeStart) / (float) Effects.pageSlideMs;
        if (t >= 1f) {
            fading = false;
            projectionFade = fadeTo;
            return projectionFade;
        }
        postInvalidateOnAnimation();
        return fadeFrom + (fadeTo - fadeFrom) * Effects.ease(0, t);
    }

    // ----- theme -----

    /**
     * The page object is long-lived, so re-check the selected theme instead
     * of caching it at construction: a theme change in settings applies the
     * next time the projection page draws.
     *
     * The bitmaps must be produced at exactly the same design width the
     * LauncherView uses (its designWidth()). ThemeAssets centre-crops the
     * background picture for that width, so a different width here means a
     * differently cropped/stretched linen pattern. During a tab slide the
     * background comes from the LauncherView underneath and only the
     * controls slide; the moment the slide settles this view starts
     * drawing its own background, so any mismatch shows as the pattern
     * jumping (and the reverse jump when sliding out). At construction
     * the view has no size yet, so wait for onSizeChanged instead of
     * loading a placeholder width that would have to be replaced.
     */
    public void loadThemeIfChanged() {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        String folder = open(host).getString(KEY_THEME, ThemeAssets.DEFAULT);
        final int width = Math.max(1, Math.min(2400, designWidthPx()));
        if (folder.equals(loadedFolder) && width == loadedWidth) return;
        if (folder.equals(loadingFolder) && width == loadingWidth) return;
        loadingFolder = folder;
        loadingWidth = width;
        final int generation = ++themeGeneration;
        new Thread(
                () -> {
                    ThemeAssets theme;
                    try {
                        theme = new ThemeAssets(host.getApplicationContext(), folder, width);
                    } catch (Exception e) {
                        // Same fallback as ThemeManager, so a broken external
                        // theme cannot leave this page on a different
                        // background from the other tabs.
                        android.util.Log.w("ProjectionChrome", "Using built-in default", e);
                        try {
                            theme = new ThemeAssets(
                                    host.getApplicationContext(),
                                    ThemeAssets.DEFAULT,
                                    width,
                                    true);
                        } catch (Exception invalid) {
                            android.util.Log.e("ProjectionChrome", "Theme unavailable", invalid);
                            host.runOnUiThread(
                                    () -> {
                                        if (generation != themeGeneration) return;
                                        loadingFolder = null;
                                        loadingWidth = 0;
                                        // Do not retry the same folder/width on
                                        // every draw; a theme or size change
                                        // re-arms the load.
                                        loadedFolder = folder;
                                        loadedWidth = width;
                                    });
                            return;
                        }
                    }
                    ThemeAssets loaded = theme;
                    host.runOnUiThread(
                            () -> {
                                if (generation != themeGeneration) return;
                                loadingFolder = null;
                                loadingWidth = 0;
                                if (host.isFinishing() || host.isDestroyed()) return;
                                loaded.apply();
                                linenCache = loaded.background;
                                topStatusBmp = loaded.top;
                                dockBmp = loaded.dock;
                                dockSelectedBmp = loaded.selected;
                                subBgBmp = loaded.sub;
                                loadedFolder = folder;
                                loadedWidth = width;
                                invalidate();
                            });
                },
                "ProjectionTheme")
                .start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        // First layout (or a resolution change): now the real design
        // width is known, load the theme bitmaps at that width.
        if (w > 0 && h > 0) loadThemeIfChanged();
    }

    private int designWidthPx() {
        return getHeight() > 0 ? Math.round(600f * getWidth() / getHeight()) : 1024;
    }

    // ----- geometry (design units, height always 600) -----

    float margin() {
        return Math.max(24f, Math.min(48f, DW() * 0.047f));
    }

    // Left card bottom at the root rows, and stretched while a subpage is
    // open (aligned with the connect button's bottom on the right).
    private static final float LEFT_CARD_BOTTOM = 364f;
    private static final float LEFT_CARD_SUB_BOTTOM = 448f;

    RectF leftCard() {
        float m = margin();
        float rightW = rightCard().width();
        float bottom = LEFT_CARD_BOTTOM
                + (LEFT_CARD_SUB_BOTTOM - LEFT_CARD_BOTTOM) * subExtension();
        return new RectF(m, 112, DW() - m - 24 - rightW, bottom);
    }

    /**
     * How far the left card is stretched for a subpage: 0 at the root
     * rows, 1 fully extended. Follows the same push/pop timing and easing
     * as the content slide, so the card grows downward as the subpage
     * slides in and shrinks back as it pops. Moving between subpages
     * (auth list <-> auth form) stays fully extended. Pure geometry: it
     * must not settle the animation like animProgress() does, because
     * hit-testing and field layout also read leftCard().
     */
    private float subExtension() {
        if (animDir == 0) return sub == SUB_NONE ? 0f : 1f;
        boolean fromRoot = animFrom == SUB_NONE;
        boolean toRoot = animTo == SUB_NONE;
        if (!fromRoot && !toRoot) return 1f;
        float t = (SystemClock.uptimeMillis() - animStart) / (float) Effects.subPushMs;
        float eased = Effects.ease(1, t);
        return toRoot ? 1f - eased : eased;
    }

    RectF rightCard() {
        float m = margin();
        float w = Math.min(328f, Math.max(260f, DW() * 0.32f));
        return new RectF(DW() - m - w, 112, DW() - m, 364);
    }

    RectF connectButton() {
        RectF r = rightCard();
        return new RectF(r.left, 380, r.right, 448);
    }

    /** Form field box (0 = first, 1 = second) in design units. */
    public RectF fieldBox(int which) {
        RectF card = leftCard();
        float y = which == 0 ? 186 : 258;
        return new RectF(card.left + 36, y, card.right - 36, y + 44);
    }

    /** Field box in view pixels, for positioning overlaid EditTexts. */
    public android.graphics.Rect fieldRectPx(int which) {
        layout.update(getWidth(), getHeight());
        float s = layout.scale(getHeight());
        RectF b = fieldBox(which);
        return new android.graphics.Rect(
                Math.round((b.left + 14) * s),
                Math.round(b.top * s),
                Math.round((b.right - 14) * s),
                Math.round(b.bottom * s));
    }

    // ----- box-internal push -----

    public void openSub(int target) {
        if (animDir != 0 || target == sub) return;
        listScroll = 0;
        startAnim(sub, target, 1);
    }

    public void pop() {
        if (animDir != 0 || sub == SUB_NONE) return;
        int target = sub == SUB_AUTH_FORM ? SUB_AUTH : SUB_NONE;
        if (isForm(sub)) actions.onLeaveForm();
        startAnim(sub, target, -1);
    }

    public void popToRoot() {
        if (animDir != 0 || sub == SUB_NONE) return;
        if (isForm(sub)) actions.onLeaveForm();
        startAnim(sub, SUB_NONE, -1);
    }

    /** Hardware back: pop the pushed subpage if one is open. */
    public boolean back() {
        if (animDir != 0) return true;
        if (sub == SUB_NONE) return false;
        pop();
        return true;
    }

    public void resetSubpage() {
        sub = SUB_NONE;
        animDir = 0;
        listScroll = 0;
        pressed = downHit = -1;
    }

    public boolean editing() {
        return isForm(sub) || (animDir != 0 && isForm(animTo));
    }

    private boolean isForm(int value) {
        return value == SUB_AUTH_FORM;
    }

    private void startAnim(int from, int to, int dir) {
        animFrom = from;
        animTo = to;
        animDir = dir;
        animStart = SystemClock.uptimeMillis();
        pressed = downHit = -1;
        invalidate();
    }

    private float animProgress() {
        if (animDir == 0) return 1f;
        float t = (SystemClock.uptimeMillis() - animStart) / (float) Effects.subPushMs;
        if (t >= 1f) {
            sub = animTo;
            animDir = 0;
            actions.onSubpageSettled(sub);
            return 1f;
        }
        postInvalidateOnAnimation();
        return Effects.ease(1, t);
    }

    // ----- whole-tab slide -----

    public void beginTabSlide(int dir, boolean entering, long startUptime) {
        tabSliding = true;
        tabDir = dir;
        tabEntering = entering;
        tabStart = startUptime;
        pressed = downHit = -1;
        invalidate();
    }

    public void endTabSlide() {
        tabSliding = false;
        invalidate();
    }

    public boolean tabSliding() {
        return tabSliding;
    }

    private float tabOffset() {
        float t = (SystemClock.uptimeMillis() - tabStart) / (float) Effects.pageSlideMs;
        float eased = Effects.ease(0, Math.min(1f, t));
        if (t < 1f) postInvalidateOnAnimation();
        return tabEntering ? tabDir * (1f - eased) * DW() : -tabDir * eased * DW();
    }

    // ----- drawing -----

    @Override
    protected void onDraw(Canvas canvas) {
        if (getHeight() == 0 || getWidth() == 0) return;
        loadThemeIfChanged();
        layout.update(getWidth(), getHeight());
        cursor = 0;
        hits.clear();
        float scale = layout.scale(getHeight());
        canvas.save();
        canvas.scale(scale, scale);
        if (tabSliding) {
            // Background, top bar and dock are drawn by the LauncherView
            // underneath (the top bar slides with the neighbouring page when
            // projecting, since this page has none); only the page content
            // slides here. While projecting the TextureView itself slides
            // and this view stays transparent above it.
            if (controlsVisible()) {
                canvas.save();
                canvas.clipRect(0, 96, DW(), 508);
                canvas.translate(tabOffset(), 0);
                drawControls(canvas);
                canvas.restore();
            }
            canvas.restore();
            return;
        }
        float fade = fadeProgress();
        if (fade < 1f) {
            // Control page (fading out to projection, or back in): background,
            // controls and top bar cross-fade over the video underneath.
            int layer = canvas.saveLayerAlpha(
                    0, 0, DW(), 508, Math.round(255 * (1f - fade)));
            if (linenCache != null) {
                canvas.drawBitmap(linenCache, null, rect(0, 0, DW(), 600), bitmapPaint);
            } else {
                RectF bg = rect(0, 0, DW(), 600);
                grad(bg, Theme.BG_TOP, Theme.BG_BOTTOM);
                canvas.drawRect(bg, p);
            }
            drawControls(canvas);
            topBar(canvas, "CarPlay");
            canvas.restoreToCount(layer);
        }
        // Projecting: the video fills 0-508 and only the dock remains.
        bottomBar(canvas, 1);
        canvas.restore();
    }

    private void drawControls(Canvas c) {
        drawLeftCard(c);
        if (wifiInfo) drawWifiInfo(c);
        drawStatusCard(c);
        drawConnectButton(c);
        RectF btn = connectButton();
        text(c, "CarPlay模組由DiPlay提供", btn.centerX(), 486, 20, false,
                Color.WHITE, Paint.Align.CENTER, true);
    }

    /** Hotspot name/password under the left card, manual-hotspot mode only. */
    private void drawWifiInfo(Canvas c) {
        // The stretched subpage card covers this spot, so fade the
        // credentials out as it extends and back in as it shrinks.
        float extension = subExtension();
        if (extension >= 1f) return;
        int layer = -1;
        if (extension > 0f) {
            layer = c.saveLayerAlpha(0, LEFT_CARD_BOTTOM, DW(), LEFT_CARD_SUB_BOTTOM,
                    Math.round(255 * (1f - extension)));
        }
        RectF card = leftCard();
        float x = card.left + 8;
        text(c, "Wi-Fi 名稱", x, 402, 24, false, Color.WHITE, Paint.Align.LEFT, true);
        p.setTextSize(24);
        float w = p.measureText(Strings.t("Wi-Fi 名稱"));
        rawText(c, wifiName, x + w + 20, 402, 24, true, Color.WHITE, Paint.Align.LEFT, true);
        text(c, "預設密碼", x, 438, 24, false, Color.WHITE, Paint.Align.LEFT, true);
        rawText(c, wifiPass, x + w + 20, 438, 24, true, Color.WHITE, Paint.Align.LEFT, true);
        if (layer >= 0) c.restoreToCount(layer);
    }

    private void cardBase(Canvas c, RectF card) {
        shadow(c, card, 24);
        p.setAlpha(255);
        grad(card, Theme.LIST_TOP, Theme.LIST_BOTTOM);
        rr(c, card, 24);
    }

    private void drawLeftCard(Canvas c) {
        RectF card = leftCard();
        cardBase(c, card);
        float progress = animProgress();
        c.save();
        Path clip = pathBuffer();
        clip.addRoundRect(card, 24, 24, Path.Direction.CW);
        c.clipPath(clip);
        if (animDir == 0) {
            drawSubContent(c, card, sub, 0f);
        } else {
            float w = card.width();
            float fromX = animDir > 0 ? -progress * w : progress * w;
            float toX = animDir > 0 ? (1f - progress) * w : -(1f - progress) * w;
            drawSubContent(c, card, animFrom, fromX);
            drawSubContent(c, card, animTo, toX);
        }
        c.restore();
        stroke(c, card, 24, Theme.LIST_BORDER, 1);
    }

    private void drawSubContent(Canvas c, RectF card, int which, float offsetX) {
        c.save();
        c.translate(offsetX, 0);
        if (which == SUB_NONE) drawRootRows(c, card);
        else drawPushed(c, card, which);
        c.restore();
    }

    private void pressedRow(Canvas c, RectF card, float top, float height) {
        fill(Theme.LIST_PRESSED);
        rr(c, rect(card.left + 3, top + 2, card.right - 3, top + height - 2), 12);
    }

    private void separator(Canvas c, RectF card, float y) {
        fill(Theme.LIST_SEPARATOR);
        p.setStrokeWidth(1);
        c.drawLine(card.left + 24, y, card.right - 24, y, p);
    }

    private void drawRootRows(Canvas c, RectF card) {
        for (int i = 0; i < 3; i++) {
            float top = card.top + i * 84f;
            float cy = top + 42;
            if (pressed == i && rowsEnabled) pressedRow(c, card, top, 84);
            if (i > 0) separator(c, card, top);
            text(c, ROW_LABELS[i], card.left + 28, cy + 10, 30, true,
                    Theme.LIST_LABEL, Paint.Align.LEFT, false);
            float valueRight = card.right - 58;
            p.setTypeface(android.graphics.Typeface.DEFAULT);
            p.setTextSize(28);
            float labelW = p.measureText(Strings.t(ROW_LABELS[i]));
            String value = fit(rowValues[i], valueRight - (card.left + 28 + labelW + 24));
            rawText(c, value, valueRight, cy + 10, 28, false,
                    Theme.LIST_VALUE, Paint.Align.RIGHT, false);
            text(c, "›", card.right - 30, cy + 12, 34, true,
                    Theme.LIST_CHEVRON, Paint.Align.CENTER, false);
        }
    }

    private String subTitle(int which) {
        switch (which) {
            case SUB_MODE:
                return "連線方式";
            case SUB_BT:
                return "藍芽";
            case SUB_AUTH:
                return "認證方式";
            default:
                return formTitle;
        }
    }

    private void drawPushed(Canvas c, RectF card, int which) {
        float titleH = 56;
        if (pressed == 200) pressedRow(c, card, card.top, titleH);
        text(c, "‹", card.left + 36, card.top + 40, 38, true,
                Theme.ACCENT_SELECTED, Paint.Align.CENTER, false);
        if (which == SUB_AUTH_FORM) {
            rawText(c, formTitle, card.left + 72, card.top + 37, 28, true,
                    Theme.LIST_LABEL, Paint.Align.LEFT, false);
        } else {
            text(c, subTitle(which), card.left + 72, card.top + 37, 28, true,
                    Theme.LIST_LABEL, Paint.Align.LEFT, false);
        }
        separator(c, card, card.top + titleH);
        if (isForm(which)) {
            drawForm(c, card, which);
            return;
        }
        if (which == SUB_BT) {
            drawBluetooth(c, card, titleH);
            return;
        }
        String[] options = which == SUB_MODE ? MODE_NAMES : authNames;
        int checked = which == SUB_MODE ? mode : authIndex;
        float rowH = 62f;
        c.save();
        c.clipRect(card.left, card.top + titleH, card.right, card.bottom);
        for (int i = 0; i < options.length; i++) {
            float top = card.top + titleH + i * rowH - listScroll;
            if (top + rowH < card.top + titleH || top > card.bottom) continue;
            float cy = top + rowH / 2;
            if (pressed == 100 + i) pressedRow(c, card, top, rowH);
            if (i > 0) separator(c, card, top);
            p.setTypeface(android.graphics.Typeface.DEFAULT);
            p.setTextSize(28);
            String label = fit(Strings.t(options[i]), card.width() - 52 - 90);
            rawText(c, label, card.left + 52, cy + 10, 28, false,
                    Theme.LIST_LABEL, Paint.Align.LEFT, false);
            if (i == checked) drawCheck(c, card.right - 52, cy);
        }
        c.restore();
    }

    // Bluetooth subpage item model: kinds 0 switch, 1 section, 2 bonded,
    // 3 scan row, 4 discovered (pair). Heights shared by draw and hit-test.
    private int btItemCount() {
        return 2 + btBonded.length + 2 + btFound.length;
    }

    private int btItemKind(int item) {
        if (item == 0) return 0;
        if (item == 1) return 1;
        if (item < 2 + btBonded.length) return 2;
        if (item == 2 + btBonded.length) return 3;
        if (item == 3 + btBonded.length) return 1;
        return 4;
    }

    private float btItemHeight(int item) {
        int kind = btItemKind(item);
        return kind == 0 ? 62f : kind == 1 ? 38f : 56f;
    }

    private float btContentHeight() {
        float h = 0;
        for (int i = 0; i < btItemCount(); i++) h += btItemHeight(i);
        return h;
    }

    private android.graphics.Bitmap switchOn, switchOff;

    private android.graphics.Bitmap loadAsset(String name) {
        try (java.io.InputStream in = host.getAssets().open(name)) {
            return android.graphics.BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    private void drawBluetooth(Canvas c, RectF card, float titleH) {
        c.save();
        c.clipRect(card.left, card.top + titleH, card.right, card.bottom);
        float top = card.top + titleH - listScroll;
        for (int i = 0; i < btItemCount(); i++) {
            float h = btItemHeight(i);
            int kind = btItemKind(i);
            float cy = top + h / 2;
            if (top + h >= card.top + titleH && top <= card.bottom) {
                if (pressed == 100 + i && kind != 1) pressedRow(c, card, top, h);
                if (i > 0 && kind != 1) separator(c, card, top);
                switch (kind) {
                    case 0: {
                        text(c, "藍芽", card.left + 52, cy + 10, 28, false,
                                Theme.LIST_LABEL, Paint.Align.LEFT, false);
                        if (switchOn == null) switchOn = loadAsset("switch_on.png");
                        if (switchOff == null) switchOff = loadAsset("switch_off.png");
                        android.graphics.Bitmap bmp = btEnabled ? switchOn : switchOff;
                        RectF track = rect(card.right - 52 - 96, cy - 17, card.right - 52, cy + 17);
                        if (bmp != null) {
                            p.setShader(null);
                            p.setAlpha(255);
                            c.drawBitmap(bmp, null, track, p);
                        } else {
                            text(c, btEnabled ? "開啟" : "關閉", card.right - 52, cy + 10, 28,
                                    false, Theme.LIST_VALUE, Paint.Align.RIGHT, false);
                        }
                        break;
                    }
                    case 1: {
                        String label = i == 1 ? "已配對裝置" : "可用裝置";
                        text(c, label, card.left + 52, cy + 8, 22, true,
                                Theme.LIST_VALUE, Paint.Align.LEFT, false);
                        break;
                    }
                    case 2: {
                        String name = btBonded[i - 2];
                        p.setTextSize(26);
                        rawText(c, fit(name, card.width() - 52 - 150), card.left + 52, cy + 9,
                                26, false, Theme.LIST_LABEL, Paint.Align.LEFT, false);
                        break;
                    }
                    case 3: {
                        text(c, btScanning ? "搜索中…" : "搜索裝置", card.left + 52, cy + 9,
                                26, false, Theme.ACCENT_SELECTED, Paint.Align.LEFT, false);
                        if (!btStatus.isEmpty()) {
                            p.setTextSize(22);
                            rawText(c, fit(btStatus, card.width() / 2), card.right - 52, cy + 8,
                                    22, false, Theme.LIST_VALUE, Paint.Align.RIGHT, false);
                        }
                        break;
                    }
                    default: {
                        String name = btFound[i - 4 - btBonded.length];
                        p.setTextSize(26);
                        rawText(c, fit(name, card.width() - 52 - 150), card.left + 52, cy + 9,
                                26, false, Theme.LIST_LABEL, Paint.Align.LEFT, false);
                        text(c, "配對", card.right - 52, cy + 9, 26, false,
                                Theme.ACCENT_SELECTED, Paint.Align.RIGHT, false);
                    }
                }
            }
            top += h;
        }
        c.restore();
    }

    private void drawCheck(Canvas c, float cx, float cy) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(Theme.ACCENT_SELECTED);
        Path check = pathBuffer();
        check.moveTo(cx - 11, cy + 1);
        check.lineTo(cx - 3, cy + 9);
        check.lineTo(cx + 12, cy - 9);
        c.drawPath(check, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void drawForm(Canvas c, RectF card, int which) {
        text(c, "參數", card.left + 36, 178, 22, true,
                Theme.LIST_VALUE, Paint.Align.LEFT, false);
        fieldChrome(c, fieldBox(0));
        if (formToken) {
            text(c, "Token", card.left + 36, 250, 22, true,
                    Theme.LIST_VALUE, Paint.Align.LEFT, false);
            fieldChrome(c, fieldBox(1));
        }
        RectF save = saveButton(card);
        boolean classic = Theme.NAME != null && Theme.NAME.startsWith("iOS");
        if (classic) {
            p.setShader(new LinearGradient(0, save.top, 0, save.bottom,
                    new int[] {0xff78b8ff, 0xff2769c8, 0xff1457b4, 0xff428be4},
                    new float[] {0, .49f, .51f, 1}, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
        } else {
            grad(save, Theme.NAV_BUTTON_TOP, Theme.NAV_BUTTON_BOTTOM);
        }
        rr(c, save, 14);
        p.setShader(null);
        if (pressed == 301) {
            fill(Color.argb(50, 0, 0, 0));
            rr(c, save, 14);
        }
        text(c, "儲存", save.centerX(), save.centerY() + 10, 26, true,
                Color.WHITE, Paint.Align.CENTER, true);
    }

    private void fieldChrome(Canvas c, RectF box) {
        fill(Color.WHITE);
        rr(c, box, 10);
        stroke(c, box, 10, Theme.LIST_BORDER, 1);
    }

    private RectF saveButton(RectF card) {
        float cx = card.centerX();
        return new RectF(cx - 120, 312, cx + 120, 356);
    }

    private void drawStatusCard(Canvas c) {
        RectF card = rightCard();
        cardBase(c, card);
        int dot =
                statusKind == 1
                        ? Color.rgb(52, 199, 89)
                        : statusKind == 2 ? Color.rgb(222, 56, 44) : Theme.ACCENT_SELECTED;
        fill(dot);
        c.drawCircle(card.left + 36, card.top + 42, 11, p);
        text(c, "狀態", card.left + 60, card.top + 52, 28, true,
                Theme.LIST_VALUE, Paint.Align.LEFT, false);
        // Status description, wrapped to at most three lines.
        p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        p.setTextSize(28);
        float maxW = card.width() - 56;
        java.util.List<String> lines = wrap(statusText, maxW, 3);
        float y = card.top + 118;
        for (String line : lines) {
            rawText(c, line, card.left + 28, y, 28, true,
                    Theme.LIST_LABEL, Paint.Align.LEFT, false);
            y += 38;
        }
        p.setTypeface(android.graphics.Typeface.DEFAULT);
        p.setTextSize(24);
        rawText(c, fit(summaryText, maxW), card.left + 28, card.bottom - 30, 24, false,
                Theme.LIST_VALUE, Paint.Align.LEFT, false);
        stroke(c, card, 24, Theme.LIST_BORDER, 1);
    }

    private java.util.List<String> wrap(String value, float maxW, int maxLines) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        String rest = value == null ? "" : value;
        while (!rest.isEmpty() && lines.size() < maxLines) {
            int n = p.breakText(rest, true, maxW, null);
            if (n <= 0) break;
            if (n < rest.length() && lines.size() == maxLines - 1) {
                lines.add(fit(rest, maxW));
                break;
            }
            lines.add(rest.substring(0, n));
            rest = rest.substring(n).trim();
        }
        if (lines.isEmpty()) lines.add("");
        return lines;
    }

    private void drawConnectButton(Canvas c) {
        RectF btn = connectButton();
        shadow(c, btn, 24);
        boolean classic = Theme.NAME != null && Theme.NAME.startsWith("iOS");
        if (classic) {
            p.setShader(new LinearGradient(0, btn.top, 0, btn.bottom,
                    new int[] {0xff78b8ff, 0xff2769c8, 0xff1457b4, 0xff428be4},
                    new float[] {0, .49f, .51f, 1}, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            p.clearShadowLayer();
        } else {
            grad(btn, Theme.NAV_BUTTON_TOP, Theme.NAV_BUTTON_BOTTOM);
        }
        rr(c, btn, 24);
        p.setShader(null);
        if (pressed == 300 || editing()) {
            fill(Color.argb(50, 0, 0, 0));
            rr(c, btn, 24);
        }
        text(c, running ? "中斷連線" : "連線", btn.centerX(), btn.centerY() + 11, 32, true,
                Color.WHITE, Paint.Align.CENTER, true);
    }

    // ----- touch -----

    private int hit(float x, float y) {
        if (y >= 508) return 400 + Math.min(3, Math.max(0, (int) (4 * x / DW())));
        if (!controlsVisible()) return -1;
        RectF btn = connectButton();
        if (btn.contains(x, y)) return editing() ? -1 : 300;
        RectF card = leftCard();
        if (!card.contains(x, y)) return -1;
        if (sub == SUB_NONE) {
            return Math.min(2, (int) ((y - card.top) / 84f));
        }
        if (y < card.top + 56) return 200;
        if (isForm(sub)) {
            return saveButton(card).contains(x, y) ? 301 : -1;
        }
        if (sub == SUB_BT) {
            float top = card.top + 56 - listScroll;
            for (int i = 0; i < btItemCount(); i++) {
                float h = btItemHeight(i);
                if (y >= top && y < top + h)
                    return btItemKind(i) == 1 ? -1 : 100 + i;
                top += h;
            }
            return -1;
        }
        int count = sub == SUB_MODE ? MODE_NAMES.length : authNames.length;
        int index = (int) ((y - card.top - 56 + listScroll) / 62f);
        return index >= 0 && index < count ? 100 + index : -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (getHeight() == 0) return true;
        float s = layout.scale(getHeight());
        float x = e.getX() / s, y = e.getY() / s;
        int action = e.getActionMasked();
        if (tabSliding || animDir != 0 || fading) {
            // Swallow taps mid-animation so nothing fires twice or lands on
            // the wrong row while content is moving.
            pressed = downHit = -1;
            return true;
        }
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downHit = hit(x, y);
                pressed = downHit;
                downX = x;
                downY = y;
                scrollAtDown = listScroll;
                dragged = false;
                if (downHit < 0 && !controlsVisible()) return false; // video touch
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (sub == SUB_AUTH || sub == SUB_BT) {
                    float dy = y - downY;
                    if (Math.abs(dy) > 24) dragged = true;
                    if (dragged) {
                        float content = sub == SUB_BT
                                ? btContentHeight() : authNames.length * 62f;
                        float max = Math.max(0, content - (leftCard().height() - 56));
                        listScroll = Math.max(0, Math.min(max, scrollAtDown - dy));
                        pressed = -1;
                        invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_UP: {
                int up = hit(x, y);
                int hit = downHit;
                pressed = downHit = -1;
                invalidate();
                if (dragged || hit < 0 || hit != up) return true;
                if (hit >= 400) actions.onTab(hit - 400);
                else if (hit == 300) actions.onConnect();
                else if (hit == 301) actions.onSaveForm(sub);
                else if (hit == 200) pop();
                else if (hit >= 100 && sub == SUB_BT) {
                    int item = hit - 100;
                    int kind = btItemKind(item);
                    if (kind == 0) actions.onBluetooth(0, 0);
                    else if (kind == 3) actions.onBluetooth(1, 0);
                    else if (kind == 4)
                        actions.onBluetooth(2, item - 4 - btBonded.length);
                } else if (hit >= 100) actions.onPick(sub, hit - 100);
                else actions.onRow(hit);
                return true;
            }
            default:
                pressed = downHit = -1;
                invalidate();
                return true;
        }
    }
}
