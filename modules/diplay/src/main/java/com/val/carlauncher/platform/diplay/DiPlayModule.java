package com.val.carlauncher.platform.diplay;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;
import com.val.carlauncher.platform.CarPlayModule;

/**
 * DiPlay provider for the optional CarPlay module.
 * This is the only launcher-side class that knows DiPlay exists; it lives in
 * the :diplay-module Gradle module together with DiPlay's :common/:shared.
 * Excluding that module removes DiPlay entirely.
 * DiPlay: https://github.com/shihabal3amri/DiPlay (GPL-3.0, based on xcertplay)
 */
public final class DiPlayModule implements CarPlayModule {
    @Override public String engineLabel() { return "DiPlay 0.2.23"; }
    @Override public String licenseLabel() { return "GPL-3.0"; }

    @Override public String serviceName() {
        return "com.shilapi.xcertplay.ProjectionService";
    }
}
