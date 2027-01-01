package com.val.carlauncher.ui;

import com.val.carlauncher.apps.AppInfo;

public interface InputActions {
    void tap(TapAction action, int index, AppInfo app);

    void longPress(AppInfo app);

    void selectCard(int index);

    void selectApps(int index);

    void resized();

    void cancelTransitions();
}
