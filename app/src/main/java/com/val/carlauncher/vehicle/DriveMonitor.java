package com.val.carlauncher.vehicle;

import android.content.Context;
import android.location.LocationManager;
import android.os.Handler;

import java.util.function.BooleanSupplier;

/** Owns the GNSS subscription and schedules the next expiration on the UI thread. */
public final class DriveMonitor {
    private final Context context;
    private final Handler ticker;
    private final Runnable changed;
    private final BooleanSupplier mph;
    private final Runnable timeout = this::update;
    private final GpsSource gps = new GpsSource(this::update);
    private int speed = -1;
    private boolean fixed, visible;
    private String heading = "--";

    public DriveMonitor(Context context, Handler ticker, BooleanSupplier mph, Runnable changed) {
        this.context = context;
        this.ticker = ticker;
        this.mph = mph;
        this.changed = changed;
    }

    public int speed() {
        return speed;
    }

    public boolean fixed() {
        return fixed;
    }

    public String heading() {
        return heading;
    }

    public void start(boolean allowed) {
        visible = true;
        if (allowed) gps.start(context.getSystemService(LocationManager.class));
        else gps.stop();
        update();
    }

    public void stop() {
        visible = false;
        gps.stop();
        ticker.removeCallbacks(timeout);
    }

    public void update() {
        ticker.removeCallbacks(timeout);
        if (!visible) return;
        long now = android.os.SystemClock.elapsedRealtime();
        DriveState d = gps.data;
        int value = d.speed(now, mph.getAsBoolean());
        boolean ok = d.valid(now);
        String dir = d.direction(now);
        if (value != speed || fixed != ok || !dir.equals(heading)) {
            speed = value;
            fixed = ok;
            heading = dir;
            changed.run();
        }
        long next = d.next(now);
        if (next != Long.MAX_VALUE) ticker.postDelayed(timeout, Math.max(1, next - now));
    }
}
