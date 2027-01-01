package android.graphics;

/** JVM test double, excluded from the Android build. */
public final class Rect {
    public int left, top, right, bottom;

    public Rect(int l, int t, int r, int b) {
        left = l;
        top = t;
        right = r;
        bottom = b;
    }

    public Rect(Rect other) { this(other.left, other.top, other.right, other.bottom); }

    public int width() { return right - left; }
    public int height() { return bottom - top; }
    public boolean isEmpty() { return width() <= 0 || height() <= 0; }

    public boolean contains(Rect b) {
        return !isEmpty() && left <= b.left && top <= b.top && right >= b.right && bottom >= b.bottom;
    }

    public void inset(int dx, int dy) {
        left += dx;
        right -= dx;
        top += dy;
        bottom -= dy;
    }
}
