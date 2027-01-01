package com.val.carlauncher.platform.ts18;

import android.app.Activity;
import android.content.*;
import android.os.Handler;
import android.util.Log;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Explicit source selection. Never issue play/pause as an automatic fallback. */
public final class BluetoothAudio implements com.val.carlauncher.platform.AudioModule {
    private static final String ZLINK = "com.zjinnova.zlink";
    private static final String TAG = "ValPyenBT";
    private static final SourceGate gate = new SourceGate();
    private Activity activity;
    private Handler main;
    private TwBtService monitor;
    private Integer phoneStatus;
    private boolean phoneConnected() { return Integer.valueOf(2).equals(phoneStatus); }
    public Integer status() { return phoneStatus; }
    public void refresh() { monitor.queryStatus(); }
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private BooleanSupplier auto, wake, guard, boot;
    private Consumer<String> feedback;
    private boolean visible, busy, pendingWake;
    private volatile int generation;
    private volatile boolean closed;
    private final Runnable automatic = this::attempt;

    public boolean attach(Activity a, Handler handler, Runnable changed,
            BooleanSupplier auto, BooleanSupplier wake, BooleanSupplier guard,
            BooleanSupplier boot, Consumer<String> feedback) {
        activity = a;
        main = handler;
        try {
            if (!a.getPackageManager().getApplicationInfo("com.tw.bt", 0).enabled) return false;
            Class<?> type = Class.forName("android.tw.john.TWUtil", false, a.getClassLoader());
            type.getMethod("open", int.class, short[].class, int.class);
            type.getMethod("write", int.class, int.class, int.class);
            type.getMethod("close", boolean.class);
        } catch (Exception | LinkageError e) {
            Log.i(TAG, "TS18 audio API unavailable", e);
            return false;
        }
        monitor = new TwBtService(a, status -> handler.post(() -> {
            if (closed) return;
            boolean before = phoneConnected();
            phoneStatus = status < 0 ? null : Integer.valueOf(status);
            if (before != phoneConnected()) connectionChanged();
            changed.run();
        }));
        this.auto = auto;
        this.wake = wake;
        this.guard = guard;
        this.boot = boot;
        this.feedback = feedback;
        IntentFilter f = new IntentFilter(ZLINK);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        if (android.os.Build.VERSION.SDK_INT >= 33) a.registerReceiver(receiver, f, 2);
        else a.registerReceiver(receiver, f);
        if (monitor.start()) return true;
        close();
        return false;
    }

    private boolean asleep;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ZLINK.equals(action)) {
                gate.event(intent.getStringExtra("status"));
                if (blocked(false)) cancel();
            } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                asleep = true;
                pendingWake = false;
                cancel();
            } else if (Intent.ACTION_SCREEN_ON.equals(action) && asleep) {
                asleep = false;
                pendingWake = wake.getAsBoolean();
                refresh();
                schedule();
            }
        }
    };

    private boolean blocked(boolean automatic) {
        return gate.blocked(guard.getAsBoolean(), automatic, boot.getAsBoolean());
    }

    public void resume() {
        visible = true;
        if (pendingWake) schedule();
    }

    public void pause() {
        visible = false;
        cancel();
    }

    public void connectionChanged() {
        if (!phoneConnected()) cancel();
        else if (auto.getAsBoolean() || pendingWake) schedule();
    }

    public void cancel() {
        generation++;
        main.removeCallbacks(automatic);
    }

    private void schedule() {
        main.removeCallbacks(automatic);
        if (visible && !asleep) main.postDelayed(automatic, 3500);
    }

    private void attempt() {
        boolean enabled = pendingWake ? wake.getAsBoolean() : auto.getAsBoolean();
        pendingWake = false;
        if (!visible || asleep || !enabled || !phoneConnected() || busy) return;
        if (blocked(true)) {
            Log.i(TAG, "Skipped automatic source: ZLink active/unknown or CarPlay startup");
            return;
        }
        submit(0, true);
    }

    public void manual(int mode) {
        if (busy || closed) return;
        cancel();
        pendingWake = false;
        if (blocked(false)) {
            feedback.accept("ZLink 或通話使用中，已保留原音源");
            return;
        }
        if (mode == 2) {
            try {
                activity.sendBroadcast(new Intent("dofun.receive.bluetooth.paly.pause")
                        .setPackage("com.tw.bt"));
                feedback.accept("已送出播放／暫停廣播，需原廠藍芽頁常駐");
            } catch (RuntimeException e) {
                feedback.accept("無法送出播放指令");
            }
        } else submit(mode, false);
    }

    private void submit(int mode, boolean automaticRequest) {
        int token = generation;
        busy = true;
        io.execute(() -> {
            String result;
            try {
                if (mode == 1) {
                    result = token == generation && monitor.requestProfiles()
                            ? "已請求補連，請確認手機音訊狀態" : "XT 服務未就緒或不支援";
                } else {
                    Integer rc = Ts18Source.request(() -> token == generation && !closed);
                    Log.i(TAG, "source request result=" + rc);
                    result = rc == null ? "已取消" : rc < 0 ? "音源請求失敗" : "已請求藍芽音源，請確認聲音";
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                Log.w(TAG, "TS18 source unavailable", e);
                result = "車機音源介面無法使用，請試備用控制";
            }
            final String message = result;
            if (!closed) main.post(() -> {
                busy = false;
                if (!closed && token == generation && !automaticRequest) feedback.accept(message);
            });
        });
    }

    public void close() {
        closed = true;
        cancel();
        monitor.close();
        activity.unregisterReceiver(receiver);
        io.shutdown();
    }
}
