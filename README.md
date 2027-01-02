# Vauncher v0.0.5

## 公開原始碼

此版本保留五個模組。建置需求及操作方式見 [README-CPTEST.md](README-CPTEST.md)。

- 測試版可執行 `./gradlew :app:assembleDebug`。Windows PowerShell 可使用下方指令。
- `:app:assembleRelease` 預設產生未簽署 APK。要簽署，請在本機設定 `ANDROID_KEYSTORE_PATH`（絕對路徑）、`ANDROID_KEY_ALIAS`、`ANDROID_KEYSTORE_PASSWORD` 及 `ANDROID_KEY_PASSWORD`。四項都提供才會啟用正式簽署。
- 本專案不附離線認證素材。未提供有效素材時，LOCAL 認證無法使用。請勿公開含私人認證素材的 APK 或建置快取。
- 手動熱點密碼在首次讀取時隨機產生。請在 CarPlay 頁面查看，並自行設定對應的系統熱點。

```powershell
java -classpath ".\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:assembleDebug
```

CPTEST 的 Gradle 建置及車機操作請看 README-CPTEST.md。Launcher 程式、資源與素材只維護 app/src/main 這一份。根目錄 AndroidManifest.xml 專供舊版獨立 Shell 建置使用，與 Gradle 的合併清單不同。下方舊版腳本不包含 DiPlay。

## v0.0.4 設定

設定採四欄兩列。通用功能不依賴 TS18 服務。偵測到 TS18 系列、原廠藍芽套件已啟用、TWUtil 方法可見且 XT 綁定請求獲接受時，顯示「藍芽控制」。五個設定鍵維持原值。其餘機種自動補位。綁定請求獲接受不保證硬體已切換音源。

「關於啟動器 → 啟用模組」依據 ro.tw.version 或 ro.fota.version、已註冊的專屬模組、Android 回報的顯示解析度及模組階段產生。階段隨模組發布，不隨手機連線改變。單模組顯示 Beta 或 Release，多模組依註冊順序顯示代號及各階段數量。未識別車機顯示 Generic，沒有模組顯示 None 與 NA。若看到 TS18ser-None，表示辨識成功但沒有載入專屬模組。修改韌體或重新啟用原廠服務後可重啟 Launcher 再偵測。

- 當前正式支援的模組代號只有 BT，階段為 Release。通用定位、媒體與喚醒邏輯不計入專屬模組。
- platform/RuntimeProfile 集中處理識別碼與格式，PlatformManager 管理選配模組，AudioModule 定義通用介面，platform/ts18 封裝廠商端實作。
- 一般建置包含 TS18。使用 `INCLUDE_TS18=0 bash build.sh unsigned` 可以不編入該實作，也可移走 app/src/main/java/com/val/carlauncher/platform/ts18 目錄。正式簽章仍使用原有 release 流程。
- `bash build-bt-test.sh` 產生獨立測試版 ValPyen Platform 0.0.4。每次使用不同的臨時簽章。

## 地圖小視窗定位修正

LauncherView 取螢幕原點，Layout.navScreenBounds 將與主頁共用的 navBox 換算為螢幕像素。NavigationPlacement 對容器與地圖分別指定邊界，讓兩者保持置中，並錯開自由視窗的角點。以全螢幕 1024×600、原點 (0, 0) 為例，左側面板為 (14, 108) 至 (704, 496)，首次要求的地圖範圍為 (19, 113) 至 (699, 491)，右下邊界不含在內。

NavHostActivity 在啟動外部地圖前讀取容器位置。若越界，只重建一次空容器並改用第二組邊界。第二次仍越界就停止自動開窗，保留「全螢幕開啟」。這項檢查無法控制外部 App 自行另開工作或韌體後續移動視窗。

停車驗收時，檢查首次進入主頁、應用程式切回主頁、待機喚醒與搜尋目的地。地圖應留在左側，時速、音樂和底部按鈕應完整可見。可用 `adb logcat -s NavHost:I` 讀取 panel、requested、actual 與 map。actual 是開啟地圖前的容器位置，map 是要求值。可搭配 `adb shell dumpsys activity activities` 對照地圖工作最後的位置。

## 模組架構

