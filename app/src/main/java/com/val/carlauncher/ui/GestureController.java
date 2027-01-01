package com.val.carlauncher.ui;

import static com.val.carlauncher.core.LauncherState.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.view.MotionEvent;

import com.val.carlauncher.apps.AppInfo;

final class GestureController {
    private final RenderSurface v;
    private final ScreenData host;

    private final InputActions actions;
    private final SlideController slides;

    GestureController(RenderSurface view, InputActions actions, SlideController slides) {
        this.actions = actions;
        this.slides = slides;
        press = view.press;
        v = view;
        host = v.host;
    }

    HitTarget hitAt(float x, float y) {
        for (int i = v.hits.size() - 1; i >= 0; i--) {
            if (v.hits.get(i).rect.contains(x, y)) return v.hits.get(i);
        }
        return null;
    }

    final SettingRow.Press press;
    private boolean listTouch, dragged;
    // HitTarget and RectF instances are pooled and mutated by every redraw.
    private TapAction downAction;
    private int downIndex;
    private AppInfo downApp;

    void clearPress() {
        press.cancel();
        listTouch = false;
        downAction = null;
        downApp = null;
        dragged = false;
    }

    private boolean listHit(HitTarget h) {
        return h != null
                && (TapAction.HOME_SETTING.equals(h.action)
                        || TapAction.BLUETOOTH_SETTING.equals(h.action)
                        || TapAction.LAUNCHER_SETTING.equals(h.action)
                        || TapAction.PERM_ROW.equals(h.action)
                        || TapAction.ABOUT_ROW.equals(h.action));
    }

    boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            clearPress();
            v.ignoreGesture =
                    v.appsAnimating
                            || v.cardAnimating
                            || host.state()
                                    .switching(
                                            android.os.SystemClock.uptimeMillis(),
                                            Effects.pageSlideMs)
                            || host.state()
                                    .pushing(
                                            android.os.SystemClock.uptimeMillis(),
                                            Effects.subPushMs);
        }
        if (v.ignoreGesture) return true;
        if (e.getPointerCount() != 1) {
            if (v.longPressTask != null) v.touchHandler.removeCallbacks(v.longPressTask);
            v.ignoreGesture = true;
            v.cardTouch = false;
            v.cardDrag = v.dragOffset = 0;
            clearPress();
            v.invalidate();
            return true;
        }
        float x = (e.getX() - v.offX) / v.scale;
        float y = (e.getY() - v.offY) / v.scale;
        if (listTouch) {
            HitTarget current = hitAt(x, y);
            TapAction action = current == null ? null : current.action;
            int index = current == null ? -1 : current.index;
            if (e.getPointerCount() != 1 || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                press.cancel();
                v.invalidate();
            } else if (press.move(action, index, x, y)) {
                v.invalidate();
            }
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dy = y - v.downY;
                if (Math.abs(dy) > 24) {
                    press.cancel();
                    listDrag(dy);
                    v.invalidate();
                }
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                listRelease();
                boolean commit = press.matches(action, index);
                clearPress();
                if (commit) handleTap(current);
                v.invalidate();
            } else if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) clearPress();
            return true;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                {
                    v.downX = x;
                    v.downY = y;
                    v.downAt = android.os.SystemClock.uptimeMillis();
                    v.longPressed = false;
                    v.cardTouch =
                            host.state().page == PAGE_HOME
                                    && host.option(KEY_MUSIC, true)
                                    && v.layout.swipeCardBox().contains(x, y);
                    final HitTarget hit = hitAt(x, y);
                    // An empty area on the subpage cannot initiate a row tap.
                    if (host.state().page == PAGE_SETTINGS
                            && host.state().settingsSub != SUB_NONE
                            && (listHit(hit) || hit == null)) {
                        listTouch = true;
                        v.downX = x;
                        v.downY = y;
                        if (hit != null) press.begin(hit.action, hit.index, x, y);
                        v.invalidate();
                        return true;
                    }
                    if (hit != null) {
                        downAction = hit.action;
                        downIndex = hit.index;
                        downApp = hit.app;
                    }
                    final AppInfo pressed = downApp;
                    if (hit != null && TapAction.APP.equals(hit.action)) {
                        v.longPressTask =
                                () -> {
                                    v.longPressed = true;
                                    actions.longPress(pressed);
                                };
                        v.touchHandler.postDelayed(v.longPressTask, 550);
                    }
                    return true;
                }
            case MotionEvent.ACTION_MOVE:
                {
                    if (!dragged && Math.abs(x - v.downX) <= 24 && Math.abs(y - v.downY) <= 24)
                        return true;
                    if (!dragged) {
                        dragged = true;
                        if (v.longPressTask != null)
                            v.touchHandler.removeCallbacks(v.longPressTask);
                    }
                    if (v.cardTouch && !v.cardAnimating) {
                        float dx = x - v.downX;
                        if ((host.state().cardPage == 0 && dx > 0)
                                || (host.state().cardPage == 1 && dx < 0)) {
                            dx *= 0.35f;
                        }
                        v.cardDrag = dx;
                        v.invalidate();
                    }
                    if (host.state().settingsSub != 0) {
                        float dy = y - v.downY;
                        listDrag(dy);
                        v.invalidate();
                    }
                    if (host.state().page == PAGE_APPS && !v.appsAnimating) {
                        int pages = pageCount(host.visibleApps().size());
                        float dx = x - v.downX;
                        // rubber-band at the first/last page
                        if ((host.state().appsPage == 0 && dx > 0)
                                || (host.state().appsPage == pages - 1 && dx < 0)) {
                            dx *= 0.35f;
                        }
                        v.dragOffset = dx;
                        v.invalidate();
                    }
                    return true;
                }
            case MotionEvent.ACTION_UP:
                {
                    if (v.longPressTask != null) v.touchHandler.removeCallbacks(v.longPressTask);
                    if (v.longPressed) return true;
                    float dx = x - v.downX;
                    if (v.cardTouch
                            && !v.cardAnimating
                            && Math.abs(y - v.downY) < 120
                            && Math.abs(dx) > 24) {
                        int target = host.state().cardPage;
                        if (dx < -50) target = Math.min(1, host.state().cardPage + 1);
                        else if (dx > 50) target = Math.max(0, host.state().cardPage - 1);
                        slides.animateCardToPage(target, v.layout.swipeCardBox().width());
                        v.cardTouch = false;
                        return true;
                    }
                    v.cardTouch = false;
                    v.cardDrag = 0f;
                    if (host.state().page == PAGE_APPS
                            && !v.appsAnimating
                            && Math.abs(y - v.downY) < 120
                            && Math.abs(dx) > 24) {
                        int pages = pageCount(host.visibleApps().size());
                        int target = host.state().appsPage;
                        if (dx < -70) target = Math.min(pages - 1, host.state().appsPage + 1);
                        else if (dx > 70) target = Math.max(0, host.state().appsPage - 1);
                        slides.animateAppsToPage(target);
                        return true;
                    }
                    v.dragOffset = 0f;
                    listRelease();
                    v.invalidate();
                    if (!dragged && Math.abs(dx) <= 24 && Math.abs(y - v.downY) <= 24) {
                        HitTarget hit = hitAt(x, y);
                        if (hit != null
                                && !listHit(hit)
                                && hit.action.equals(downAction)
                                && hit.index == downIndex
                                && hit.app == downApp) handleTap(hit);
                    }
                    return true;
                }
            case MotionEvent.ACTION_CANCEL:
                if (v.longPressTask != null) v.touchHandler.removeCallbacks(v.longPressTask);
                v.longPressTask = null;
                v.cardTouch = v.longPressed = false;
                if (!v.appsAnimating) v.dragOffset = 0;
                if (!v.cardAnimating) v.cardDrag = 0;
                v.invalidate();
                return true;
        }
        return false;
    }

    private float listMin() {
        return Math.min(0, 492 - (112 + 76 * v.listRows));
    }

    private void listDrag(float dy) {
        float target = v.listBase + dy;
        float min = listMin();
        if (target > 0) target *= 0.35f;
        else if (target < min) target = min + (target - min) * 0.35f;
        v.listScroll = Math.max(min - 80, Math.min(80, target));
    }

    private void listRelease() {
        float min = listMin();
        float target = Math.max(min, Math.min(0, v.listScroll));
        v.listBase = target;
        if (v.listScroll != target) {
            android.animation.ValueAnimator back =
                    android.animation.ValueAnimator.ofFloat(v.listScroll, target);
            back.setDuration(250);
            back.addUpdateListener(
                    a -> {
                        v.listScroll = (float) a.getAnimatedValue();
                        v.invalidate();
                    });
            back.start();
        }
    }

    private void handleTap(HitTarget hit) {
        actions.tap(hit.action, hit.index, hit.app);
    }
}
