package com.val.carlauncher.ui;

/** Row geometry, identity and switch motion are independent of the Android drawing code. */
final class SettingRow {
    enum Type {
        SWITCH,
        NAVIGATION,
        ACTION,
        VALUE
    }

    static final float HEIGHT = 76f;
    static final float TRACK_HALF = 42f;
    static final float TRAVEL_HALF = 24f;
    static final float RIGHT_PAD = 28f;
    final String title;
    final Type type;
    final String key;
    final boolean defaultOn;
    String value;
    private boolean initialized, target;
    private float from;
    private long started, duration;

    SettingRow(String title, Type type) {
        this(title, type, null, false);
    }

    SettingRow(String title, String key, boolean defaultOn) {
        this(title, Type.SWITCH, key, defaultOn);
    }

    private SettingRow(String title, Type type, String key, boolean defaultOn) {
        this.title = title;
        this.type = type;
        this.key = key;
        this.defaultOn = defaultOn;
    }

    static int tileSlot(int item, boolean bt) {
        if (bt || item < 2) return item;
        return item == 2 ? -1 : item - 1;
    }

    static float top(int rows, float contentBottom) {
        return 112f;
    }

    static float center(float top, int i) {
        return top + (i + 0.5f) * HEIGHT;
    }

    static float trackCenter(float right) {
        return right - RIGHT_PAD - TRACK_HALF;
    }

    static float knob(float center, float progress) {
        return center + (2 * progress - 1) * TRAVEL_HALF;
    }

    void observe(boolean on, long now, long millis, String curve) {
        if (initialized && target != on) toggle(target, now, millis, curve);
        else sync(on);
    }

    void sync(boolean on) {
        if (initialized && target == on) return;
        target = on;
        initialized = true;
        duration = 0;
    }

    void toggle(boolean old, long now, long millis, String curve) {
        sync(old);
        from = position(now, curve);
        target = !old;
        started = now;
        duration = Math.round(millis * Math.abs((target ? 1f : 0f) - from));
    }

    boolean running(long now) {
        return duration > 0 && now - started < duration;
    }

    float position(long now, String curve) {
        float end = target ? 1f : 0f;
        if (!running(now)) return end;
        float t = Math.max(0f, (now - started) / (float) duration);
        if ("easeOutCubic".equals(curve)) t = 1 - (1 - t) * (1 - t) * (1 - t);
        else if ("easeInOutCubic".equals(curve))
            t = t < .5f ? 4 * t * t * t : 1 - 4 * (1 - t) * (1 - t) * (1 - t);
        return from + (end - from) * t;
    }

    /** Capture identifiers, not mutable Hit objects, which are pooled per frame. */
    static final class Press {
        private TapAction action;
        private int index;
        private float x, y;

        void begin(TapAction action, int index, float x, float y) {
            this.action = action;
            this.index = index;
            this.x = x;
            this.y = y;
        }

        boolean matches(TapAction action, int index) {
            return this.action != null && this.action.equals(action) && this.index == index;
        }

        boolean move(TapAction action, int index, float x, float y) {
            if (this.action == null) return false;
            if (matches(action, index) && Math.abs(this.x - x) <= 24 && Math.abs(this.y - y) <= 24)
                return false;
            cancel();
            return true;
        }

        void cancel() {
            action = null;
        }
    }
}
