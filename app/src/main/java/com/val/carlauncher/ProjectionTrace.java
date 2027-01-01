package com.val.carlauncher;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Sample only during a transition. Never block the main thread or terminate the process. */
final class ProjectionTrace implements Application.ActivityLifecycleCallbacks {
    private static final String TAG = "VPProjection";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static long until;
    private static boolean running;
    static synchronized void watch(String event) {
        Log.i(TAG, event);
        until = SystemClock.uptimeMillis() + 30000;
        if (running) return;
        running = true;
        new Thread(ProjectionTrace::sample, "ProjectionTrace").start();
    }
    private static void sample() {
        try {
            while (true) {
                synchronized (ProjectionTrace.class) {
                    if (SystemClock.uptimeMillis() >= until) { running = false; return; }
                }
                CountDownLatch ping = new CountDownLatch(1);
                MAIN.post(ping::countDown);
                if (!ping.await(4, TimeUnit.SECONDS)) {
                    StringBuilder report = new StringBuilder("Main thread stalled for 4s");
                    for (StackTraceElement frame : MAIN.getLooper().getThread().getStackTrace()) {
                        if (report.length() > 3400) break;
                        report.append("\n  at ").append(frame);
                    }
                    Log.e(TAG, report.toString());
                }
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            synchronized (ProjectionTrace.class) { running = false; }
            Thread.currentThread().interrupt();
        }
    }
    public void onActivityCreated(Activity a, Bundle b) { watch("created " + a.getLocalClassName()); }
    public void onActivityStarted(Activity a) {}
    public void onActivityResumed(Activity a) { watch("resumed " + a.getLocalClassName()); }
    public void onActivityPaused(Activity a) { watch("paused " + a.getLocalClassName()); }
    public void onActivityStopped(Activity a) {}
    public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    public void onActivityDestroyed(Activity a) { Log.i(TAG, "destroyed " + a.getLocalClassName()); }
}
