package com.val.carlauncher.platform;

import android.app.Activity;
import android.os.Handler;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public interface AudioModule {
    default boolean attach(Activity a, Handler handler, Runnable changed,
            BooleanSupplier auto, BooleanSupplier wake, BooleanSupplier guard,
            BooleanSupplier boot, Consumer<String> feedback) { return false; }
    default Integer status() { return null; }
    default void refresh() {}
    default void resume() {}
    default void pause() {}
    default void cancel() {}
    default void manual(int mode) {}
    default void close() {}
}
