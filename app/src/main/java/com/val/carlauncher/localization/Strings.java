package com.val.carlauncher.localization;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Only UI labels are translated. Unknown persisted codes use Traditional Chinese. */
public final class Strings {
    public static final String[] CODES = {"zh-TW", "zh-CN"};
    public static final String[] NAMES = {"繁體中文", "简体中文"};
    private static int selected;
    private static final Map<String, String> TABLE = new HashMap<>();

    public static void set(String code) {
        selected = CODES[1].equals(code) ? 1 : 0;
    }

    public static int index() {
        return selected;
    }

    public static String code() {
        return CODES[selected];
    }

    public static String name() {
        return NAMES[selected];
    }

    public static Locale locale() {
        return selected == 1 ? Locale.SIMPLIFIED_CHINESE : Locale.TAIWAN;
    }

    public static String datePattern() {
        return "yyyy年M月d日";
    }

    public static String t(String s) {
        return selected == 0 || s == null ? s : TABLE.getOrDefault(s, s);
    }

    static {
        TABLE.put("內建 CarPlay", "内建 CarPlay");
        TABLE.put("連線方式", "连接方式");
        TABLE.put("手動熱點", "手动热点");
        TABLE.put("現有 Wi-Fi", "现有 Wi-Fi");
        TABLE.put("選擇手機", "选择手机");
        TABLE.put("認證方式", "认证方式");
        TABLE.put("自動選擇", "自动选择");
        TABLE.put("設定 Wi-Fi", "设置 Wi-Fi");
        TABLE.put("狀態", "状态");
        TABLE.put("藍芽", "蓝牙");
        TABLE.put("開啟", "开启");
        TABLE.put("關閉", "关闭");
        TABLE.put("已配對裝置", "已配对设备");
        TABLE.put("可用裝置", "可用设备");
        TABLE.put("搜索裝置", "搜索设备");
        TABLE.put("搜索中…", "搜索中…");
        TABLE.put("配對", "配对");
        TABLE.put("Wi-Fi 名稱", "Wi-Fi 名称");
        TABLE.put("預設密碼", "默认密码");
        TABLE.put("CarPlay模組由DiPlay提供", "CarPlay模块由DiPlay提供");
        TABLE.put("連線", "连接");
        TABLE.put("中斷連線", "断开连接");
        TABLE.put("儲存", "保存");
        TABLE.put("名稱 (SSID)", "名称 (SSID)");
        TABLE.put("密碼（開放網路請留空）", "密码（开放网络请留空）");
        TABLE.put("參數", "参数");
        TABLE.put("藍芽控制", "蓝牙控制");
        TABLE.put("音源・自動啟用・CarPlay", "音源・自动启用・CarPlay");
        TABLE.put("啟用模組", "启用模块");
        TABLE.put("CarPlay 模組", "CarPlay 模块");
        TABLE.put("授權", "授权");
        TABLE.put("啟用藍芽音樂", "启用蓝牙音乐");
        TABLE.put("手機連線後自動啟用", "手机连接后自动启用");
        TABLE.put("螢幕喚醒後重新啟用", "屏幕唤醒后重新启用");
        TABLE.put("保留 CarPlay 音源", "保留 CarPlay 音源");
        TABLE.put("藍芽備用控制", "蓝牙备用控制");
        TABLE.put("切換音源", "切换音源");
        TABLE.put("補連／播放", "补连／播放");
        TABLE.put("CarPlay 狀態不明時只允許手動切換", "CarPlay 状态未知时仅允许手动切换");
        TABLE.put("XT 補連目前手機", "XT 补连当前手机");
        TABLE.put("DoFun 播放／暫停", "DoFun 播放／暂停");
        TABLE.put("ZLink 或通話使用中，已保留原音源", "ZLink 或通话使用中，已保留原音源");
        TABLE.put("已送出播放／暫停廣播，需原廠藍芽頁常駐", "已发送播放／暂停广播，需要原厂蓝牙页面常驻");
        TABLE.put("無法送出播放指令", "无法发送播放指令");
        TABLE.put("已請求補連，請確認手機音訊狀態", "已请求补连，请确认手机音频状态");
        TABLE.put("XT 服務未就緒或不支援", "XT 服务未就绪或不支持");
        TABLE.put("音源請求失敗", "音源请求失败");
        TABLE.put("已請求藍芽音源，請確認聲音", "已请求蓝牙音源，请确认声音");
        TABLE.put("車機音源介面無法使用，請試備用控制", "车机音源接口不可用，请试备用控制");
        TABLE.put("取消", "取消");
        TABLE.put("設定", "设置");
        TABLE.put("開機自動開啟 CarPlay", "开机自动开启 CarPlay");
        TABLE.put("主畫面", "主屏幕");
        TABLE.put("應用程式", "应用程序");
        TABLE.put("Google 導航", "Google 导航");
        TABLE.put("預設桌面", "默认桌面");
        TABLE.put("主畫面設定", "主屏幕设置");
        TABLE.put("權限設定", "权限设置");
        TABLE.put("關於啟動器", "关于启动器");
        TABLE.put("啟動器設定", "启动器设置");
        TABLE.put("主題", "主题");
        TABLE.put("主畫面車圖", "主屏幕车图");
        TABLE.put("導航 App", "导航 App");
        TABLE.put("定位", "定位");
        TABLE.put("藍芽", "蓝牙");
        TABLE.put("上層顯示", "上层显示");
        TABLE.put("通知存取", "通知访问");
        TABLE.put("已允許", "已允许");
        TABLE.put("未允許", "未允许");
        TABLE.put(" 個", " 个");
        TABLE.put("無法開啟 Google 導航", "无法打开 Google 导航");
        TABLE.put("請在系統設定中允許通知存取", "请在系统设置中允许通知访问");
        TABLE.put("選擇 CarPlay 來源", "选择 CarPlay 来源");
        TABLE.put("設定為預設桌面", "设为默认桌面");
        TABLE.put("已是預設桌面，或系統不支援此設定", "已是默认桌面，或系统不支持此设置");
        TABLE.put("選擇導航 App", "选择导航 App");
        TABLE.put("Launcher 喚醒", "Launcher 唤醒");
        TABLE.put("轉開鑰匙時自動回到主畫面", "转开钥匙时自动回到主屏幕");
        TABLE.put("車機未提供分窗，請使用全螢幕開啟", "车机未提供分窗，请使用全屏打开");
        TABLE.put("導航視窗超出面板，請使用全螢幕開啟", "导航窗口超出面板，请使用全屏打开");
        TABLE.put("搜尋目的地", "搜索目的地");
        TABLE.put("即時導航與定位直接顯示在此區域", "实时导航与定位直接显示在此区域");
        TABLE.put("Google Map 介面嵌入左側，可直接觸控互動，", "Google Map 界面嵌入左侧，可直接触控互动，");
        TABLE.put("類似原廠一屏三顯。若視窗未出現，", "类似原厂一屏三显。若窗口未出现，");
        TABLE.put("點下方按鈕重新開啟導航視窗。", "点下方按钮重新打开导航窗口。");
        TABLE.put("開啟導航視窗", "打开导航窗口");
        TABLE.put("全螢幕開啟", "全屏打开");
        TABLE.put("時速", "时速");
        TABLE.put("車輛", "车辆");
        TABLE.put("音樂", "音乐");
        TABLE.put("未播放", "未播放");
        TABLE.put("允許通知存取可顯示歌名", "允许通知访问可显示歌名");
        TABLE.put("北", "北");
        TABLE.put("東北", "东北");
        TABLE.put("東", "东");
        TABLE.put("東南", "东南");
        TABLE.put("南", "南");
        TABLE.put("西南", "西南");
        TABLE.put("西", "西");
        TABLE.put("西北", "西北");
        TABLE.put("CarPlay・隱藏的應用程式", "CarPlay・隐藏的应用程序");
        TABLE.put("車圖・導航・時速・音樂", "车图・导航・时速・音乐");
        TABLE.put("定位・藍芽・上層顯示", "定位・蓝牙・上层显示");
        TABLE.put("設定為預設", "设为默认");
        TABLE.put("系統設定", "系统设置");
        TABLE.put("Android 設定", "Android 设置");
        TABLE.put("版本資訊・開放原始碼", "版本信息・开放源代码");
        TABLE.put("隱藏的應用程式", "隐藏的应用程序");
        TABLE.put("時速背景", "时速背景");
        TABLE.put("音樂控制器", "音乐控制器");
        TABLE.put("時速單位", "时速单位");
        TABLE.put("Launcher 名稱", "Launcher 名称");
        TABLE.put("版本", "版本");
        TABLE.put("版本日期", "版本日期");
        TABLE.put("開放原始碼", "开放源代码");
        TABLE.put("重新初次設定", "重新初次设置");
        TABLE.put("你確定要進行初次設定嗎？", "你确定要进行初次设置吗？");
        TABLE.put("Zlink（未找到）", "Zlink（未找到）");
        TABLE.put("自訂照片", "自定义照片");
        TABLE.put("Fiesta 實車照片", "Fiesta 实车照片");
        TABLE.put("精確定位", "精确位置");
        TABLE.put("概略定位", "大致位置");
        TABLE.put("點選任一權限即可重新申請", "点选任一权限即可重新申请");
        TABLE.put("找不到應用程式", "找不到应用程序");
        TABLE.put("2026年12月31日", "2026年12月30日");
        TABLE.put("轉開鑰匙自動回到主畫面", "转开钥匙自动回到主屏幕");
        TABLE.put("車機喚醒後可能顯示原廠桌面。允許「顯示在其他", "车机唤醒后可能显示原厂桌面。允许「显示在其他");
        TABLE.put("應用程式上層」有助於本 Launcher 在轉開鑰匙時自動", "应用程序上层」有助于本 Launcher 在转开钥匙时自动");
        TABLE.put("回到前景，實際行為依車機韌體而定。", "回到前台，实际行为依车机固件而定。");
        TABLE.put("前往允許", "前往允许");
        TABLE.put("稍後", "稍后");
        TABLE.put("0 個", "0 个");
        TABLE.put("無法開啟 ", "无法打开 ");
        TABLE.put("找不到 CarPlay App，請在設定中選擇", "找不到 CarPlay App，请在设置中选择");
        TABLE.put("找不到導航 App，請在設定中選擇", "找不到导航 App，请在设置中选择");
        TABLE.put("此車機不支援視窗模式，請用「全螢幕開啟」", "此车机不支持窗口模式，请用「全屏打开」");
        TABLE.put("輸入目的地（地址或地點名稱）", "输入目的地（地址或地点名称）");
        TABLE.put("開始導航", "开始导航");
        TABLE.put("車圖已更新", "车图已更新");
        TABLE.put("讀取圖片失敗", "读取图片失败");
        TABLE.put("定位權限已允許", "定位权限已允许");
        TABLE.put("藍芽權限已允許", "蓝牙权限已允许");
        TABLE.put("上層顯示已允許", "上层显示已允许");
        TABLE.put("通知存取已允許", "通知访问已允许");
        TABLE.put("權限已全部允許", "权限已全部允许");
        TABLE.put("應用程式清單尚未就緒", "应用程序列表尚未就绪");
        TABLE.put("已設定為 ", "已设为 ");
        TABLE.put("目前沒有隱藏的應用程式", "目前没有隐藏的应用程序");
        TABLE.put("點按恢復顯示", "点按恢复显示");
        TABLE.put("允許顯示在其他應用程式上層（開機自動回到主畫面）", "允许显示在其他应用程序上层（开机自动回到主屏幕）");
        TABLE.put("更換車圖照片", "更换车图照片");
        TABLE.put("車圖放大", "车图放大");
        TABLE.put("車圖縮小", "车图缩小");
        TABLE.put("恢復預設車圖", "恢复默认车图");
        TABLE.put("無法開啟圖片選擇器", "无法打开图片选择器");
        TABLE.put("隱藏此應用程式", "隐藏此应用程序");
        TABLE.put("App 資訊", "App 信息");
        TABLE.put("解除安裝", "卸载");
        TABLE.put("歡迎使用", "欢迎使用");
        TABLE.put("選擇主題", "选择主题");
        TABLE.put("權限", "权限");
        TABLE.put("導航與 CarPlay", "导航与 CarPlay");
        TABLE.put("完成", "完成");
        TABLE.put("‹ 上一步", "‹ 上一步");
        TABLE.put("跳過", "跳过");
        TABLE.put("開始設定", "开始设置");
        TABLE.put("進入主畫面", "进入主屏幕");
        TABLE.put("下一步", "下一步");
        TABLE.put("為你的車機打造的導航優先啟動器", "为你的车机打造的导航优先启动器");
        TABLE.put("點選申請", "点选申请");
        TABLE.put("點選任一權限即可申請，之後也能在設定中調整", "点选任一权限即可申请，之后也能在设置中调整");
        TABLE.put("已是預設桌面", "已是默认桌面");
        TABLE.put("將 ValPyenCarLauncher 設為預設桌面", "将 ValPyenCarLauncher 设为默认桌面");
        TABLE.put("轉開鑰匙與待機喚醒後會直接回到主畫面", "转开钥匙与待机唤醒后会直接回到主屏幕");
        TABLE.put("設定完成", "设置完成");
        TABLE.put("之後隨時可以在「設定」中調整主題、權限與 App", "之后随时可以在「设置」中调整主题、权限与 App");
        TABLE.put("語言", "语言");
        // Keep each language name in its native script.
        TABLE.put("返回", "返回");
        TABLE.put("謝謝", "谢谢");
        TABLE.put("開始使用", "开始使用");
        TABLE.put("你的車機已設定完成。", "你的车机已设置完成。");
        TABLE.put("準備開始使用 ValPyenCarLauncher。", "准备开始使用 ValPyenCarLauncher。");
        TABLE.put("選擇你喜歡的主題，之後可在設定中變更。", "选择你喜欢的主题，之后可在设置中变更。");
        TABLE.put("請確保所有權限均已允許，以確保Launcher執行正常", "请确保所有权限均已允许，以确保Launcher执行正常");
        TABLE.put("開機與轉鑰匙後直接進入你的主畫面。", "开机与转钥匙后直接进入你的主屏幕。");
        TABLE.put("選擇導航 App 與 CarPlay 來源。", "选择导航 App 与 CarPlay 来源。");
        TABLE.put("語言・主題・隱藏的應用程式", "语言・主题・隐藏的应用程序");
    }
}
