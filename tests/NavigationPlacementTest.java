package com.val.carlauncher.ui;

import android.graphics.Rect;
import com.val.carlauncher.navigation.NavigationPlacement;

public final class NavigationPlacementTest {
    private static int count;

    private static void check(boolean passed) {
        if (!passed) throw new AssertionError("Placement check " + (count + 1));
        count++;
    }

    private static void bounds(Rect r, int l, int t, int right, int bottom) {
        check(r.left == l && r.top == t && r.right == right && r.bottom == bottom);
    }

    // Reproduce the corner conflict predicate for AOSP freeform tasks.
    private static boolean conflict(Rect a, Rect b) {
        return (Math.abs(a.left - b.left) < 4 || Math.abs(a.right - b.right) < 4)
                && (Math.abs(a.top - b.top) < 4 || Math.abs(a.bottom - b.bottom) < 4);
    }

    private static Rect shifted(Rect r, int x, int y) {
        return new Rect(r.left + x, r.top + y, r.right + x, r.bottom + y);
    }

    private static void display(int width, int height, int x, int y) {
        Layout layout = new Layout();
        layout.update(width, height);
        Rect panel = layout.navScreenBounds(height, x, y);
        NavigationPlacement first = new NavigationPlacement(panel, false);
        NavigationPlacement second = new NavigationPlacement(panel, true);
        check(first.canRetry() && !second.canRetry());
        check(first.fits(first.hostBounds()) && second.fits(second.hostBounds()));
        check(!first.fits(null) && !second.fits(new Rect(x, y, x, y)));
        check(!first.fits(shifted(first.hostBounds(), width / 16, height / 16)));
        check(!second.fits(shifted(second.hostBounds(), -width / 16, -height / 16)));
        Rect[] candidates = {panel, first.hostBounds(), first.mapBounds(),
                second.hostBounds(), second.mapBounds()};
        for (int i = 1; i < candidates.length; i++) {
            Rect r = candidates[i];
            check(panel.contains(r) && !r.isEmpty());
            check(r.left + r.right == panel.left + panel.right);
            check(r.top + r.bottom == panel.top + panel.bottom);
            check(r.right < x + Math.round(layout.speedBox().left * layout.scale(height)));
            check(r.bottom < y + Math.round((Layout.DESIGN_HEIGHT - Layout.TAB_BAR_H)
                    * layout.scale(height)));
            for (int j = 0; j < i; j++) check(!conflict(candidates[j], r));
        }
        if (width == 1024 && height == 600) {
            bounds(panel, x + 14, y + 108, x + 704, y + 496);
            bounds(first.mapBounds(), x + 19, y + 113, x + 699, y + 491);
            // Photo: the previous 690 x 388 task moved one diagonal step into the dock.
            Rect old = shifted(panel, 64, 37);
            bounds(old, x + 78, y + 145, x + 768, y + 533);
            check(!first.fits(old) && old.bottom > y + 508);
        }
        panel.inset(50, 50);
        check(first.fits(candidates[1])); // no aliasing the caller's mutable Rect
    }

    public static void main(String[] args) {
        display(1024, 600, 0, 0);
        display(1024, 600, 24, 36);
        display(800, 480, 0, 0);
        display(1280, 720, 0, 0);
        display(1280, 800, 0, 0);
        display(1920, 1080, 0, 0);
        display(1920, 720, 0, 0);
        display(1024, 552, 0, 24);
        System.out.println("PASS: " + count + " navigation placement checks");
    }
}
