package android.graphics;

/** Only the fields read by Layout are needed in the JVM tests. */
public final class RectF {
    public final float left, top, right, bottom;

    public RectF(float l, float t, float r, float b) {
        left = l;
        top = t;
        right = r;
        bottom = b;
    }
}
