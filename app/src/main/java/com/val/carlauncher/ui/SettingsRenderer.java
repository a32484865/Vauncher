package com.val.carlauncher.ui;

import static com.val.carlauncher.core.AppIdentity.*;
import static com.val.carlauncher.core.LauncherState.*;
import static com.val.carlauncher.preferences.LauncherPreferences.*;
import static com.val.carlauncher.ui.SettingRow.Type.*;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.val.carlauncher.localization.Strings;

final class SettingsRenderer {
    private final RenderSurface v;
    private final ScreenData host;
    private final Paint p;
    private String standard;
    private final String appVersion;

    SettingsRenderer(RenderSurface view) {
        v = view;
        host = v.host;
        refreshStandard();
        p = v.p;
        appVersion = readAppVersion(view.getContext());
    }

    private static String readAppVersion(android.content.Context context) {
        try {
            String name = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
            if (name != null && !name.isEmpty())
                return name.startsWith("v") ? name : "v" + name;
        } catch (Exception ignored) {
        }
        return "";
    }

    void refreshStandard() { standard = host.runtimeStandard(); }

    String subTitle(int sub) {
        switch (sub) {
            case SUB_BLUETOOTH:
                return "藍芽控制";
            case SUB_HOME:
                return "主畫面設定";
            case SUB_PERM:
                return "權限設定";
            case SUB_ABOUT:
                return "關於啟動器";
            case SUB_LAUNCHER:
                return "啟動器設定";
            default:
                return "設定";
        }
    }

    void drawSettings(Canvas c) {
        long elapsed = android.os.SystemClock.uptimeMillis() - host.state().subAnimStart;
        boolean animating =
                host.state().subAnimStart > 0
                        && elapsed < Effects.subPushMs
                        && host.state().subAnimFrom != host.state().settingsSub;
        if (animating) {
            float t = elapsed / (float) Effects.subPushMs;
            float eased = Effects.ease(1, t);
            boolean forward = host.state().settingsSub != SUB_NONE;
            float morph = forward ? eased : 1f - eased;
            int fromSub = host.state().subAnimFrom, toSub = host.state().settingsSub;
            // iOS 6 push: subpage slides in from the right,
            // parent page parallaxes left; reverse on back
            c.save();
            c.clipRect(0, 96, v.DW(), 508);
            c.save();
            c.translate(
                    forward
                            ? -eased * v.DW() * Effects.subParallax
                            : -(1f - eased) * v.DW() * Effects.subParallax,
                    0);
            drawSettingsContent(c, forward ? fromSub : toSub, false);
            c.restore();
            c.save();
            c.translate(forward ? (1f - eased) * v.DW() : eased * v.DW(), 0);
            drawSettingsContent(c, forward ? toSub : fromSub, false);
            c.restore();
            c.restore();
            v.topBarMorph(c, subTitle(forward ? toSub : fromSub), "設定", morph);
            v.postInvalidateOnAnimation();
        } else {
            if (host.state().settingsSub == SUB_NONE) {
                v.topBar(c, "設定");
                drawSettingsContent(c, SUB_NONE, true);
            } else {
                v.topBarMorph(c, subTitle(host.state().settingsSub), "設定", 1f);
                drawSettingsContent(c, host.state().settingsSub, true);
            }
        }
        v.bottomBar(c, 3);
    }

    void drawSettingsContent(Canvas c, int sub, boolean registerHits) {
        if (sub != SUB_NONE) {

            if (v.subBgBmp != null) {
                c.drawBitmap(v.subBgBmp, null, v.rect(0, 96, v.DW(), 508), v.bitmapPaint);
            }
        }
        switch (sub) {
            case SUB_BLUETOOTH:
                bluetoothRows[0].value = Strings.t("切換音源");
                bluetoothRows[4].value = Strings.t("補連／播放");
                drawGroupedList(c, bluetoothRows, TapAction.BLUETOOTH_SETTING, registerHits);
                break;
            case SUB_HOME:
                drawHomeSettingsList(c, registerHits);
                break;
            case SUB_PERM:
                drawPermissionPage(c, registerHits);
                break;
            case SUB_ABOUT:
                drawAboutPage(c, registerHits);
                break;
            case SUB_LAUNCHER:
                drawLauncherSettingsList(c, registerHits);
                break;
            default:
                drawSettingsTiles(c, registerHits);
                break;
        }
    }

