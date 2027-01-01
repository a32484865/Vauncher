package com.val.carlauncher.platform.ts18;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.util.Log;

/**
 * TS18 vendor Bluetooth service (com.tw.service.xt.CommandService).
 * AIDL interface ITWCommandAidl, discovered from the stock firmware:
 * registerTWCommandCallback = transaction 1, btGetConnectedStatus = 28,
 * callback onBtConnectedStatus(int) = transaction 5 on
 * ITWCommandCallbackAidl. The service is exported with no permission.
 */
final class TwBtService {

    interface Listener {
        void onVendorBtStatus(int status);
    }

    private static final String TAG = "TwBtService";
    private static final String DESCRIPTOR = "com.tw.service.xt.aidl.ITWCommandAidl";
    private static final String CALLBACK_DESCRIPTOR =
            "com.tw.service.xt.aidl.ITWCommandCallbackAidl";
    private static final int TX_REGISTER_CALLBACK = 1;
    private static final int TX_UNREGISTER_CALLBACK = 2;
    private static final int TX_BT_GET_CONNECTED_STATUS = 28;
    private static final int TX_ON_BT_CONNECTED_STATUS = 5;

    private final Context context;
    private final Listener listener;
    private volatile IBinder remote;
    private boolean bound;

    private final Binder callback =
            new Binder() {
                @Override
                protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                        throws android.os.RemoteException {
                    if (code == TX_ON_BT_CONNECTED_STATUS) {
                        data.enforceInterface(CALLBACK_DESCRIPTOR);
                        int status = data.readInt();
                        Log.i(TAG, "onBtConnectedStatus=" + status);
                        listener.onVendorBtStatus(status);
                        if (reply != null) reply.writeNoException();
                        return true;
                    }
                    return super.onTransact(code, data, reply, flags);
                }
            };

    private final ServiceConnection connection =
            new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder service) {
                    remote = service;
                    Log.i(TAG, "CommandService connected");
                    transact(TX_REGISTER_CALLBACK, true);
                    transact(TX_BT_GET_CONNECTED_STATUS, false);
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    remote = null;
                    listener.onVendorBtStatus(-1);
                    Log.i(TAG, "CommandService disconnected");
                }
            };

    TwBtService(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    boolean start() {
        try {
            Intent intent = new Intent("com.tw.service.xt.CommandService.Bind");
            intent.setPackage("com.tw.service.xt");
            bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
            Log.i(TAG, "bindService=" + bound);
        } catch (Exception e) {
            Log.w(TAG, "bind failed", e);
            bound = false;
        }
        return bound;
    }

    void queryStatus() {
        transact(TX_BT_GET_CONNECTED_STATUS, false);
    }

    void close() {
        if (remote != null) transact(TX_UNREGISTER_CALLBACK, true);
        if (bound) {
            try {
                context.unbindService(connection);
            } catch (Exception e) {
                Log.w(TAG, "unbind failed", e);
            }
            bound = false;
        }
        remote = null;
    }

    boolean requestProfiles() {
        return transact(22, false); // ITWCommandAidl.btOpenMusic on the supplied XT firmware
    }

    private boolean transact(int code, boolean withCallback) {
        IBinder service = remote;
        if (service == null) return false;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            if (withCallback) data.writeStrongBinder(callback);
            if (!service.transact(code, data, reply, 0)) return false;
            reply.readException();
            return true;
        } catch (Exception e) {
            Log.w(TAG, "transact " + code + " failed", e);
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
