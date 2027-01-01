package com.val.carlauncher.vehicle;

/** All timestamps use elapsedRealtime milliseconds, including time spent asleep. */
public final class DriveState {
    private long fix = -1, speedAt = -1, bearingAt = -1;
    private float speed, bearing;
    private static final String[] DIR = {"北", "東北", "東", "東南", "南", "西南", "西", "西北"};

    public void reset() {
        fix = speedAt = bearingAt = -1;
    }

    public void accept(long time, float metresPerSec, float heading) {
        if (time < 0 || time < fix) return;
        fix = time;
        if (Float.isFinite(metresPerSec) && metresPerSec >= 0) {
            speed = metresPerSec;
            speedAt = time;
            if (speed > 0.5f && Float.isFinite(heading) && heading >= 0) {
                bearing = heading;
                bearingAt = time;
            }
        }
    }

    private boolean fresh(long now, long then, long ttl) {
        return then >= 0 && now >= then && now - then < ttl;
    }

    public boolean valid(long now) {
        return fresh(now, fix, 15000);
    }

    public int speed(long now, boolean mph) {
        if (!fresh(now, speedAt, 3000)) return -1;
        return (int) Math.round(speed * (mph ? 3600.0 / 1609.344 : 3.6));
    }

    public String direction(long now) {
        return fresh(now, bearingAt, 5000) ? DIR[Math.round((bearing % 360) / 45f) % 8] : "--";
    }

    public long next(long now) {
        long due = Long.MAX_VALUE;
        if (valid(now)) due = fix + 15000;
        if (fresh(now, speedAt, 3000)) due = Math.min(due, speedAt + 3000);
        if (fresh(now, bearingAt, 5000)) due = Math.min(due, bearingAt + 5000);
        return due;
    }
}