    void drawTile(Canvas c, RectF box, String kind, String title, String sub, boolean chevron) {
        v.shadow(c, box, 18);
        v.grad3(box, Theme.TILE_0, Theme.TILE_1, Theme.TILE_2);
        v.rr(c, box, 18);
        v.gloss(c, box, 18, 60);
        v.stroke(c, box, 18, Color.argb(90, 190, 210, 232), 1);
        float cx = box.centerX();
        settingGlyph(c, kind, cx, box.top + 58);
        v.text(c, title, cx, box.top + 128, 22, true, Color.WHITE, Paint.Align.CENTER, true);
        if (chevron) {
            v.text(
                    c,
                    "›",
                    box.right - 22,
                    box.centerY() + 12,
                    36,
                    true,
                    Color.rgb(188, 208, 230),
                    Paint.Align.CENTER,
                    true);
        }
        if (sub != null) {
            v.text(
                    c,
                    sub,
                    cx,
                    box.top + 162,
                    17,
                    false,
                    Color.rgb(188, 208, 230),
                    Paint.Align.CENTER,
                    true);
        }
    }

    RectF tileBox(int i) {
        return v.layout.tileBox(i);
    }

    private static final String[][] items = {
        {"gear", "啟動器設定", "語言・主題・隱藏的應用程式"},
        {"sliders", "主畫面設定", "車圖・導航・時速・音樂"},
        {"bluetooth", "藍芽控制", "音源・自動啟用・CarPlay"},
        {"shield", "權限設定", "定位・藍芽・上層顯示"},
        {"gear", "系統設定", "Android 設定"},
        {"info", "關於啟動器", "版本資訊・開放原始碼"}
    };
    private static final boolean[] chevrons = {true, true, true, true, false, true};

    void drawSettingsTiles(Canvas c, boolean registerHits) {
        for (int i = 0; i < items.length; i++) {
            int slot = SettingRow.tileSlot(i, host.hasBluetoothAudio());
            if (slot < 0) continue;
            RectF box = tileBox(slot);
            drawTile(c, box, items[i][0], items[i][1], items[i][2], chevrons[i]);
            if (registerHits) v.hits.add(v.hit(box, TapAction.SETTING, i, null));
        }
    }

    final SettingRow[] launcherRows = {
        new SettingRow("開機自動開啟 CarPlay", KEY_BOOT_CARPLAY, false),
        new SettingRow("CarPlay", NAVIGATION),
        new SettingRow("隱藏的應用程式", NAVIGATION),
        new SettingRow("主題", NAVIGATION),
        new SettingRow("語言", NAVIGATION)
    };
    final SettingRow[] homeRows = {
        new SettingRow("主畫面車圖", NAVIGATION),
        new SettingRow("導航 App", NAVIGATION),
        new SettingRow("時速背景", KEY_SPEED_BG, true),
        new SettingRow("音樂控制器", KEY_MUSIC, true),
        new SettingRow("時速單位", ACTION)
    };
    private final SettingRow[] bluetoothRows = {
        new SettingRow("啟用藍芽音樂", ACTION),
        new SettingRow("手機連線後自動啟用", KEY_BT_AUTO, false),
        new SettingRow("螢幕喚醒後重新啟用", KEY_BT_WAKE, false),
        new SettingRow("保留 CarPlay 音源", KEY_BT_GUARD, true),
        new SettingRow("藍芽備用控制", NAVIGATION)
    };
    private final SettingRow[] permissionRows = {
        new SettingRow("定位", NAVIGATION), new SettingRow("藍芽", NAVIGATION),
        new SettingRow("上層顯示", NAVIGATION), new SettingRow("通知存取", NAVIGATION),
        new SettingRow("預設桌面", NAVIGATION)
    };
    private final SettingRow[] aboutRows = buildAboutRows();