以 Java 套件劃分功能，在同一個 Android 應用程式內建置。原始碼根目錄為 app/src/main/java/com/val/carlauncher。每次執行 build.sh 都會檢查模組依賴。

| 套件 | 職責與主要入口 |
| --- | --- |
| 根套件 | MainActivity 轉送生命週期，LauncherSession 建立與釋放物件，LauncherActions 轉送操作，Dashboard 提供畫面資料。LauncherApplication 負責註冊系統入口。 |
| core | LauncherController 統一處理分頁、設定子頁及卡片變更。LauncherState 是唯讀快照，這一層可直接在 JVM 測試。 |
| ui | LauncherView、各頁繪製器、手勢及主題。經 ScreenData 讀取資料，透過 InputActions 送出 TapAction 和滑動事件。 |
| navigation | NavigationGate 判斷自動開窗時機，NavigationController 管理延遲工作。NavigationWindow 由根套件的 NavHostActivity 實作轉接。 |
| startup | WakeGate 和 StartupCoordinator 處理冷開機、待機喚醒與 CarPlay 排程。 |
| apps | AppCatalog 載入圖示，AppRepository 管理清單快照及隱藏項目，AppLauncher 啟動其他程式。 |
| vehicle、bluetooth、media | DriveMonitor 管理 GPS 訂閱與過期時間，VehicleImageManager 管理車圖。BluetoothMonitor 與 MediaFeed 分別提供連線及媒體狀態。 |
| setup、settings、permissions | 初始設定、一般設定及共用權限管理。兩套設定畫面以介面回報操作。 |
| preferences、localization、images | 集中管理偏好設定鍵值、中文對照及圖片解碼。 |

新增功能時，先在所屬套件定義入口。畫面僅接收顯示所需的值，跨功能操作由根套件協調。離開主頁時，LauncherActions 會通知導航控制器取消待執行的開窗工作，關閉目前持有的導航工作。延遲執行時會再確認分頁與焦點。

tests/architecture/ArchitectureCheck.java 使用 JDK 編譯器解析符號，依 ALLOWED 清單檢查跨套件引用。內部類別歸入各自的頂層原始檔，排除產生的 R 類別。若發現循環、功能套件反向引用入口、未列入允許清單的跨套件依賴，或 core 直接引用 Android 類別，建置會停止並列印相關類別。此檢查涵蓋靜態引用，無法驗證反射呼叫和車機韌體行為。

## 既有功能

- 首次設定及啟動器設定僅列繁體中文、简体中文。舊版英文代碼或無效值會改存繁中。保留產品名稱、歌名、App 名稱、單位與非英文的多國問候動畫。
- 語言列的繪製與觸控共用列表長度。首次設定可在權限頁中斷後恢復。完成前停用自動導航、開機 CarPlay 與喚醒排程。完成後依序播放結束動畫與主畫面進場動畫，並載入選取的主題。
- 小幅移動時保留原點擊目標，超過 24 個設計單位才拖動。重繪或 App 清單更新後重新核對目標。第二指觸碰會取消操作。
- 從 CarPlay 返回主頁後可重新要求分窗。導航工作失敗、關閉或遇到過期回呼時，分別核對目前持有者與要求編號。
- 快取常用漸層、分離陰影畫筆、預先計算問候文字座標。變動套件單獨清除圖示快取。窄畫面的導航面板可縮小，為右側控制區保留空間。
- 音樂控制優先送到顯示中的工作階段，無可用控制器或不支援指定按鍵時沿用系統媒體鍵。
- 只編譯 app/src/main/java/com/val/carlauncher 、modules/carplay-api/src/main/java 與產生的資源類別。保留上傳版本的套件名稱，無法直接覆蓋 com.val.ts18launcher。請勿將舊原始碼目錄合併回本專案。

## 設定頁

