package com.val.carlauncher.media;

public final class PlaybackProgress {

    public static long progress(
            long base, long updated, long now, float rate, boolean playing, long duration) {
        if (base < 0) return 0;
        if (playing && updated > 0 && now >= updated && Float.isFinite(rate))
            base = (long) (base + (now - updated) * (double) rate);
        return Math.max(0, duration > 0 ? Math.min(base, duration) : base);
    }
}
