package com.val.carlauncher.ui;

final class SlideController {
    private final RenderSurface v;
    private final ScreenData host;

    private final InputActions actions;

    SlideController(RenderSurface view, InputActions actions) {
        this.actions = actions;
        v = view;
        host = v.host;
    }

    void animateCardToPage(final int target, final float cardW) {
        final float from = v.cardDrag;
        final float to = (host.state().cardPage - target) * cardW;
        final long startAt = android.os.SystemClock.uptimeMillis();
        v.cardAnimating = true;
        final Runnable frame =
                new Runnable() {
                    @Override
                    public void run() {
                        float t =
                                Math.min(
                                        1f,
                                        (android.os.SystemClock.uptimeMillis() - startAt)
                                                / (float) Effects.cardSwipeMs);
                        float eased = Effects.ease(2, t);
                        v.cardDrag = from + (to - from) * eased;
                        v.invalidate();
                        if (t < 1f) {
                            v.postOnAnimation(this);
                        } else {
                            actions.selectCard(target);
                            v.cardDrag = 0f;
                            v.cardAnimating = false;
                            v.invalidate();
                        }
                    }
                };
        v.cardFrame = frame;
        v.postOnAnimation(frame);
    }

    // ----- apps page -----

    void animateAppsToPage(final int target) {
        final float from = v.dragOffset;
        final float to = (host.state().appsPage - target) * v.DW();
        final long startAt = android.os.SystemClock.uptimeMillis();
        final long duration = Effects.appsSwipeMs;
        v.appsAnimating = true;
        final Runnable frame =
                new Runnable() {
                    @Override
                    public void run() {
                        float t =
                                Math.min(
                                        1f,
                                        (android.os.SystemClock.uptimeMillis() - startAt)
                                                / (float) duration);
                        float eased = Effects.ease(3, t);
                        v.dragOffset = from + (to - from) * eased;
                        v.invalidate();
                        if (t < 1f) {
                            v.postOnAnimation(this);
                        } else {
                            actions.selectApps(target);
                            v.dragOffset = 0f;
                            v.appsAnimating = false;
                            v.invalidate();
                        }
                    }
                };
        v.appsFrame = frame;
        v.postOnAnimation(frame);
    }
}