- 保留第一層磁磚及第二層群組列表。開機開啟 CarPlay、時速背景及音樂控制器都能輕點整列切換。時速單位直接切換 km/h 和 mph，移除指向下一頁的箭頭。
- 五列版面在 1024×600 畫面由 Y=112 延伸到 492，列高 76，與標題及 Dock 各隔 16。四列頁仍由 Y=128 開始。開關、分隔線、按下回饋、文字及觸控使用同一套座標。
- 開關滑塊行程 48，預設動畫為 180 ms，參數位於 app/src/main/assets/effects.json 的 switchToggle。支援動畫反向，拖離項目、移動超過 24 個設計單位或多指觸控會取消此次點選。
- 右側值按實際字寬截斷，列表、箭頭、選取底色及開關細節可從兩套 theme.json 設定。外部舊主題未指定的新色彩會使用預設值。
- 保留 App 套件名稱與偏好設定。原始碼 ZIP 不包含 APK、SDK 或簽署金鑰。實機更新請使用與已裝版本相同的簽署金鑰。

## 建置

舊版 Shell 工具使用 Bash 4+、JDK 17 或 21、zip、Android SDK Platform 33 以上與 Build Tools 35 或 37。

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
bash test.sh
bash build.sh
```

預設產生 dist/ValPyen-unsigned.apk。未簽署檔不能直接安裝。自訂工具位置可設定 BUILD_TOOLS 指向 Build Tools 目錄、ANDROID_JAR 指向對應 android.jar。沿用原本 ../toolchain 目錄時也能自動尋找工具。

## 使用原金鑰覆蓋更新

簽署金鑰請放在專案外。將下方範例別名換成自己的金鑰別名，密碼由 apksigner 互動詢問。

```bash
export LAUNCHER_KEYSTORE="$HOME/keys/release.keystore"
export LAUNCHER_ALIAS="your-key-alias"
bash build.sh release
```

完成後會驗證簽章並輸出 dist/ValPyen-CarLauncher.apk。不同 alias 可設定 LAUNCHER_ALIAS。自動建置可經安全的秘密管理工具提供 LAUNCHER_KS_PASS 與 LAUNCHER_KEY_PASS。勿把金鑰、密碼或帶有密碼的腳本加入版本庫。簽章不符時請先比對舊 APK 的簽章，避免為測試而移除現有預設桌面。

## 系統行為

- 一般熄屏滿 3 秒才處理喚醒。若熄屏中斷尚未完成的檢查，下次亮屏會重排檢查，即使間隔不足 3 秒。主螢幕狀態與 SCREEN_ON 互為備援，重複亮屏事件在 10 秒內合併。亮屏後於 0.8、2、4、7 秒檢查，桌面短暫恢復不取消後續檢查。使用者操作本桌面會取消排程。冷開機沿用獨立時序與 CarPlay 選項。
- NavHostActivity 在獨立工作中要求 Freeform，切頁時只移除該工作。若分窗未生效則保留手動全螢幕入口。若導航 App 自行另開工作，Launcher 無法保證關閉該視窗。切頁可能使導航畫面狀態重置，路線與語音是否持續由導航 App 決定。
- 同時請求精確和概略定位，狀態頁分開顯示。車速與方向只使用 GPS。停止顯示時解除監聽。速度、方向、定位分別在 3、5、15 秒逾時。無有效車速顯示三條短線，靜止且有速度資料顯示 0。主畫面設定增加 km/h 與 mph 切換。
- 媒體使用工作階段及播放狀態回呼。播放時間使用開機經過時間，僅播放中且卡片可見時每秒更新進度。時鐘按分鐘與系統校時事件更新。藍牙由廣播或恢復畫面時觸發背景查詢，保留車機相容檢查。
- App 掃描及圖示載入在背景執行，安裝、移除或更新後重掃。依 ComponentName 進行 4 MiB 圖示快取，清單只在資料或隱藏清單變更時重算。
- 主畫面、應用程式、設定、手勢及滑動動畫拆為不同類別。繪製時重用畫筆、路徑、矩形與觸控資料，快取九段數字及金屬紋理座標。停止處理完全不可見的卡片與相鄰 App 頁。動畫使用單調時鐘與螢幕更新排程，取消手勢時清除拖曳狀態，轉場期間忽略新手勢。
- 重新啟動讀回主題名稱，背景按畫面比例置中裁切。更換照片在背景進行取樣、EXIF 方向修正及原子寫入，長邊以 1024 像素為取樣上限。移除重複素材、舊儲存模式與共用儲存空間讀取權限。簽署設定移至專案外。

## 自訂主題與動畫

內建主題在 app/src/main/assets/Theme，動畫在 app/src/main/assets/effects.json。Android 12 的外部自訂檔改用應用程式專屬目錄。若之前使用 /sdcard/ValPyenCarLauncher，需自行保留並移入新位置。一般主要使用者路徑如下，依車機掛載設定可能不同。

```text
/sdcard/Android/data/com.val.carlauncher/files/Theme/主題名稱/theme.json
/sdcard/Android/data/com.val.carlauncher/files/effects.json
```

請參照內建範例建立主題，名稱與大小寫須相符。外部檔案移入後重新啟動或在主題選單重新選取。動畫接受 linear、easeInOutCubic 及 easeOutCubic。durationMs 接受 1 至 2000，parallax 接受 0 至 1。單一 JSON 上限 64 KiB。卸載 App 可能清除專屬資料，請另外備份。

## 驗證範圍

執行 `bash test.sh` 可檢查平台辨識、單模組與多模組格式、設定格位、手勢、導航、喚醒及藍芽模擬。這些測試不包含車機實測。

## TS18 停車實測清單

1. 首次設定測試。點擊兩種語言下方空白區，確認不會選取或閃退。選擇 SYNC 3 Style，進入權限設定後返回，確認能繼續流程且完成時套用主題。
2. 設定頁驗收。分別測試兩種主題、三個開關連點、按下滑離、長 App 名稱、返回後重新開啟和重新啟動後的設定保留。確認第五列不會觸發 Dock。
3. 保留原廠桌面入口，先以一般 App 啟動。確認權限對話框、概略定位及精確定位切換正常，再設為 HOME。
4. 兩套主題各選一次，結束程序重開，確認主題保留。測試大照片、旋轉照片、透明 PNG、回復預設車圖及橫向解析度。
5. 切換音樂、暫停與跳播，確認進度條。切換 CarPlay、藍牙連線，確認圖示及歌曲資料。測試兩個音樂來源交替播放。
6. 測試 GPS 正常、失去訊號、再定位與單位切換。GPS 顯示僅供參考，以原車儀表為準。
7. 測試隱藏、還原、長按、翻頁中斷及安裝移除 App。確認圖示與觸控對應。
8. 測試 10 秒及 35 秒熄螢幕、長休眠、冷開機、開機啟動 CarPlay 開關、快速開啟其他 App。確認無重複搶回畫面。檢查 TS18 是否真正支援 Google Maps 指定視窗位置。
9. 可用 adb shell dumpsys meminfo com.val.carlauncher 和 adb shell dumpsys gfxinfo com.val.carlauncher framestats，在相同操作下比較兩版。尚未量測車機 RAM、CPU、FPS 或耗電。

## TS18 停車測試

1. 使用原簽署金鑰建置更新。確認預設桌面，並至「設定 → 權限檢查 → 上層顯示」確認授權。
2. 主頁開啟 Maps，切到應用程式、設定、設定子頁，再用返回鍵及底欄回主頁。快速連點分頁，確認沒有延遲重開。另測 CarPlay 已安裝及未安裝的情況。
3. 測試先亮屏、短暫熄屏、再亮屏的情境，確認第二次亮屏後仍有檢查。停車熄火約 1 分鐘，轉回 ACC，先不碰螢幕，觀察 8 秒。另測較長待機與冷開機。確認喚醒後按本桌面的應用程式時不會被拉回。
4. 若能接 ADB，記錄以下輸出。請只分享與問題相關且已遮蔽地址等個資的片段。

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell appops get com.val.carlauncher SYSTEM_ALERT_WINDOW
adb logcat -v time -s Wake:I Startup:I NavHost:I Navigation:W ActivityTaskManager:I
adb shell dumpsys activity activities
```

比對 NavHost 記錄的 task ID 與 Maps 所在工作。若不同，Maps 已脫離可管理工作。沒有 Wake 訊息時檢查 WakeService 是否存活及系統有無螢幕狀態事件。有 Requesting Launcher foreground 卻未出現桌面時，檢查背景啟動限制及原廠桌面啟動時間。車機若在 7 秒後才覆蓋桌面，此版不會持續搶回前景。
