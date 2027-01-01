package com.val.carlauncher.setup;

public interface SetupActions {
    String selection(String key, String fallback);

    boolean carPlayEnabled();

    void back();

    void next();

    void finishFlow();

    void change(String key, String value);

    void toggleCarPlay();

    void pickApp(String title, String key);

    String appLabel(String pkg, String fallback);

    boolean[] permissionState();

    boolean isDefaultHome();

    void requestDefaultHome();

    void requestPermissionRow(int row);
}
