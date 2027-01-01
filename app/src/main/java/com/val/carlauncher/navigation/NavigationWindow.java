package com.val.carlauncher.navigation;

import android.content.Intent;
import android.graphics.Rect;

public interface NavigationWindow {
    interface Owner {
        boolean canDisplay();

        int taskId();

        void closed();
    }

    void openWindow(Owner owner, Intent map, Rect panel);

    void closeFor(Owner owner);
}
