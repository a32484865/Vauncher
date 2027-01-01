package com.val.carlauncher.permissions;

import static com.val.carlauncher.core.AppIdentity.*;

import android.Manifest;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import com.val.carlauncher.localization.Strings;

import java.util.ArrayList;
import java.util.List;

public final class PermissionManager {
    private final Activity activity;

    public PermissionManager(Activity activity) {
        this.activity = activity;
    }

    public boolean approximate() {
        return activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean[] snapshot() {
        return new boolean[] {
            hasLocationPermission(),
            hasBluetoothPermission(),
            hasOverlayPermission(),
            hasNotificationAccess(),
            isDefaultHome()
        };
    }

    public void openOverlaySettings() {
        try {
            Intent i =
                    new Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(i);
        } catch (Exception e) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Exception ex) {
                android.util.Log.d("Launcher", "Optional operation unavailable", ex);
            }
        }
    }

    public boolean hasLocationPermission() {
        return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasBluetoothPermission() {
        return Build.VERSION.SDK_INT < 31
                || activity.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                        == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasOverlayPermission() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(activity);
    }

    public boolean hasNotificationAccess() {
        try {
            String enabled =
                    Settings.Secure.getString(
                            activity.getContentResolver(), "enabled_notification_listeners");
            return enabled != null && enabled.contains(activity.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    public void requestPermissionRow(int index) {
        switch (index) {
            case 0:
                if (!hasLocationPermission()) {
                    activity.requestPermissions(
                            new String[] {
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            },
                            11);
                } else {
                    Toast.makeText(activity, Strings.t("定位權限已允許"), Toast.LENGTH_SHORT).show();
                }
                break;
            case 1:
                if (!hasBluetoothPermission()) {
                    activity.requestPermissions(
                            new String[] {Manifest.permission.BLUETOOTH_CONNECT}, 12);
                } else {
                    Toast.makeText(activity, Strings.t("藍芽權限已允許"), Toast.LENGTH_SHORT).show();
                }
                break;
            case 2:
                if (!hasOverlayPermission()) openOverlaySettings();
                else Toast.makeText(activity, Strings.t("上層顯示已允許"), Toast.LENGTH_SHORT).show();
                break;
            case 4:
                if (!isDefaultHome()) requestDefaultHome();
                else Toast.makeText(activity, Strings.t("已是預設桌面"), Toast.LENGTH_SHORT).show();
                break;
            case 3:
                if (!hasNotificationAccess()) {
                    try {
                        activity.startActivity(
                                new Intent(
                                        "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                    } catch (Exception e) {
                        Toast.makeText(activity, Strings.t("請在系統設定中允許通知存取"), Toast.LENGTH_LONG)
                                .show();
                    }
                } else {
                    Toast.makeText(activity, Strings.t("通知存取已允許"), Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }

    public void requestMissingPermissions() {
        List<String> need = new ArrayList<>();
        if (!hasLocationPermission()) {
            need.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (!hasBluetoothPermission()) need.add(Manifest.permission.BLUETOOTH_CONNECT);
        if (!need.isEmpty()) {
            activity.requestPermissions(need.toArray(new String[0]), 7);
            return;
        }
        if (!hasOverlayPermission()) {
            openOverlaySettings();
            return;
        }
        Toast.makeText(activity, Strings.t("權限已全部允許"), Toast.LENGTH_SHORT).show();
    }

    public boolean isDefaultHome() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) activity.getSystemService(Activity.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return rm.isRoleHeld(RoleManager.ROLE_HOME);
                }
            }
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo info =
                    activity.getPackageManager()
                            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            return info != null && activity.getPackageName().equals(info.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    public void requestDefaultHome() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) activity.getSystemService(Activity.ROLE_SERVICE);
                if (rm != null
                        && rm.isRoleAvailable(RoleManager.ROLE_HOME)
                        && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    activity.startActivityForResult(
                            rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_ROLE_HOME);
                    return;
                }
            }
            activity.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(activity, Strings.t("已是預設桌面，或系統不支援此設定"), Toast.LENGTH_SHORT).show();
        }
    }
}
