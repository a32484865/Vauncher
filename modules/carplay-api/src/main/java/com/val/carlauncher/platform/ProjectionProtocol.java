package com.val.carlauncher.platform;

/**
 * Shared IPC contract between the launcher-owned projection page (main
 * process) and the headless receiver service ({@code :carplay} process).
 *
 * This is the single definition of the Messenger message codes, Bundle keys,
 * connection modes and state names. Both sides must use these constants:
 * changing a value here changes both sides together, so a mismatch can no
 * longer compile cleanly and then fail silently on the car.
 */
public final class ProjectionProtocol {
    private ProjectionProtocol() {}

    // Launcher page -> receiver service
    public static final int MSG_REGISTER = 1;
    public static final int MSG_SURFACE = 2;
    public static final int MSG_CONNECT = 3;
    public static final int MSG_DISCONNECT = 4;
    public static final int MSG_TOUCH = 5;
    public static final int MSG_MODE = 6;
    public static final int MSG_AUTH = 7;
    public static final int MSG_PHONE = 8;

    public static final int MSG_SAVE_WIFI = 9;

    // Receiver service -> launcher page
    public static final int MSG_STATE = 10;
    public static final int MSG_REQUEST_PERMISSIONS = 11;
    public static final int MSG_VPN = 12;
    public static final int MSG_HOME = 13;

    // Bundle keys
    public static final String KEY_WIFI_RESULT = "wifiResult";
    public static final String KEY_CONNECTED = "connected";
    // Consent references one in-memory group snapshot. It is never a persistent setting.
    public static final String KEY_RESET_ID = "p2pResetId";
    public static final String STATE_P2P_CONFIRM = "p2p_confirm";
    public static final String STATE_P2P_RESETTING = "p2p_resetting";
    public static final String STATE_P2P_STOPPED = "p2p_stopped";
    public static final String STATE_P2P_BUSY = "p2p_busy";
    public static final String STATE_P2P_UNAVAILABLE = "p2p_unavailable";
    public static final String STATE_P2P_CHANNEL = "p2p_channel";
    public static final String STATE_PAIR_REQUIRED = "pair_required";
    public static final String STATE_PHONE_TIMEOUT = "phone_timeout";
    public static final String STATE_FAILED = "failed";
    public static final String KEY_STATE = "state";
    public static final String KEY_RUNNING = "running";
    public static final String KEY_MODE = "mode";
    public static final String KEY_TARGET = "target";
    public static final String KEY_PHONE = "phone";
    public static final String KEY_SSID = "ssid";
    public static final String KEY_PASSWORD = "password";
    public static final String KEY_SURFACE = "surface";
    public static final String KEY_ASKED = "asked";
    public static final String KEY_WIDTH = "w";
    public static final String KEY_HEIGHT = "h";
    public static final String KEY_POINTS = "points";
    public static final String KEY_ADDRESS = "address";
    public static final String KEY_PARAM = "param";
    public static final String KEY_TOKEN = "token";
    public static final String KEY_PERMISSIONS = "permissions";

    // Connection modes (MSG_MODE / KEY_MODE values)
    public static final int MODE_MANUAL_HOTSPOT = 0;
    public static final int MODE_EXISTING_WIFI = 1;
    public static final int MODE_WIFI_DIRECT = 2;
    public static final int MODE_USB = 3;

    // State names published with MSG_STATE / KEY_STATE. The service never
    // publishes the Wi-Fi password back; it keeps the saved passphrase.
    public static final String STATE_IDLE = "idle";
    public static final String STATE_LOADING = "loading";
    public static final String STATE_STARTING = "starting";
    public static final String STATE_WAITING = "waiting";
    public static final String STATE_PAIRING = "pairing";
    public static final String STATE_MFI = "mfi";
    public static final String STATE_AUTH = "auth";
    public static final String STATE_VIDEO = "video";
    public static final String STATE_PERMISSION = "permission";
    public static final String STATE_CREDENTIALS = "credentials";
    public static final String STATE_CONFIG = "config";
    public static final String STATE_SURFACE = "surface";
    public static final String STATE_BLUETOOTH = "bluetooth";
    public static final String STATE_ERROR = "error";

    // Activity request codes used by the projection page in MainActivity
    public static final int REQ_PERMISSIONS = 891;
    public static final int REQ_VPN = 892;
    public static final int REQ_BLUETOOTH = 893;

    /** Intent extra selecting a launcher tab; see LauncherApplication.TAB. */
    public static final String EXTRA_TAB = "com.val.carlauncher.TAB";
    public static final int TAB_HOME = 0;
    public static final int TAB_CARPLAY = 1;

    /** Launcher entry activity class, for receiver-side "open CarPlay" actions. */
    public static final String MAIN_ACTIVITY_CLASS = "com.val.carlauncher.MainActivity";
}
