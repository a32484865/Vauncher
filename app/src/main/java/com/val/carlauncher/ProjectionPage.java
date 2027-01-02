package com.val.carlauncher;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.val.carlauncher.platform.ProjectionProtocol;
import com.val.carlauncher.ui.ProjectionChrome;
import com.val.carlauncher.ui.ScreenData;
import com.val.carlauncher.localization.Strings;
import java.util.List;

/**
 * Launcher-owned page; no receiver Activity or receiver classes on the UI classpath.
 * All IPC codes/keys/states come from {@link ProjectionProtocol}, shared with
 * the receiver service so the two sides cannot drift apart. Rendering and
 * hit-testing live in {@link ProjectionChrome} (same chrome as the other
 * tabs); this class owns the service binding, state and actions.
 */
final class ProjectionPage implements ServiceConnection, TextureView.SurfaceTextureListener {
    /** Tab-slide coordination with the LauncherView underneath. */
    interface Host {
        void onNavigationBlocked(boolean blocked);
        /** projecting: video fills 0-508 with no top bar on this page. */
        void onEnterSlide(int fromTab, long startUptime, boolean projecting);

        void onExitSlide(int toTab, long startUptime, boolean projecting);

        void onSlideCleared();
    }

    // Page-local states (never published by the service).
    private static final String STATE_USB_MISSING = "usb";
    private static final String STATE_USB_PERMISSION = "usbpermission";
    private static final String STATE_USB_DENIED = "usbdenied";
    private static final int APPLE_VENDOR_ID = 0x05AC;

