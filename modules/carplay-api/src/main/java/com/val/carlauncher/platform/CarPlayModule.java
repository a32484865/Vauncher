package com.val.carlauncher.platform;

import android.app.Activity;
import android.util.Log;

/**
 * Optional CarPlay receiver module boundary.
 * The launcher core knows only this interface. A provider (DiPlay) registers
 * by being present on the classpath as
 * com.val.carlauncher.platform.diplay.DiPlayModule; when the module is
 * excluded from the build, load() returns null and the launcher behaves
 * exactly as before (dock CarPlay opens Zlink / the user-selected app).
 */
public interface CarPlayModule {
    /** Display name/version of the engine, e.g. "DiPlay 0.2.23". */
    String engineLabel();
    /** License label, e.g. "GPL-3.0". */
    String licenseLabel();
    /** Private bound receiver component. */
    String serviceName();

    static String defaultLabel() {
        return load() == null ? "Zlink" : "內建 CarPlay";
    }

    static CarPlayModule load() {
        try {
            return Class.forName("com.val.carlauncher.platform.diplay.DiPlayModule")
                    .asSubclass(CarPlayModule.class).getConstructor().newInstance();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            Log.i("Platform", "Optional CarPlay module unavailable");
            return null;
        }
    }
}
