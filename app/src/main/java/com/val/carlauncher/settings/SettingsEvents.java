package com.val.carlauncher.settings;

public interface SettingsEvents {
    void subpage(int sub);

    void languageChanged();

    void theme(String name);

    String[] themes();

    void bluetoothAudio(int mode);

    void musicChanged();

    void speedChanged();
}