    private final Activity host;
    private final Host callbacks;
    private final FrameLayout page;
    private final TextureView video;
    private final ProjectionChrome chrome;
    private final EditText fieldA, fieldB;
    private final String component;
    private final Messenger replies;
    private Messenger service;
    private Surface output;
    private boolean connected, bound, running, closed, menu, requested, ready;
    // Display order of the mode picker -> protocol mode values.
    private static final int[] MODE_VALUES = {
        ProjectionProtocol.MODE_WIFI_DIRECT,
        ProjectionProtocol.MODE_MANUAL_HOTSPOT,
        ProjectionProtocol.MODE_USB
    };
    private int mode = ProjectionProtocol.MODE_WIFI_DIRECT;
    private String target = "LOCAL";
    private boolean auto;
    private static final String[] TARGETS = {"LOCAL", "USB_CH341", "I2C", "REMOTE"};
    private String state = ProjectionProtocol.STATE_LOADING, ssid = "", wifiPass = "";
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> { if (!ready) status(ProjectionProtocol.STATE_ERROR); };
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!visible()) return;
            // Clock in the shared top bar, plus the Bluetooth row value:
            // vendor stacks may connect without an ACL broadcast reaching
            // us, so re-check the connected-device name once a second.
            refreshBluetooth();
            main.postDelayed(this, 1000);
        }
    };
    private PendingIntent usbIntent;
    private UsbDevice pendingDevice;
    private String usbAction;
    private boolean pendingUsbAsked;
    private int slideGeneration;
    private int authPick;
    // Bluetooth subpage state (system adapter; vendor stack may not expose it).
    private final List<android.bluetooth.BluetoothDevice> btFoundDevices =
            new java.util.ArrayList<>();
    // ACL-connected devices by address, for the Bluetooth row value.
    private final java.util.Map<String, android.bluetooth.BluetoothDevice>
            btConnectedDevices = new java.util.LinkedHashMap<>();
    private boolean btReceiverOn;
    private String btStatus = "";
    private final BroadcastReceiver btReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (android.bluetooth.BluetoothDevice.ACTION_FOUND.equals(action)) {
                android.bluetooth.BluetoothDevice device =
                        intent.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
                if (device != null && device.getBondState()
                        != android.bluetooth.BluetoothDevice.BOND_BONDED) {
                    boolean known = false;
                    for (android.bluetooth.BluetoothDevice d : btFoundDevices)
                        if (d.getAddress().equals(device.getAddress())) known = true;
                    if (!known) btFoundDevices.add(device);
                }
            } else if (android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                android.bluetooth.BluetoothDevice device =
                        intent.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
                if (device != null) btConnectedDevices.put(device.getAddress(), device);
            } else if (android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
                android.bluetooth.BluetoothDevice device =
                        intent.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
                if (device != null) btConnectedDevices.remove(device.getAddress());
            } else if (android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                if (intent.getIntExtra(android.bluetooth.BluetoothAdapter.EXTRA_STATE, -1)
                        == android.bluetooth.BluetoothAdapter.STATE_OFF)
                    btConnectedDevices.clear();
            } else if (android.bluetooth.BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                int bond = intent.getIntExtra(
                        android.bluetooth.BluetoothDevice.EXTRA_BOND_STATE, -1);
                if (bond == android.bluetooth.BluetoothDevice.BOND_BONDED)
                    btStatus = t("配對完成", "配对完成");
                else if (bond == android.bluetooth.BluetoothDevice.BOND_NONE)
                    btStatus = t("配對失敗", "配对失败");
            }
            refreshBluetooth();
        }
    };
    private boolean slidingOut;
    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (usbAction == null || !usbAction.equals(intent.getAction())) return;
            UsbDevice expected = pendingDevice;
            boolean asked = pendingUsbAsked;
            cancelUsb();
            if (closed || !visible() || slidingOut || running || mode != ProjectionProtocol.MODE_USB) return;
            UsbManager manager = host.getSystemService(UsbManager.class);
            UsbDevice current = manager == null ? null : manager.getDeviceList().get(expected.getDeviceName());
            // Immutable PendingIntent: verify the grant directly, never trust result extras.
            if (current == null || current.getDeviceId() != expected.getDeviceId()
                    || current.getVendorId() != APPLE_VENDOR_ID || current.getProductId() != expected.getProductId()) {
                status(STATE_USB_MISSING);
            } else if (!manager.hasPermission(current)) {
                status(STATE_USB_DENIED);
            } else {
                connect(asked);
            }
        }
    };

    private void cancelUsb() {
        if (usbAction == null) return;
        usbAction = null;
        pendingDevice = null;
        if (usbIntent != null) usbIntent.cancel();
        usbIntent = null;
        host.unregisterReceiver(usbReceiver);
    }

    ProjectionPage(Activity activity, String component, ScreenData data, Host callbacks) {
        this.component = component;
        this.callbacks = callbacks;
        host = activity;
        replies = new Messenger(new Handler(Looper.getMainLooper(), this::receive));
        video = new TextureView(host);
        video.setSurfaceTextureListener(this);
        video.setOnTouchListener(this::touch);
        chrome = new ProjectionChrome(host, data, new ProjectionChrome.Actions() {
            public void onTab(int tab) { tabTapped(tab); }
            public void onRow(int row) { rowTapped(row); }
            public void onPick(int sub, int index) { picked(sub, index); }
            public void onSaveForm(int sub) { saveForm(sub); }
            public void onBluetooth(int action, int index) { bluetooth(action, index); }
            public void onConnect() {
                if (running) send(ProjectionProtocol.MSG_DISCONNECT, null);
                else connect(false);
            }
            public void onSubpageSettled(int sub) { subpageSettled(sub); }
            public void onLeaveForm() { hideFields(); }
        });
        chrome.authNames = TARGETS;
        fieldA = field();
        fieldB = field();
        page = new FrameLayout(host) {
            @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                float unit = (b - t) / 600f;
                // Projection fills the whole screen above the dock (0-508);
                // the control page chrome covers it until video starts.
                video.layout(0, 0, r - l, Math.round(508 * unit));
                chrome.layout(0, 0, r - l, b - t);
                layoutFields();
            }
        };
        page.addView(video);
        page.addView(chrome);
        page.addView(fieldA);
        page.addView(fieldB);
        page.setVisibility(View.GONE);
        host.addContentView(page, new ViewGroup.LayoutParams(-1, -1));
    }

    private EditText field() {
        EditText edit = new EditText(host);
        edit.setSingleLine();
        edit.setBackgroundColor(Color.TRANSPARENT);
        edit.setTextColor(0xff1c222c);
        edit.setHintTextColor(0xff96a0b0);
        edit.setVisibility(View.GONE);
        return edit;
    }

    private void layoutFields() {
        if (fieldA.getVisibility() == View.VISIBLE) {
            android.graphics.Rect a = chrome.fieldRectPx(0);
            fieldA.layout(a.left, a.top, a.right, a.bottom);
        }
        if (fieldB.getVisibility() == View.VISIBLE) {
            android.graphics.Rect b = chrome.fieldRectPx(1);
            fieldB.layout(b.left, b.top, b.right, b.bottom);
        }
    }

    private void hideFields() {
        fieldA.clearFocus();
        fieldB.clearFocus();
        fieldA.setText("");
        fieldB.setText("");
        fieldA.setVisibility(View.GONE);
        fieldB.setVisibility(View.GONE);
        android.view.inputmethod.InputMethodManager imm =
                host.getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (imm != null) imm.hideSoftInputFromWindow(page.getWindowToken(), 0);
    }

    boolean visible() { return page.getVisibility() == View.VISIBLE; }

    void show(boolean connect, int fromTab) {
        final int token = ++slideGeneration;
        chrome.endTabSlide();
        // Park the video at its slide-in start position before the page
        // becomes visible, so a retained last frame cannot flash on screen
        // for one frame before slideVideo's first update runs.
        if (fromTab >= 0 && fromTab != 1 && page.getWidth() > 0) {
            video.setTranslationX((fromTab < 1 ? 1 : -1) * page.getWidth());
        } else {
            video.setTranslationX(0);
        }
        auto = connect;
        // Theme/language may have changed while the page was hidden; the
        // chrome re-reads them instead of caching at construction.
        Strings.set(host.getSharedPreferences("launcher", 0).getString("language", Strings.code()));
        chrome.loadThemeIfChanged();
        chrome.resetSubpage();
        hideFields();
        ensureBtReceiver(); // ACL connect/disconnect updates the row value
        refreshBluetooth();
        slidingOut = false;
        if (!visible()) {
            // The TextureView keeps the last decoded CarPlay frame in its
            // buffer after disconnect; nothing clears it. At rest the opaque
            // control page covers it, but during a tab slide the chrome only
            // draws the controls (transparent elsewhere, so the neighbouring
            // page shows through), which would expose that stale frame
            // sliding in behind the controls. Only a live projection may be
            // visible; refresh() restores alpha when projecting resumes.
            // Alpha (not visibility) keeps the SurfaceTexture alive.
            video.setAlpha(ProjectionProtocol.STATE_VIDEO.equals(state) ? 1f : 0f);
        }
        page.setVisibility(View.VISIBLE);
        callbacks.onNavigationBlocked(true);
        page.bringToFront();
        menu = false;
        chrome.setProjecting(projecting(), false);
        refresh();
        main.removeCallbacks(ticker);
        main.postDelayed(ticker, 1000);
        if (fromTab >= 0 && fromTab != 1) {
            long start = SystemClock.uptimeMillis();
            int dir = fromTab < 1 ? 1 : -1;
            chrome.beginTabSlide(dir, true, start);
            callbacks.onEnterSlide(fromTab, start, projecting());
            main.postDelayed(() -> {
                if (token != slideGeneration) return;
                chrome.endTabSlide();
                video.setTranslationX(0);
                callbacks.onSlideCleared();
            }, ProjectionChrome.slideMs());
            slideVideo(dir, true, start);
        }
        if (!bound) bind(); else autoStart();
    }

    /**
     * Keep the TextureView moving with the sliding page content. Runs on
     * animation frames (the same clock LauncherView and ProjectionChrome
     * draw with) instead of a 16 ms Handler loop, so the video cannot lag
     * or lead the page underneath by a frame. When sliding out, the video
     * is left parked off-screen: resetting it to 0 while the page is still
     * visible lets the compositor present the retained last CarPlay frame
     * full-screen for one frame. hide() resets it after the page is gone.
     */
    private void slideVideo(int dir, boolean entering, long start) {
        final int token = slideGeneration;
        Runnable frame = new Runnable() {
            @Override public void run() {
                if (token != slideGeneration || !visible()) return;
                float t = (SystemClock.uptimeMillis() - start)
                        / (float) ProjectionChrome.slideMs();
                float w = page.getWidth();
                if (t >= 1f) {
                    video.setTranslationX(entering ? 0 : -dir * w);
                    return;
                }
                float eased = ProjectionChrome.pageEase(t);
                video.setTranslationX(entering ? dir * (1f - eased) * w : -dir * eased * w);
                video.postOnAnimation(this);
            }
        };
        frame.run();
    }

    private void tabTapped(int tab) {
        if (tab == 1) {
            if (ProjectionProtocol.STATE_VIDEO.equals(state)) { menu = !menu; refresh(); }
            return;
        }
        exitTo(tab);
    }

    /** Slide out to another tab, same pageSlide as built-in page switches. */
    void exitTo(int tab) {
        if (!visible() || slidingOut || chrome.tabSliding()) return;
        final int token = ++slideGeneration;
        cancelUsb();
        dismissReset();
        slidingOut = true;
        hideFields();
        // Leaving from the control page (disconnected, or menu open over a
        // live stream): the sliding chrome is transparent outside the
        // controls, so a retained last frame would show through behind
        // them for the whole slide. Hide the video for the slide; only a
        // full-screen projection slides its picture out. Alpha keeps the
        // SurfaceTexture (and a live stream) alive underneath.
        if (!projecting()) video.setAlpha(0f);
        chrome.setProjecting(projecting(), false);
        long start = SystemClock.uptimeMillis();
        int dir = tab > 1 ? 1 : -1;
        chrome.beginTabSlide(dir, false, start);
        callbacks.onExitSlide(tab, start, projecting());
        slideVideo(dir, false, start);
        main.postDelayed(() -> {
            if (token != slideGeneration) return;
            // Hide first, with the video still parked off-screen. Resetting
            // the translation or ending the chrome slide before hide() can
            // present one full-screen frame of the last CarPlay image (or
            // the control page) over the settled target page.
            slidingOut = false;
            hide();
            callbacks.onSlideCleared();
        }, ProjectionChrome.slideMs());
    }

    private void bind() {
        status(ProjectionProtocol.STATE_LOADING);
        ready = false;
        main.removeCallbacks(timeout);
        main.postDelayed(timeout, 8000);
        try { bound = host.bindService(new Intent().setClassName(host, component), this, Context.BIND_AUTO_CREATE); }
        catch (RuntimeException e) { bound = false; }
        if (!bound) status(ProjectionProtocol.STATE_ERROR);
    }

    private void autoStart() {
        if (auto && !chrome.editing() && visible() && ready && output != null) {
            auto = false;
            if (!running) connect(false);
        }
    }

    void hide() {
        dismissReset();
        ++slideGeneration;
        chrome.endTabSlide();
        cancelUsb();
        if (STATE_USB_PERMISSION.equals(state)) status(ProjectionProtocol.STATE_IDLE);
        auto = false;
        hideFields();
        main.removeCallbacks(ticker);
        if (ProjectionProtocol.STATE_STARTING.equals(state) && !running) status(ProjectionProtocol.STATE_IDLE);
        if (ProjectionProtocol.STATE_VIDEO.equals(state)) {
            Bundle end = new Bundle(); end.putFloatArray(ProjectionProtocol.KEY_POINTS, new float[0]);
            send(ProjectionProtocol.MSG_TOUCH, end);
        }
        requested = false;
        stopBluetooth();
        page.setVisibility(View.GONE);
        // Reset the slide offset only after the page is gone, and on a
        // later frame, so the retained last frame is never presented at
        // translation 0. If the page is shown again first, show() owns
        // the offset and this must not clobber it.
        page.post(() -> {
            if (!visible()) video.setTranslationX(0);
        });
        callbacks.onNavigationBlocked(connected);
    }

    void back() {
        if (chrome.back()) return;
        if (menu && ProjectionProtocol.STATE_VIDEO.equals(state)) { menu = false; refresh(); }
        else exitTo(0);
    }

    void close() {
        closed = true; connected = false;
        if (service != null) send(ProjectionProtocol.MSG_DISCONNECT, null);
        if (page.getParent() instanceof ViewGroup) ((ViewGroup) page.getParent()).removeView(page);
        hide();
        main.removeCallbacksAndMessages(null);
        if (bound) host.unbindService(this);
        bound = false; service = null;
        if (output != null) { output.release(); output = null; }
    }

    public void onServiceConnected(ComponentName name, IBinder binder) {
        if (closed) return;
        service = new Messenger(binder);
        send(ProjectionProtocol.MSG_REGISTER, null);
        surface();
    }

    public void onServiceDisconnected(ComponentName name) {
        cancelUsb(); requested = false;
        connected = false; callbacks.onNavigationBlocked(visible());
        service = null; ready = false; running = false; status(ProjectionProtocol.STATE_ERROR);
    }

    public void onBindingDied(ComponentName name) {
        if (bound) host.unbindService(this);
        bound = false; onServiceDisconnected(name);
    }

    private void send(int code, Bundle data) {
        if (service == null) return;
        Message m = Message.obtain(null, code);
        m.replyTo = replies;
        if (data != null) m.setData(data);
        try { service.send(m); } catch (RemoteException e) { onServiceDisconnected(null); }
    }

    private boolean receive(Message m) {
        if (closed) return true;
        Bundle b = m.getData();
        if (m.what == ProjectionProtocol.MSG_STATE) {
            ready = true; main.removeCallbacks(timeout);
            connected = b.getBoolean(ProjectionProtocol.KEY_CONNECTED);
            callbacks.onNavigationBlocked(visible() || connected);
            running = b.getBoolean(ProjectionProtocol.KEY_RUNNING);
            mode = b.getInt(ProjectionProtocol.KEY_MODE);
            if (mode == ProjectionProtocol.MODE_EXISTING_WIFI)
                mode = ProjectionProtocol.MODE_WIFI_DIRECT; // removed mode migrates
            if (running || mode != ProjectionProtocol.MODE_USB) cancelUsb();
            if (running) requested = false;
            target = b.getString(ProjectionProtocol.KEY_TARGET, "LOCAL");
            ssid = b.getString(ProjectionProtocol.KEY_SSID, "");
            wifiPass = b.getString(ProjectionProtocol.KEY_PASSWORD, "");
            status(b.getString(ProjectionProtocol.KEY_STATE, ProjectionProtocol.STATE_ERROR));
            if (ProjectionProtocol.STATE_P2P_CONFIRM.equals(state)) {
                auto = false;
                requested = false;
                promptReset(b.getLong(ProjectionProtocol.KEY_RESET_ID));
            } else autoStart();
        } else if (visible()) {
            if (m.what == ProjectionProtocol.MSG_REQUEST_PERMISSIONS)
                host.requestPermissions(b.getStringArray(ProjectionProtocol.KEY_PERMISSIONS),
                        ProjectionProtocol.REQ_PERMISSIONS);
            if (m.what == ProjectionProtocol.MSG_VPN) {
                try {
                    Intent intent = android.net.VpnService.prepare(host);
                    if (intent == null) connect(true);
                    else host.startActivityForResult(intent, ProjectionProtocol.REQ_VPN);
                } catch (RuntimeException e) { status(ProjectionProtocol.STATE_PERMISSION); }
            }
            if (m.what == ProjectionProtocol.MSG_HOME) exitTo(0);
        }
        return true;
    }

    void granted() { if (visible() && requested) connect(true); }

    void vpn(int result) {
        if (result == Activity.RESULT_OK) granted();
        else status(ProjectionProtocol.STATE_PERMISSION);
    }

    private AlertDialog resetDialog;
    private void dismissReset() {
        AlertDialog old = resetDialog;
        resetDialog = null;
        if (old != null) old.dismiss();
    }

    private void promptReset(long id) {
        dismissReset();
        if (id == 0 || !visible() || slidingOut || closed || running || chrome.editing()
                || mode != ProjectionProtocol.MODE_WIFI_DIRECT || host.isFinishing() || host.isDestroyed()) return;
        resetDialog = new AlertDialog.Builder(host)
                .setTitle(t("重設 Wi-Fi Direct？", "重置 Wi-Fi Direct？"))
                .setMessage(t("無法確認現有群組是否屬於 CarPlay。重設會中斷該群組的連線，並重試 CarPlay 一次。",
                        "无法确认现有群组是否属于 CarPlay。重置会中断该群组的连接，并重试 CarPlay 一次。"))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(t("重設並重試", "重置并重试"), (dialog, which) -> {
                    if (resetDialog == dialog && mode == ProjectionProtocol.MODE_WIFI_DIRECT
                            && ProjectionProtocol.STATE_P2P_CONFIRM.equals(state)) connect(true, id);
                })
                .setOnDismissListener(dialog -> { if (resetDialog == dialog) resetDialog = null; })
                .show();
    }

    private void status(String value) {
        if (!ProjectionProtocol.STATE_P2P_CONFIRM.equals(value)) dismissReset();
        state = value;
        refresh();
    }

    private String modeName() {
        switch (mode) {
            case ProjectionProtocol.MODE_MANUAL_HOTSPOT:
                return t("手動熱點", "手动热点");
            case ProjectionProtocol.MODE_USB:
                return "USB";
            default:
                return "Wi-Fi Direct";
        }
    }

    private int modeIndex() {
        for (int i = 0; i < MODE_VALUES.length; i++)
            if (MODE_VALUES[i] == mode) return i;
        return 0;
    }

    private boolean projecting() {
        return ProjectionProtocol.STATE_VIDEO.equals(state) && !menu;
    }

    private void refresh() {
        boolean video = ProjectionProtocol.STATE_VIDEO.equals(state);
        if (video && !chrome.video) {
            chrome.resetSubpage();
            hideFields();
        }
        chrome.video = video;
        chrome.menu = menu;
        // A live projection is the only state that may show the video.
        // Deliberately not hidden here when projection ends: the control
        // page cross-fades in over the last frame, and show()/exitTo()
        // hide it before any tab slide could expose it again.
        if (projecting()) this.video.setAlpha(1f);
        chrome.setProjecting(projecting(), visible() && !chrome.tabSliding());
        chrome.running = running;
        chrome.ready = ready;
        chrome.rowsEnabled = ready && !running
                && !ProjectionProtocol.STATE_P2P_RESETTING.equals(state) && !ProjectionProtocol.STATE_STARTING.equals(state);
        chrome.mode = modeIndex();
        chrome.authIndex = Math.max(0, java.util.Arrays.asList(TARGETS).indexOf(target));
        chrome.rowValues[0] = modeName();
        chrome.rowValues[2] = "MFi · " + target;
        chrome.wifiInfo = mode == ProjectionProtocol.MODE_MANUAL_HOTSPOT;
        chrome.wifiName = ssid;
        chrome.wifiPass = wifiPass;
        chrome.statusText = description();
        chrome.summaryText = modeName();
        chrome.statusKind = video ? 1
                : (ProjectionProtocol.STATE_ERROR.equals(state)
                        || ProjectionProtocol.STATE_FAILED.equals(state)
                        || ProjectionProtocol.STATE_P2P_STOPPED.equals(state)
                        || ProjectionProtocol.STATE_AUTH.equals(state)
                        || STATE_USB_DENIED.equals(state)) ? 2 : 0;
        chrome.invalidate();
    }

    private void surface() {
        Bundle b = new Bundle();
        if (output != null) b.putParcelable(ProjectionProtocol.KEY_SURFACE, output);
        send(ProjectionProtocol.MSG_SURFACE, b);
    }

    public void onSurfaceTextureAvailable(SurfaceTexture t, int w, int h) {
        output = new Surface(t); surface(); autoStart();
        if (requested && ProjectionProtocol.STATE_SURFACE.equals(state)) connect(false);
    }

    public void onSurfaceTextureSizeChanged(SurfaceTexture t, int w, int h) {
        // TextureView scales the negotiated stream to the resized area above the dock.
        // Touch coordinates are normalized against that same view on each event.
        if (requested && ProjectionProtocol.STATE_SURFACE.equals(state) && w >= 2 && h >= 2) connect(false);
    }

    public void onSurfaceTextureUpdated(SurfaceTexture t) {}

    public boolean onSurfaceTextureDestroyed(SurfaceTexture t) {
        if (output != null) { output.release(); output = null; }
        surface(); return true;
    }

    private String usbPermissionAction() { return host.getPackageName() + ".LAUNCHER_USB_PERMISSION"; }

    /**
     * Wired mode: the launcher (foreground, owns the UI) triggers the system
     * USB permission dialog before asking the service to connect, instead of
     * leaving the request to the :carplay process. Returns true when the
     * connect may proceed; otherwise a status explains what is missing.
     * Whether another app (e.g. Zlink) already holds the device is decided
     * by Android's permission/claim state on the car, not assumed here.
     */
    private boolean usbReady(boolean asked) {
        UsbManager manager = host.getSystemService(UsbManager.class);
        UsbDevice iphone = null;
        if (manager != null) {
            for (UsbDevice device : manager.getDeviceList().values()) {
                if (device.getVendorId() == APPLE_VENDOR_ID) { iphone = device; break; }
            }
        }
        if (iphone == null) { requested = false; status(STATE_USB_MISSING); return false; }
        if (manager.hasPermission(iphone)) return true;
        requested = false;
        String action = usbPermissionAction() + "." + java.util.UUID.randomUUID();
        IntentFilter filter = new IntentFilter(action);
        try {
            if (Build.VERSION.SDK_INT >= 33)
                host.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else
                host.registerReceiver(usbReceiver, filter, host.getPackageName() + ".USB_PERMISSION_RESULT", null);
            usbAction = action;
            pendingUsbAsked = asked;
            pendingDevice = iphone;
            usbIntent = PendingIntent.getBroadcast(host, 0, new Intent(action).setPackage(host.getPackageName()),
                    PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);
            status(STATE_USB_PERMISSION);
            manager.requestPermission(iphone, usbIntent);
        } catch (RuntimeException e) {
            cancelUsb();
            status(STATE_USB_DENIED);
        }
        return false;
    }

    private void connect(boolean asked) { connect(asked, 0L); }

    private void connect(boolean asked, long resetId) {
        if (ProjectionProtocol.STATE_P2P_RESETTING.equals(state)) return;
        if (closed || running || !visible() || slidingOut || chrome.editing() || usbAction != null) return;
        if (!ready || service == null) {
            if (bound) host.unbindService(this);
            bound = false; service = null; bind(); return;
        }
        if (!asked && ProjectionProtocol.STATE_STARTING.equals(state)) return;
        if (mode == ProjectionProtocol.MODE_MANUAL_HOTSPOT && ssid.trim().isEmpty()) {
            status(ProjectionProtocol.STATE_CREDENTIALS);
            return;
        }
        requested = true;
        if (output == null || video.getWidth() < 2 || video.getHeight() < 2) { status(ProjectionProtocol.STATE_SURFACE); return; }
        if (mode == ProjectionProtocol.MODE_USB && !usbReady(asked)) return;
        Bundle b = new Bundle();
        b.putInt(ProjectionProtocol.KEY_MODE, mode);
        b.putBoolean(ProjectionProtocol.KEY_ASKED, asked);
        if (resetId != 0) b.putLong(ProjectionProtocol.KEY_RESET_ID, resetId);
        // Video view fills 0-508 design units (full screen above the dock),
        // so these are the projection dimensions the service should use.
        b.putInt(ProjectionProtocol.KEY_WIDTH, video.getWidth() & ~1);
        b.putInt(ProjectionProtocol.KEY_HEIGHT, video.getHeight() & ~1);
        status(resetId == 0 ? ProjectionProtocol.STATE_STARTING : ProjectionProtocol.STATE_P2P_RESETTING);
        send(ProjectionProtocol.MSG_CONNECT, b);
    }

    private boolean touch(View view, MotionEvent e) {
        int action = e.getActionMasked();
        float[] p = new float[4 * e.getPointerCount()];
        for (int i = 0; i < e.getPointerCount(); i++) {
            p[4 * i] = e.getPointerId(i);
            p[4 * i + 1] = Math.min(1, Math.max(0, e.getX(i) / view.getWidth()));
            p[4 * i + 2] = Math.min(1, Math.max(0, e.getY(i) / view.getHeight()));
            p[4 * i + 3] = (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP ||
                (action == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex())) ? 0 : 1;
        }
        Bundle b = new Bundle(); b.putFloatArray(ProjectionProtocol.KEY_POINTS, p);
        send(ProjectionProtocol.MSG_TOUCH, b); return true;
    }

    private String t(String tw, String cn) { return "zh-CN".equals(Strings.code()) ? cn : tw; }

    // ----- left-card rows / pushed options -----

    private void rowTapped(int row) {
        if (row == 1) { // Bluetooth works regardless of receiver state
            refreshBluetooth();
            chrome.openSub(ProjectionChrome.SUB_BT);
            return;
        }
        if (!chrome.rowsEnabled) return;
        if (row == 0) chrome.openSub(ProjectionChrome.SUB_MODE);
        else if (row == 2) chrome.openSub(ProjectionChrome.SUB_AUTH);
    }

    private void picked(int sub, int index) {
        if (sub == ProjectionChrome.SUB_MODE) {
            int value = MODE_VALUES[Math.max(0, Math.min(MODE_VALUES.length - 1, index))];
            if (value != mode) {
                cancelUsb();
                requested = false;
                mode = value; // optimistic; service state confirms
                Bundle b = new Bundle(); b.putInt(ProjectionProtocol.KEY_MODE, value);
                send(ProjectionProtocol.MSG_MODE, b);
                refresh();
            }
            chrome.pop();
        } else if (sub == ProjectionChrome.SUB_AUTH) {
            if (index < 2) {
                Bundle b = new Bundle(); b.putString(ProjectionProtocol.KEY_TARGET, TARGETS[index]);
                send(ProjectionProtocol.MSG_AUTH, b);
                target = TARGETS[index];
                refresh();
                chrome.pop();
            } else {
                authPick = index;
                chrome.formTitle = TARGETS[index];
                chrome.formToken = index == 3;
                fieldA.setHint(index == 2 ? "/dev/i2c-…" : "https://…");
                fieldA.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
                fieldA.setText("");
                fieldB.setHint("Token");
                fieldB.setInputType(129);
                fieldB.setText("");
                chrome.openSub(ProjectionChrome.SUB_AUTH_FORM);
            }
        }
    }

    private void saveForm(int sub) {
        if (sub == ProjectionChrome.SUB_AUTH_FORM) {
            Bundle b = new Bundle();
            b.putString(ProjectionProtocol.KEY_TARGET, TARGETS[authPick]);
            b.putString(ProjectionProtocol.KEY_PARAM, fieldA.getText().toString());
            b.putString(ProjectionProtocol.KEY_TOKEN, fieldB.getText().toString());
            send(ProjectionProtocol.MSG_AUTH, b);
            target = TARGETS[authPick];
            hideFields();
            refresh();
            chrome.popToRoot();
        }
    }

    private void subpageSettled(int sub) {
        if (!visible() || slidingOut || projecting()) return;
        // Text fields are real EditTexts overlaid on the drawn field boxes;
        // they appear once the box-internal slide has settled.
        if (sub == ProjectionChrome.SUB_AUTH_FORM) {
            fieldA.setVisibility(View.VISIBLE);
            fieldB.setVisibility(chrome.formToken ? View.VISIBLE : View.GONE);
            page.requestLayout();
        }
    }

    // ----- Bluetooth subpage (system adapter) -----

    private android.bluetooth.BluetoothAdapter btAdapter() {
        try {
            android.bluetooth.BluetoothManager manager =
                    host.getSystemService(android.bluetooth.BluetoothManager.class);
            return manager == null ? null : manager.getAdapter();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private boolean btPermission() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return host.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0
                && host.checkSelfPermission("android.permission.BLUETOOTH_SCAN") == 0;
    }

    private void requestBtPermission() {
        if (Build.VERSION.SDK_INT >= 31)
            host.requestPermissions(new String[] {
                    "android.permission.BLUETOOTH_CONNECT",
                    "android.permission.BLUETOOTH_SCAN"},
                    ProjectionProtocol.REQ_BLUETOOTH);
    }

    private String btName(android.bluetooth.BluetoothDevice device) {
        try {
            String name = device.getName();
            return name == null || name.isEmpty() ? device.getAddress() : name;
        } catch (SecurityException e) {
            return device.getAddress();
        }
    }

    /** Push the real adapter state into the chrome; never fake success. */
    void bluetoothGranted() { btStatus = ""; refreshBluetooth(); }

    /**
     * Name of a connected device for the Bluetooth row, or null when none
     * is connected (or the name cannot be read, e.g. vendor stack hides
     * it). ACL broadcasts tracked above are the primary source; bonded
     * devices are also checked via the hidden isConnected() the same way
     * BluetoothMonitor does, since vendor stacks do not always broadcast.
     * Phones win over other device classes when several are connected.
     */
    private String btConnectedName(android.bluetooth.BluetoothAdapter adapter) {
        if (adapter == null || !btPermission()) return null;
        java.util.List<android.bluetooth.BluetoothDevice> candidates =
                new java.util.ArrayList<>(btConnectedDevices.values());
        if (candidates.isEmpty()) {
            try {
                for (android.bluetooth.BluetoothDevice d : adapter.getBondedDevices()) {
                    try {
                        Object r = d.getClass().getMethod("isConnected").invoke(d);
                        if (Boolean.TRUE.equals(r)) candidates.add(d);
                    } catch (Exception ignored) {
                    }
                }
            } catch (SecurityException ignored) {
            }
        }
        android.bluetooth.BluetoothDevice pick = null;
        for (android.bluetooth.BluetoothDevice d : candidates) {
            if (pick == null) pick = d;
            try {
                android.bluetooth.BluetoothClass cls = d.getBluetoothClass();
                if (cls != null && cls.getMajorDeviceClass()
                        == android.bluetooth.BluetoothClass.Device.Major.PHONE) {
                    pick = d;
                    break;
                }
            } catch (SecurityException ignored) {
            }
        }
        if (pick == null) return null;
        String name = btName(pick);
        // btName falls back to the address; an address is not a phone
        // name, so report "no name" and let the row show 開啟.
        return name.equals(pick.getAddress()) ? null : name;
    }

    private void refreshBluetooth() {
        android.bluetooth.BluetoothAdapter adapter = btAdapter();
        chrome.btAvailable = adapter != null;
        chrome.btEnabled = adapter != null && adapter.isEnabled();
        chrome.btScanning = adapter != null && adapter.isDiscovering();
        chrome.btStatus = btStatus;
        String connectedName = chrome.btEnabled ? btConnectedName(adapter) : null;
        chrome.rowValues[1] = !chrome.btAvailable
                ? t("無法使用", "无法使用")
                : !chrome.btEnabled ? t("關閉", "关闭")
                : connectedName != null ? connectedName : t("開啟", "开启");
        java.util.List<String> bonded = new java.util.ArrayList<>();
        if (adapter != null && btPermission()) {
            try {
                for (android.bluetooth.BluetoothDevice d : adapter.getBondedDevices())
                    bonded.add(btName(d));
            } catch (SecurityException ignored) {
            }
        }
        chrome.btBonded = bonded.toArray(new String[0]);
        java.util.List<String> found = new java.util.ArrayList<>();
        for (android.bluetooth.BluetoothDevice d : btFoundDevices) found.add(btName(d));
        chrome.btFound = found.toArray(new String[0]);
        chrome.invalidate();
    }

    private void ensureBtReceiver() {
        if (btReceiverOn) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(android.bluetooth.BluetoothDevice.ACTION_FOUND);
        filter.addAction(android.bluetooth.BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(android.bluetooth.BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED);
        try {
            host.registerReceiver(btReceiver, filter);
            btReceiverOn = true;
        } catch (RuntimeException ignored) {
        }
    }

    private void stopBluetooth() {
        android.bluetooth.BluetoothAdapter adapter = btAdapter();
        if (adapter != null) {
            try { adapter.cancelDiscovery(); } catch (RuntimeException ignored) {}
        }
        if (btReceiverOn) {
            try { host.unregisterReceiver(btReceiver); } catch (RuntimeException ignored) {}
            btReceiverOn = false;
        }
    }

    private void bluetooth(int action, int index) {
        android.bluetooth.BluetoothAdapter adapter = btAdapter();
        if (adapter == null) {
            btStatus = t("無法使用系統藍芽", "无法使用系统蓝牙");
            refreshBluetooth();
            return;
        }
        if (!btPermission()) {
            requestBtPermission();
            btStatus = t("缺少藍芽權限", "缺少蓝牙权限");
            refreshBluetooth();
            return;
        }
        ensureBtReceiver();
        try {
            if (action == 0) {
                // enable()/disable() are deprecated and blocked for normal
                // apps on Android 13+; report the real result either way.
                boolean ok = adapter.isEnabled() ? adapter.disable() : adapter.enable();
                btStatus = ok ? "" : t("系統不允許直接開關", "系统不允许直接开关");
            } else if (action == 1) {
                if (!adapter.isEnabled()) {
                    btStatus = t("請先開啟藍芽", "请先开启蓝牙");
                } else if (adapter.isDiscovering()) {
                    adapter.cancelDiscovery();
                    btStatus = "";
                } else {
                    btFoundDevices.clear();
                    btStatus = adapter.startDiscovery()
                            ? "" : t("無法開始搜索", "无法开始搜索");
                }
            } else if (action == 2 && index >= 0 && index < btFoundDevices.size()) {
                android.bluetooth.BluetoothDevice device = btFoundDevices.get(index);
                btStatus = device.createBond()
                        ? t("配對中…", "配对中…") : t("無法開始配對", "无法开始配对");
            }
        } catch (SecurityException e) {
            btStatus = t("缺少藍芽權限", "缺少蓝牙权限");
        }
        refreshBluetooth();
    }

    private String description() {
        switch (state) {
            case ProjectionProtocol.STATE_P2P_CONFIRM: return t("已有 Wi-Fi Direct 群組，點選連線重新檢查", "已有 Wi-Fi Direct 群组，点击连接重新检查");
            case ProjectionProtocol.STATE_P2P_RESETTING: return t("正在重設 Wi-Fi Direct 並重試", "正在重置 Wi-Fi Direct 并重试");
            case ProjectionProtocol.STATE_P2P_STOPPED: return t("重設未完成，請關閉再開啟 Wi-Fi 後重試", "重置未完成，请关闭再开启 Wi-Fi 后重试");
            case ProjectionProtocol.STATE_P2P_BUSY: return t("請先關閉個人熱點再重試", "请先关闭个人热点再重试");
            case ProjectionProtocol.STATE_P2P_UNAVAILABLE: return t("裝置不支援 Wi-Fi Direct", "设备不支持 Wi-Fi Direct");
            case ProjectionProtocol.STATE_P2P_CHANNEL: return t("Wi-Fi Direct 頻道無法使用，請重試", "Wi-Fi Direct 频道无法使用，请重试");
            case ProjectionProtocol.STATE_PAIR_REQUIRED: return t("請先確認 iPhone 藍牙配對", "请先确认 iPhone 蓝牙配对");
            case ProjectionProtocol.STATE_PHONE_TIMEOUT: return t("等待 iPhone 連線逾時", "等待 iPhone 连接超时");
            case ProjectionProtocol.STATE_ERROR: return t("投影服務未回應，請重試", "投影服务未响应，请重试");
            case ProjectionProtocol.STATE_FAILED: return t("CarPlay 連線失敗，請重試", "CarPlay 连接失败，请重试");
            case ProjectionProtocol.STATE_IDLE: return t("選擇連線方式後，點選連線", "选择连接方式后，点击连接");
            case ProjectionProtocol.STATE_BLUETOOTH: return t("無法使用系統藍牙", "无法使用系统蓝牙");
            case ProjectionProtocol.STATE_LOADING: return t("正在載入接收器", "正在加载接收器");
            case ProjectionProtocol.STATE_STARTING: return t("正在建立連線", "正在建立连接");
            case ProjectionProtocol.STATE_WAITING: return t("等待 iPhone 連線", "等待 iPhone 连接");
            case ProjectionProtocol.STATE_PAIRING: return t("請在 iPhone 上確認配對", "请在 iPhone 上确认配对");
            case ProjectionProtocol.STATE_MFI: return t("等待認證裝置", "等待认证设备");
            case ProjectionProtocol.STATE_AUTH: return t("本機認證資料無法使用，請檢查認證設定", "本机认证资料无法使用，请检查认证设置");
            case ProjectionProtocol.STATE_VIDEO: return t("已連線 · 再點底欄 CarPlay 返回投影", "已连接 · 再点底栏 CarPlay 返回投影");
            case ProjectionProtocol.STATE_PERMISSION: return t("缺少連線權限，請在系統設定中允許", "缺少连接权限，请在系统设置中允许");
            case ProjectionProtocol.STATE_CREDENTIALS:
            case ProjectionProtocol.STATE_CONFIG: return t("請檢查 Wi-Fi 名稱、密碼和連線設定", "请检查 Wi-Fi 名称、密码和连接设置");
            case ProjectionProtocol.STATE_SURFACE: return t("等待顯示區就緒", "等待显示区就绪");
            case STATE_USB_MISSING: return t("找不到 iPhone USB 裝置，請接上傳輸線後重試", "找不到 iPhone USB 设备，请接上数据线后重试");
            case STATE_USB_PERMISSION: return t("請在系統視窗允許 USB 存取", "请在系统窗口允许 USB 访问");
            case STATE_USB_DENIED: return t("USB 存取被拒絕，無法有線連線", "USB 访问被拒绝，无法有线连接");
            default: return t("無法連線，請檢查裝置後重試", "无法连接，请检查设备后重试");
        }
    }
}