    private static SettingRow[] buildAboutRows() {
        java.util.List<SettingRow> rows = new java.util.ArrayList<>();
        rows.add(new SettingRow("Launcher 名稱", VALUE));
        rows.add(new SettingRow("版本", VALUE));
        rows.add(new SettingRow("啟用模組", VALUE));
        rows.add(new SettingRow("版本日期", VALUE));
        rows.add(new SettingRow("Android 版本", VALUE));
        if (com.val.carlauncher.platform.CarPlayModule.load() != null) {
            rows.add(new SettingRow("CarPlay 模組", VALUE));
            rows.add(new SettingRow("授權", VALUE));
        }
        rows.add(new SettingRow("開放原始碼", NAVIGATION));
        return rows.toArray(new SettingRow[0]);
    }

    void drawLauncherSettingsList(Canvas c, boolean registerHits) {
        String pkg = host.selection(KEY_CARPLAY_PKG, "");
        launcherRows[1].value = (pkg == null || pkg.isEmpty())
                ? (com.val.carlauncher.platform.CarPlayModule.load() != null ? Strings.t("內建 CarPlay") : host.label(host.defaultCarplay(), Strings.t("Zlink（未找到）")))
                : host.label(pkg, pkg);
        launcherRows[2].value = host.hiddenLabel();
        launcherRows[3].value = Theme.NAME;
        launcherRows[4].value = Strings.name();
        drawGroupedList(c, launcherRows, TapAction.LAUNCHER_SETTING, registerHits);
    }

    void drawHomeSettingsList(Canvas c, boolean registerHits) {
        homeRows[0].value = host.hasCarPhoto() ? "自訂照片" : "Fiesta 實車照片";
        homeRows[1].value = v.navAppLabel();
        homeRows[4].value = host.option(MPH, false) ? "mph" : "km/h";
        drawGroupedList(c, homeRows, TapAction.HOME_SETTING, registerHits);
    }

    void drawPermissionPage(Canvas c, boolean registerHits) {
        for (int i = 1; i < permissionRows.length; i++)
            permissionRows[i].value = host.permission(i) ? "已允許" : "未允許";
        permissionRows[0].value = host.permission(0) ? "精確定位" : host.approximate() ? "概略定位" : "未允許";
        float end = drawGroupedList(c, permissionRows, TapAction.PERM_ROW, registerHits);
    }

    void drawAboutPage(Canvas c, boolean registerHits) {
        aboutRows[0].value = LAUNCHER_NAME;
        aboutRows[1].value = appVersion;
        aboutRows[2].value = standard;
        aboutRows[3].value = LAUNCHER_DATE;
        aboutRows[4].value = android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")";
        com.val.carlauncher.platform.CarPlayModule module =
                com.val.carlauncher.platform.CarPlayModule.load();
        if (module != null && aboutRows.length > 7) {
            aboutRows[5].value = module.engineLabel();
            aboutRows[6].value = module.licenseLabel();
        }
        aboutRows[aboutRows.length - 1].value = "www.google.com";
        float end = drawGroupedList(c, aboutRows, TapAction.ABOUT_ROW, registerHits);
        v.listRows = aboutRows.length + 1;
        c.save();
        c.clipRect(0, 96, v.layout.width, 508);
        RectF btn = v.rect(62, end + 16, v.layout.width - 62, end + 84);
        v.shadow(c, btn, 16);
        v.grad(btn, Theme.LIST_TOP, Theme.LIST_BOTTOM);
        v.rr(c, btn, 16);
        v.stroke(c, btn, 16, Theme.LIST_BORDER, 1);
        v.text(c, "重新初次設定", btn.centerX(), btn.centerY() + 9, 26, true,
                Theme.LIST_LABEL, Paint.Align.CENTER, false);
        if (registerHits && btn.top < 508 && btn.bottom > 96)
            v.hits.add(v.hit(v.rect(btn.left, Math.max(96, btn.top), btn.right,
                    Math.min(508, btn.bottom)), TapAction.ABOUT_ROW, aboutRows.length, null));
        c.restore();
    }

