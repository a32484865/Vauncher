package com.val.carlauncher.navigation;

import android.graphics.Rect;

/** Pixel coordinates on the display. Both stages must stay inside the same dashboard card. */
public final class NavigationPlacement {
    // AOSP TaskLaunchParamsModifier treats nearly coincident corners as a conflict
    // (4 px). Keep clear of the old full-card bounds, the host, and the previous attempt.
    private static final int STEP = 5;
    private final Rect panel;
    private final boolean retry;

    public NavigationPlacement(Rect panel, boolean retry) {
        if (panel == null || panel.width() <= 4 * STEP || panel.height() <= 4 * STEP)
            throw new IllegalArgumentException("Missing or empty navigation panel");
        this.panel = new Rect(panel);
        this.retry = retry;
    }

    private Rect inset(int x) {
        Rect result = new Rect(panel);
        result.inset(x, retry ? 2 * STEP : STEP);
        return result;
    }

    public Rect hostBounds() {
        return inset(2 * STEP);
    }

    public Rect mapBounds() {
        return inset(STEP);
    }

    public boolean fits(Rect actual) {
        return actual != null && !actual.isEmpty() && panel.contains(actual);
    }

    public boolean canRetry() {
        return !retry;
    }
}
