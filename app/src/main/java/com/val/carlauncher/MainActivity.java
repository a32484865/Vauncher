package com.val.carlauncher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;

public final class MainActivity extends Activity implements ProjectionHost {
    private LauncherSession session;
    private ProjectionPage projection;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener sourceListener=(prefs,key)->{
        if ("carplay_pkg".equals(key) && projection!=null && !prefs.getString(key,"").isEmpty()) {
            projection.close();
            projection=null;
        }
    };
    public void project(String service, int fromTab) {
        if (projection == null) projection = new ProjectionPage(this, service, session.screenData(),
                new ProjectionPage.Host() {
                    public void onNavigationBlocked(boolean blocked) { session.blockNavigation(blocked); }
                    public void onEnterSlide(int from, long start, boolean projecting) {
                        session.beginCarPlayEnter(from, start, projecting);
                    }
                    public void onExitSlide(int to, long start, boolean projecting) {
                        session.beginCarPlayExit(to, start, projecting);
                    }
                    public void onSlideCleared() {
                        session.clearExternalSlide();
                    }
                });
        projection.show(pendingAuto, fromTab); pendingAuto=false;
    }
    boolean projecting() { return projection!=null && projection.visible(); }

    private boolean pendingAuto;
    private int pendingTab = -1;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Immersive.apply(this);
        session = new LauncherSession(this);
        getSharedPreferences("launcher",0).registerOnSharedPreferenceChangeListener(sourceListener);
        if (saved == null) route(getIntent());
    }

    @Override
    protected void onStart() {
        super.onStart();
        session.start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        session.resume();
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (pendingTab >= 0) {
            int tab = pendingTab;
            pendingTab = -1;
            session.selectTab(tab);
        }
    }

    @Override
    protected void onPause() {
        session.pause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        session.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        getSharedPreferences("launcher",0).unregisterOnSharedPreferenceChangeListener(sourceListener);
        if (projection!=null) projection.close();
        session.close();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (projecting()) { projection.hide(); session.clearExternalSlide(); }
        if (!route(intent)) { pendingTab = -1; session.onHome(); }
    }

    private boolean route(Intent intent) {
        int tab = intent.getIntExtra(com.val.carlauncher.platform.ProjectionProtocol.EXTRA_TAB, -1);
        intent.removeExtra(com.val.carlauncher.platform.ProjectionProtocol.EXTRA_TAB);
        if (tab < 0 || tab > 3 || !com.val.carlauncher.preferences.LauncherPreferences.completed(this)) return false;
        pendingAuto=tab==1;
        pendingTab = tab;
        return true;
    }

    @Override
    public void onBackPressed() {
        if (projecting()) { projection.back(); return; }
        session.back();
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        session.interact();
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) Immersive.apply(this);
        if (session != null) session.focus(focus);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code==com.val.carlauncher.platform.ProjectionProtocol.REQ_PERMISSIONS && projection!=null) { projection.granted(); return; }
        if(code==com.val.carlauncher.platform.ProjectionProtocol.REQ_BLUETOOTH && projecting() && results.length>0 && results[0]==0){projection.bluetoothGranted();return;}
        session.permissionsChanged();
    }

    @Override
    protected void onActivityResult(int code, int result, Intent intent) {
        super.onActivityResult(code, result, intent);
        if (code==com.val.carlauncher.platform.ProjectionProtocol.REQ_VPN && projection!=null) { projection.vpn(result); return; }
        session.result(code, result, intent);
    }
}