    private float drawGroupedList(
            Canvas c, SettingRow[] rows, TapAction action, boolean registerHits) {
        v.listRows = rows.length;
        c.save();
        c.clipRect(0, 96, v.layout.width, 508);
        RectF group = v.layout.listBox(rows.length);
        group.offset(0, v.listScroll);
        float left = group.left, right = group.right, pad = SettingRow.RIGHT_PAD;
        v.shadow(c, group, 16);
        p.setAlpha(255);
        v.grad(group, Theme.LIST_TOP, Theme.LIST_BOTTOM);
        v.rr(c, group, 16);
        long now = android.os.SystemClock.uptimeMillis();
        for (int i = 0; i < rows.length; i++) {
            SettingRow row = rows[i];
            float cy = SettingRow.center(group.top, i);
            float top = cy - SettingRow.HEIGHT / 2;
            RectF bounds = v.rect(left, top, right, top + SettingRow.HEIGHT);
            if (registerHits && row.type != VALUE) {
                if (bounds.bottom > 96 && bounds.top < 508)
                    v.hits.add(v.hit(v.rect(left, Math.max(96, top), right,
                            Math.min(508, top + SettingRow.HEIGHT)), action, i, null));
                if (v.press.matches(action, i)) {
                    v.fill(Theme.LIST_PRESSED);
                    v.rr(c, v.rect(left + 3, top + 2, right - 3, bounds.bottom - 2), 12);
                }
            }
            if (i > 0) {
                v.fill(Theme.LIST_SEPARATOR);
                p.setStrokeWidth(1);
                c.drawLine(left + 24, top, right - 24, top, p);
            }
            boolean arrow = row.type == NAVIGATION;
            float valueRight = right - (arrow ? 58 : pad);
            float titleX = left + pad;
            float titleLimit =
                    row.type == SWITCH
                            ? right - pad - 2 * SettingRow.TRACK_HALF - titleX - 18
                            : group.width() * .43f;
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextSize(23);
            String title = v.fit(Strings.t(row.title), titleLimit);
            float valueLeft = titleX + p.measureText(title) + 22;
            v.text(c, title, titleX, cy + 8, 23, true, Theme.LIST_LABEL, Paint.Align.LEFT, false);
            if (row.type == SWITCH) {
                row.observe(
                        host.option(row.key, row.defaultOn),
                        now,
                        Effects.switchMs,
                        Effects.curves[4]);
                drawToggle(
                        c, SettingRow.trackCenter(right), cy, row.position(now, Effects.curves[4]));
                if (row.running(now)) v.postInvalidateOnAnimation();
            } else if (row.value != null) {
                boolean status = rows == permissionRows;
                float available = valueRight - valueLeft - (status ? 42 : 0);
                p.setTypeface(android.graphics.Typeface.DEFAULT);
                p.setTextSize(22);
                String display =
                        status || (rows == homeRows && i == 0) ? Strings.t(row.value) : row.value;
                float size = p.measureText(display) > available ? 20 : 22;
                p.setTextSize(size);
                String value = v.fit(display, available);
                if (status)
                    v.drawStatusMark(
                            c, valueRight - p.measureText(value) - 26, cy, host.permission(i));
                v.rawText(
                        c,
                        value,
                        valueRight,
                        cy + 8,
                        size,
                        false,
                        Theme.LIST_VALUE,
                        Paint.Align.RIGHT,
                        false);
            }
            if (arrow)
                v.text(
                        c,
                        "›",
                        right - 30,
                        cy + 12,
                        34,
                        true,
                        Theme.LIST_CHEVRON,
                        Paint.Align.CENTER,
                        false);
        }
        v.stroke(c, group, 16, Theme.LIST_BORDER, 1);
        c.restore();
        return group.bottom;
    }

    private android.graphics.Bitmap switchOn, switchOff;

    private android.graphics.Bitmap loadAsset(String name) {
        try (java.io.InputStream in = v.getContext().getAssets().open(name)) {
            return android.graphics.BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        }
    }

    private void drawToggle(Canvas c, float cx, float cy, float t) {
        if (switchOn == null) switchOn = loadAsset("switch_on.png");
        if (switchOff == null) switchOff = loadAsset("switch_off.png");
        float half = SettingRow.TRACK_HALF;
        RectF track = v.rect(cx - half, cy - 17, cx + half, cy + 17);
        p.setShader(null);
        if (switchOff != null) {
            p.setAlpha((int) (255 * (1 - t)));
            c.drawBitmap(switchOff, null, track, p);
        }
        if (switchOn != null) {
            p.setAlpha((int) (255 * t));
            c.drawBitmap(switchOn, null, track, p);
        }
        p.setAlpha(255);
    }

