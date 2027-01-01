package com.val.carlauncher.bluetooth;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;

import java.util.HashSet;
import java.util.Set;

public final class BluetoothMonitor {

    private final Activity activity;
    private final Handler ticker;
    private final Runnable changed;
    private final java.util.concurrent.ExecutorService worker =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Set<String> btConnectedAddresses = new HashSet<>();
    private int btVersion;
    private boolean bluetooth, allowed;
    private BroadcastReceiver btReceiver;

    public BluetoothMonitor(Activity activity, Handler ticker, Runnable changed) {
        this.activity = activity;
        this.ticker = ticker;
        this.changed = changed;
        registerBluetoothReceiver();
    }

    public boolean connected() {
        return bluetooth;
    }

    public void refresh(boolean permission) {
        allowed = permission;
        refreshBluetooth();
    }

    public void close() {
        ++btVersion;
        activity.unregisterReceiver(btReceiver);
        worker.shutdownNow();
    }

    void refreshBluetooth() {
        final int id = ++btVersion;
        boolean acl = !btConnectedAddresses.isEmpty();
        boolean granted = allowed;
        worker.execute(
                () -> {
                    boolean connected = granted && queryBluetooth(acl);
                    ticker.post(
                            () -> {
                                if (!activity.isDestroyed()
                                        && id == btVersion
                                        && bluetooth != connected) {
                                    bluetooth = connected;
                                    changed.run();
                                }
                            });
                });
    }

    void registerBluetoothReceiver() {
        btReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        String action = intent.getAction();
                        BluetoothDevice device =
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                        if (device != null) {
                            try {
                                if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                                    btConnectedAddresses.add(device.getAddress());
                                } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
                                    btConnectedAddresses.remove(device.getAddress());
                                }
                            } catch (Exception ex) {
                                android.util.Log.d(
                                        "Launcher", "Optional operation unavailable", ex);
                            }
                        }
                        if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)
                                && intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)
                                        == BluetoothAdapter.STATE_OFF) btConnectedAddresses.clear();
                        refreshBluetooth();
                    }
                };
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
        activity.registerReceiver(btReceiver, filter);
    }

    boolean queryBluetooth(boolean acl) {
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null || !adapter.isEnabled()) return false;
            if (acl) return true;
            int[] profiles = {
                BluetoothProfile.HEADSET,
                BluetoothProfile.A2DP,
                BluetoothProfile.HEALTH,
                BluetoothProfile.GATT,
                BluetoothProfile.GATT_SERVER,
                BluetoothProfile.HID_DEVICE,
                BluetoothProfile.SAP,
                BluetoothProfile.HEARING_AID
            };
            for (int profile : profiles) {
                try {
                    if (adapter.getProfileConnectionState(profile)
                            == BluetoothProfile.STATE_CONNECTED) return true;
                } catch (Exception ex) {
                    android.util.Log.d("Launcher", "Optional operation unavailable", ex);
                }
            }
            // Bonded-device check via hidden isConnected() (vendor stacks
            // sometimes do not report profile states).
            try {
                Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded != null) {
                    for (BluetoothDevice device : bonded) {
                        try {
                            Object r = device.getClass().getMethod("isConnected").invoke(device);
                            if (Boolean.TRUE.equals(r)) return true;
                        } catch (Exception ex) {
                            android.util.Log.d("Launcher", "Optional operation unavailable", ex);
                        }
                    }
                }
            } catch (Exception ex) {
                android.util.Log.d("Launcher", "Optional operation unavailable", ex);
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
