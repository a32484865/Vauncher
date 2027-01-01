package com.val.carlauncher;

import static com.val.carlauncher.preferences.LauncherPreferences.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.WindowManager;

import com.val.carlauncher.localization.Strings;
import com.val.carlauncher.permissions.PermissionManager;
import com.val.carlauncher.setup.SetupActions;
import com.val.carlauncher.setup.SetupState;
import com.val.carlauncher.setup.WelcomeView;
import com.val.carlauncher.startup.StartupCoordinator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WelcomeActivity extends Activity implements SetupActions {
    private SetupState flow;
    private PermissionManager permissions;
    private SharedPreferences prefs;
    private WelcomeView view;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Immersive.apply(this);

        prefs = open(this);
        loadLanguage(prefs);
        StartupCoordinator.cancel();
        permissions = new PermissionManager(this);
        flow =
                new SetupState(
                        savedInstanceState == null
                                ? prefs.getInt(STEP, 0)
                                : savedInstanceState.getInt(STEP));
        view = new WelcomeView(this, flow, this);
        setContentView(view);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        out.putInt(STEP, flow.step());
        super.onSaveInstanceState(out);
    }

    @Override
    protected void onPause() {
        if (!flow.finishing()) prefs.edit().putInt(STEP, flow.step()).apply();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (view != null) view.invalidate();
    }

    @Override
    public void onBackPressed() {
        back();
    }

    public void back() {
        flow.back();
        view.invalidate();
    }

    public void next() {
        flow.next();
        view.invalidate();
    }

    public boolean[] permissionState() {
        return permissions.snapshot();
    }

    public boolean isDefaultHome() {
        return permissions.isDefaultHome();
    }

    public void requestDefaultHome() {
        permissions.requestDefaultHome();
    }

    public void requestPermissionRow(int row) {
        permissions.requestPermissionRow(row);
    }

    public void change(String key, String value) {
        prefs.edit().putString(key, value).apply();
        if (KEY_LANGUAGE.equals(key)) Strings.set(value);
    }

    public String selection(String key, String fallback) {
        return prefs.getString(key, fallback);
    }

    public boolean carPlayEnabled() {
        return prefs.getBoolean(KEY_BOOT_CARPLAY, false);
    }

    public void toggleCarPlay() {
        prefs.edit().putBoolean(KEY_BOOT_CARPLAY, !carPlayEnabled()).apply();
    }

    public void finishFlow() {
        if (!flow.finish()) return;
        setResult(RESULT_OK);
        prefs.edit().remove(STEP).putBoolean(KEY_WELCOME_DONE, true).apply();
        view.animate()
                .translationX(-view.getWidth())
                .setDuration(300)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(this::finish)
                .start();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        view.invalidate();
    }

    public String appLabel(String pkg, String fallback) {
        if (pkg == null || pkg.isEmpty()) return fallback;
        try {
            return getPackageManager()
                    .getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0))
                    .toString();
        } catch (Exception e) {
            return fallback;
        }
    }

    public void pickApp(String title, final String prefKey) {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = getPackageManager().queryIntentActivities(query, 0);
        final List<String> pkgs = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        for (ResolveInfo info : found) {
            String pkg = info.activityInfo.packageName;
            if (!getPackageName().equals(pkg) && !pkgs.contains(pkg)) {
                pkgs.add(pkg);
                labels.add(info.loadLabel(getPackageManager()).toString());
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) order.add(i);
        Collections.sort(order, (a, b) -> labels.get(a).compareToIgnoreCase(labels.get(b)));
        if (KEY_CARPLAY_PKG.equals(prefKey) && com.val.carlauncher.platform.CarPlayModule.load() != null) {
            order.add(0, labels.size());
            labels.add(Strings.t("內建 CarPlay"));
            pkgs.add("");
        }
        String[] sortedLabels = new String[labels.size()];
        final String[] sortedPkgs = new String[pkgs.size()];
        for (int i = 0; i < order.size(); i++) {
            sortedLabels[i] = labels.get(order.get(i));
            sortedPkgs[i] = pkgs.get(order.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle(Strings.t(title))
                .setItems(
                        sortedLabels,
                        (dialog, which) -> {
                            prefs.edit().putString(prefKey, sortedPkgs[which]).apply();
                            view.invalidate();
                        })
                .setNegativeButton(Strings.t("取消"), null)
                .show();
    }
}