    void settingGlyph(Canvas c, String kind, float cx, float cy) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Color.WHITE);
        switch (kind) {
            case "bluetooth":
                p.setStrokeWidth(5);
                c.drawLine(cx - 19, cy - 17, cx + 18, cy + 15, p);
                c.drawLine(cx + 18, cy + 15, cx, cy + 31, p);
                c.drawLine(cx, cy + 31, cx, cy - 31, p);
                c.drawLine(cx, cy - 31, cx + 18, cy - 15, p);
                c.drawLine(cx + 18, cy - 15, cx - 19, cy + 17, p);
                break;
            case "power":
                p.setStrokeWidth(5);
                c.drawArc(v.rect(cx - 24, cy - 20, cx + 24, cy + 28), -60, 300, false, p);
                p.setStrokeWidth(6);
                c.drawLine(cx, cy - 30, cx, cy - 2, p);
                break;
            case "speed":
                p.setStrokeWidth(5);
                c.drawArc(v.rect(cx - 32, cy - 26, cx + 32, cy + 38), 180, 180, false, p);
                p.setStrokeWidth(4);
                for (int a : new int[] {180, 225, 270, 315, 360}) {
                    double rad = Math.toRadians(a);
                    c.drawLine(
                            cx + 26 * (float) Math.cos(rad),
                            cy + 6 + 26 * (float) Math.sin(rad),
                            cx + 32 * (float) Math.cos(rad),
                            cy + 6 + 32 * (float) Math.sin(rad),
                            p);
                }
                p.setColor(Color.rgb(140, 225, 255));
                p.setStrokeWidth(5);
                c.drawLine(cx, cy + 6, cx + 18, cy - 14, p);
                v.fill(Color.WHITE);
                c.drawCircle(cx, cy + 6, 5, p);
                break;
            case "carplay":
                p.setStrokeWidth(5);
                c.drawRoundRect(v.rect(cx - 34, cy - 24, cx + 34, cy + 24), 10, 10, p);
                v.fill(Color.WHITE);
                Path tri = v.pathBuffer();
                tri.moveTo(cx - 9, cy - 13);
                tri.lineTo(cx - 9, cy + 13);
                tri.lineTo(cx + 15, cy);
                tri.close();
                c.drawPath(tri, p);
                break;
            case "nav":
                p.setStrokeWidth(5);
                c.drawCircle(cx, cy, 27, p);
                v.fill(Color.WHITE);
                Path arrow = new Path();
                arrow.moveTo(cx, cy - 19);
                arrow.lineTo(cx + 9, cy + 12);
                arrow.lineTo(cx, cy + 5);
                arrow.lineTo(cx - 9, cy + 12);
                arrow.close();
                c.drawPath(arrow, p);
                break;
            case "car":
                {
                    p.setStrokeWidth(5);
                    Path body = new Path();
                    body.moveTo(cx - 36, cy + 16);
                    body.lineTo(cx - 30, cy - 2);
                    body.lineTo(cx - 14, cy - 6);
                    body.lineTo(cx - 4, cy - 20);
                    body.lineTo(cx + 18, cy - 20);
                    body.lineTo(cx + 30, cy - 4);
                    body.lineTo(cx + 38, cy + 2);
                    body.lineTo(cx + 38, cy + 16);
                    c.drawPath(body, p);
                    c.drawLine(cx - 36, cy + 16, cx - 26, cy + 16, p);
                    c.drawLine(cx + 26, cy + 16, cx + 38, cy + 16, p);
                    c.drawCircle(cx - 19, cy + 16, 8, p);
                    c.drawCircle(cx + 19, cy + 16, 8, p);
                    break;
                }
            case "hidden":
                p.setStrokeWidth(4);
                for (float dx : new float[] {-24, 4}) {
                    for (float dy : new float[] {-24, 4}) {
                        c.drawRoundRect(
                                v.rect(cx + dx, cy + dy, cx + dx + 20, cy + dy + 20), 5, 5, p);
                    }
                }
                p.setColor(Color.rgb(140, 225, 255));
                p.setStrokeWidth(5);
                c.drawLine(cx - 30, cy + 30, cx + 30, cy - 30, p);
                break;
            case "home":
                p.setStrokeWidth(5);
                Path roof = new Path();
                roof.moveTo(cx - 30, cy - 2);
                roof.lineTo(cx, cy - 30);
                roof.lineTo(cx + 30, cy - 2);
                c.drawPath(roof, p);
                c.drawRect(cx - 20, cy - 4, cx + 20, cy + 26, p);
                break;
            case "sliders":
                p.setStrokeWidth(5);
                float[] knobX = {-12, 14, -4};
                for (int j = 0; j < 3; j++) {
                    float yy = cy - 18 + j * 18;
                    c.drawLine(cx - 34, yy, cx + 34, yy, p);
                    v.fill(Color.rgb(245, 248, 252));
                    c.drawCircle(cx + knobX[j], yy, 9, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(2);
                    p.setColor(Color.rgb(120, 135, 155));
                    c.drawCircle(cx + knobX[j], yy, 9, p);
                    p.setStrokeWidth(5);
                    p.setColor(Color.WHITE);
                }
                break;
            case "shield":
                {
                    p.setStrokeWidth(5);
                    Path shield = new Path();
                    shield.moveTo(cx, cy - 32);
                    shield.lineTo(cx + 26, cy - 22);
                    shield.lineTo(cx + 26, cy + 4);
                    shield.lineTo(cx, cy + 30);
                    shield.lineTo(cx - 26, cy + 4);
                    shield.lineTo(cx - 26, cy - 22);
                    shield.close();
                    c.drawPath(shield, p);
                    p.setColor(Color.rgb(140, 225, 255));
                    p.setStrokeWidth(6);
                    Path check = new Path();
                    check.moveTo(cx - 11, cy - 2);
                    check.lineTo(cx - 3, cy + 7);
                    check.lineTo(cx + 13, cy - 14);
                    c.drawPath(check, p);
                    break;
                }
            case "theme":
                {
                    p.setStrokeWidth(5);
                    c.drawCircle(cx, cy, 28, p);
                    v.fill(Color.WHITE);
                    c.drawCircle(cx - 13, cy - 10, 7, p);
                    v.fill(Color.WHITE);
                    c.drawCircle(cx + 12, cy - 12, 7, p);
                    v.fill(Color.WHITE);
                    c.drawCircle(cx - 2, cy + 13, 7, p);
                    v.fill(Color.WHITE);
                    c.drawCircle(cx + 16, cy + 8, 6, p);
                    break;
                }
            case "info":
                p.setStrokeWidth(5);
                c.drawCircle(cx, cy, 27, p);
                v.fill(Color.rgb(140, 225, 255));
                c.drawCircle(cx, cy - 12, 4, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(7);
                p.setColor(Color.WHITE);
                c.drawLine(cx, cy - 2, cx, cy + 18, p);
                break;
            case "music":
                {
                    float nx = cx - 4, ny = cy - 24;
                    p.setStrokeWidth(6);
                    c.drawLine(nx, ny, nx, ny + 36, p);
                    c.drawLine(nx, ny, nx + 24, ny + 8, p);
                    c.drawLine(nx + 24, ny + 8, nx + 24, ny + 44, p);
                    v.fill(Color.WHITE);
                    c.drawOval(v.rect(nx - 17, ny + 32, nx + 3, ny + 48), p);
                    c.drawOval(v.rect(nx + 7, ny + 40, nx + 27, ny + 56), p);
                    break;
                }
            case "gear":
                p.setStrokeWidth(7);
                for (int a = 0; a < 360; a += 45) {
                    double rad = Math.toRadians(a);
                    c.drawLine(
                            cx + 18 * (float) Math.cos(rad),
                            cy + 18 * (float) Math.sin(rad),
                            cx + 29 * (float) Math.cos(rad),
                            cy + 29 * (float) Math.sin(rad),
                            p);
                }
                p.setStrokeWidth(5);
                c.drawCircle(cx, cy, 19, p);
                c.drawCircle(cx, cy, 7, p);
                break;
        }
        p.setStyle(Paint.Style.FILL);
    }

    // ----- touch -----

}
