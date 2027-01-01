package com.val.carlauncher.vehicle;

import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;

/** Vehicle speed and course use GNSS fixes only. No network fixes can overwrite them. */
final class GpsSource implements LocationListener {
    final DriveState data = new DriveState();
    private LocationManager manager;
    private final Runnable changed;

    public GpsSource(Runnable changed) {
        this.changed = changed;
    }

    public void start(LocationManager m) {
        if (manager != null || m == null) return;
        try {
            m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500, 0, this);
            manager = m;
            if (m.isProviderEnabled(LocationManager.GPS_PROVIDER))
                onLocationChanged(m.getLastKnownLocation(LocationManager.GPS_PROVIDER));
        } catch (RuntimeException e) {
            Log.w("GPS", "GNSS unavailable", e);
        }
    }

    public void stop() {
        if (manager == null) return;
        try {
            manager.removeUpdates(this);
        } catch (RuntimeException e) {
            Log.w("GPS", "stop", e);
        }
        manager = null;
        data.reset();
    }

    public void onLocationChanged(Location loc) {
        if (manager == null
                || loc == null
                || !LocationManager.GPS_PROVIDER.equals(loc.getProvider())) return;
        data.accept(
                loc.getElapsedRealtimeNanos() / 1000000L,
                loc.hasSpeed() ? loc.getSpeed() : Float.NaN,
                loc.hasBearing() ? loc.getBearing() : Float.NaN);
        changed.run();
    }

    public void onProviderDisabled(String name) {
        data.reset();
        changed.run();
    }

    public void onProviderEnabled(String name) {}

    public void onStatusChanged(String name, int status, Bundle extras) {}
}
