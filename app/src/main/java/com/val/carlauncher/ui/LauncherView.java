package com.val.carlauncher.ui;

import static com.val.carlauncher.core.LauncherState.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.MotionEvent;

public final class LauncherView extends RenderSurface {
    private final InputActions actions;
    final HomeRenderer home;
    final AppsRenderer apps;
    final SettingsRenderer settings;
    final GestureController gestures;

    public LauncherView(Context context, ScreenData host, InputActions actions) {
        super(context, host);
        this.actions = actions;
        home = new HomeRenderer(this);
        apps = new AppsRenderer(this);
        settings = new SettingsRenderer(this);
        gestures = new GestureController(this, actions, new SlideController(this, actions));
        setBackgroundColor(Color.rgb(30, 39, 51));
    }

    void apply(ThemeAssets assets) {
        linenCache = assets.background;
        topStatusBmp = assets.top;
        dockBmp = assets.dock;
        dockSelectedBmp = assets.selected;
        subBgBmp = assets.sub;
        invalidate();
    }

    int designWidth() {
        return Math.max(1, Math.min(2400, Math.round(DW())));
    }

    public Rect navigationBounds() {
        if (getHeight() <= 0 || getWidth() <= 0) return null;
        // ActivityOptions expects screen pixels. The canvas itself starts at the view origin.
        int[] origin = new int[2];
        getLocationOnScreen(origin);
        return layout.navScreenBounds(getHeight(), origin[0], origin[1]);
    }

    public static long slideTime() {
        return Effects.pageSlideMs;
    }

    public static long pushTime() {
        return Effects.subPushMs;
    }

    public void resetSettingsScroll() {
        listScroll = listBase = 0;
    }

    // ----- external (CarPlay) page slide -----
    // The CarPlay page is an overlay owned by the projection page; while it
    // slides in or out, this view draws the neighbouring tab page sliding
    // the other way plus the fixed top bar (title sliding) and dock, exactly
    // like a normal pageSlide between two built-in pages.
    private boolean extActive, extPageSlidesIn, extCarPlayTopBar;
    private int extPage, extDir, extDock;
    private long extStart;
    private String extFromTitle = "", extToTitle = "";

    /**
     * carPlayTopBar: the CarPlay side shows the shared top bar (control
     * page). While projecting it has none, so the neighbouring page's whole
     * top bar slides with its content instead of only the title sliding.
     */
    public void beginExternalSlide(
            int page, boolean pageSlidesIn, String fromTitle, String toTitle,
            int dir, int dockSelected, long startUptime, boolean carPlayTopBar) {
        extActive = true;
        extPage = page;
        extPageSlidesIn = pageSlidesIn;
        extFromTitle = fromTitle;
        extToTitle = toTitle;
        extDir = dir;
        extDock = dockSelected;
        extStart = startUptime;
        extCarPlayTopBar = carPlayTopBar;
        invalidate();
    }

    public void clearExternalSlide() {
        if (!extActive) return;
        extActive = false;
        invalidate();
    }

    public static String tabTitle(int tab) {
        return tab == 0 ? "主畫面" : tab == 1 ? "CarPlay" : tab == 2 ? "應用程式" : "設定";
    }

    public static int tabPage(int tab) {
        return tab == 0 ? PAGE_HOME : tab == 2 ? PAGE_APPS : PAGE_SETTINGS;
    }

    public void resetMotion() {
        gestures.clearPress();
        touchHandler.removeCallbacksAndMessages(null);
        if (cardFrame != null) removeCallbacks(cardFrame);
        if (appsFrame != null) removeCallbacks(appsFrame);
        appsAnimating = cardAnimating = cardTouch = longPressed = false;
        cardDrag = dragOffset = listScroll = listBase = 0;
        actions.cancelTransitions();
        extActive = false;
        hits.clear();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        if (w <= 0 || h <= 0) return;
        resetMotion();
        layout.update(w, h);
        settings.refreshStandard();
        screen.set(0, 0, DW(), 600);
        actions.resized();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        cursor = 0;
        hits.clear();
        float w = getWidth(), h = getHeight();
        layout.update(w, h);
        settings.refreshStandard();
        scale = layout.scale(h);
        offX = 0f;
        offY = 0f;
        canvas.save();
        canvas.scale(scale, scale);
        if (linenCache != null) canvas.drawBitmap(linenCache, null, screen, bitmapPaint);
        else {
            grad(screen, Theme.BG_TOP, Theme.BG_BOTTOM);
            canvas.drawRect(screen, p);
        }
        if (extActive) {
            long elapsed = android.os.SystemClock.uptimeMillis() - extStart;
            if (elapsed < Effects.pageSlideMs) {
                float eased = Effects.ease(0, elapsed / (float) Effects.pageSlideMs);
                float neighbourOffset = extPageSlidesIn
                        ? extDir * (1f - eased) * DW()
                        : -extDir * eased * DW();
                canvas.save();
                canvas.clipRect(0, 96, DW(), 508);
                canvas.translate(neighbourOffset, 0);
                drawPage(canvas, extPage);
                canvas.restore();
                if (extCarPlayTopBar) {
                    topBarSlide(canvas, extFromTitle, extToTitle, extDir, eased);
                } else {
                    // Projecting: no CarPlay top bar, so the neighbouring
                    // page's top bar slides in/out with its content.
                    canvas.save();
                    canvas.clipRect(0, 0, DW(), 96);
                    canvas.translate(neighbourOffset, 0);
                    topBar(canvas, extPageSlidesIn ? extToTitle : extFromTitle);
                    canvas.restore();
                }
                bottomBar(canvas, extDock);
                postInvalidateOnAnimation();
                canvas.restore();
                return;
            }
            extActive = false;
        }
        long pElapsed = android.os.SystemClock.uptimeMillis() - host.state().pageAnimStart;
        if (host.state().pageFrom >= 0
                && host.state().pageFrom != host.state().page
                && pElapsed < Effects.pageSlideMs) {
            float t = pElapsed / (float) Effects.pageSlideMs;
            float eased = Effects.ease(0, t);
            int dir = host.state().page > host.state().pageFrom ? 1 : -1;
            canvas.save();
            canvas.clipRect(0, 96, DW(), 508);
            canvas.save();
            canvas.translate(-dir * eased * DW(), 0);
            drawPage(canvas, host.state().pageFrom);
            canvas.restore();
            canvas.save();
            canvas.translate(dir * (1f - eased) * DW(), 0);
            drawPage(canvas, host.state().page);
            canvas.restore();
            canvas.restore();
            topBarSlide(
                    canvas,
                    pageTitle(host.state().pageFrom),
                    pageTitle(host.state().page),
                    dir,
                    eased);
            bottomBar(
                    canvas,
                    host.state().page == PAGE_HOME ? 0 : host.state().page == PAGE_APPS ? 2 : 3);
            postInvalidateOnAnimation();
        } else {
            drawPage(canvas, host.state().page);
        }
        canvas.restore();
    }

    String pageTitle(int pg) {
        return pg == PAGE_HOME ? "主畫面" : pg == PAGE_APPS ? "應用程式" : "設定";
    }

    void drawPage(Canvas c, int pg) {
        if (pg == PAGE_HOME) home.drawHome(c);
        else if (pg == PAGE_APPS) apps.drawApps(c);
        else settings.drawSettings(c);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestures.onTouchEvent(event);
    }
}
