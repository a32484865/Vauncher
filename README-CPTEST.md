# Vauncher v0.0.5

Launcher 的 Java 原始碼統一放在 app/src/main/java，測試與建置共用同一份程式。DiPlay 更新功能及安裝 APK 權限已移除。示範版保留原始碼網址佔位連結。

## v0.0.4（versionCode 10）無線連線復原

- 偵測到無法辨識的 Wi-Fi Direct 群組時，等待約 350 毫秒再檢查一次。群組已消失就繼續連線。仍存在時，請先確認其他裝置能否安全中斷。
- 選「取消」會保留群組。選「重設並重試」會授權一次移除，限 60 秒內有效。服務會重新比對群組名稱、擁有者角色、可取得的位址與網路介面。資料不符時停止。本功能不會切換系統 Wi-Fi 開關或刪除已儲存的配對。
- 測試時先確認取消能保留群組，再按連線並允許重設，確認投影、斷線及再次連線。若重設未完成，手動關閉再開啟 Wi-Fi 後重試。
- bash test.sh 包含一次性授權檢查。Android 模擬群組測試可執行 ./gradlew :shared:testDebugUnitTest --tests '*WifiP2pGroupManagerTest'。

## 操作

在精靈或設定的 CarPlay 來源選「內建 CarPlay」。點底欄 CarPlay 會顯示 Launcher 繪製的連線頁。先選連線方式，再按連線。開機自動開啟會在已有必要設定時嘗試連線。USB 請先接上手機，手動選 USB 再按連線。Launcher 會先檢查 iPhone USB 裝置並觸發系統 USB 權限視窗，允許後才通知接收器連線；找不到裝置或拒絕授權會在連線頁顯示原因。若 Zlink 已占用裝置，Android 可能不列出裝置或拒絕授權，需先結束 Zlink 連線再試（實機行為待驗證）。沒有註冊原 DiPlay 的 USB 插入跳轉畫面。

- 手動熱點初始 SSID 為 CarPlay-Service，預設密碼於首次讀取時隨機產生。已有的自訂設定會保留。這些值只用於內建接收器，不會自動修改 Android 系統熱點。連線方式只保留 Wi-Fi Direct（預設）、手動熱點與 USB；舊的現有 Wi-Fi 設定會自動遷移到 Wi-Fi Direct。Wi-Fi 名稱/密碼不可在介面修改，選手動熱點時會在選單下方顯示目前名稱與密碼。手動模式需先在車機啟用對應熱點。
- Wi-Fi Direct 需要裝置支援。藍芽列可開啟/關閉系統藍芽、搜索裝置與配對（系統 BluetoothAdapter；Android 13+ 可能不允許 App 直接開關，介面會如實顯示）。TS18 外接藍牙模組是否暴露給系統 API 待實機驗證。手機自動選擇，不再提供選擇手機清單。
- 點左上 MFi 選擇既有認證方式。LOCAL 需要外部提供的合法認證素材。USB_CH341 或 I2C 需要相容的認證硬體。REMOTE 只應使用自己信任且有權使用的 HTTPS 服務。本公開版未附私人身分素材。
- 投影中再點底欄 CarPlay 可顯示控制頁和中斷按鈕。切換其他分頁保留連線，切換至外部來源或關閉 Activity 會釋放接收器。ZLink 仍以外部 App 開啟。
- 內建 CarPlay 顯示時或 iPhone 連線中，首頁導航小視窗會關閉。斷線時若停在首頁會重新排程，其他分頁會等到回首頁才重新排程。外部 ZLink 沿用原有流程。
- 投影保留四個底欄按鈕。1024×600 下投影區為 1024×508。視窗改變尺寸時依新區域縮放，觸控以當下區域換算。串流解析度於下次連線時重新協商。
- 模擬器適合驗證頁面、空白 SSID、權限取消、網路錯誤和返回。尚需實機驗證配對、語音、播放、觸控、背景切換和 USB 重連。Android 權限和 VPN 提示由系統顯示。

## 整合

MainActivity 內的 ProjectionPage 與其他分頁共用同一套介面：亞麻背景、頂欄（日期/時間/CarPlay 標題/藍芽）與底欄（CarPlay 反藍）由 ui/ProjectionChrome 繪製，左欄白底分組卡三列（連線方式/藍芽/認證方式，列高 84、y112–364），右欄狀態卡（y112–364 與左欄對齊）與連線按鈕（高 68、y380–448，下方小字標註 CarPlay 模組由 DiPlay 提供）（設計高度基準、等比縮放，1024x600 呈現與確認渲染一致；主題與語言切換後重新顯示即更新）。點左欄任一列只有框框內內容左右滑動顯示選項（subPush 參數），認證參數在框內欄位編輯，不再用對話框。CarPlay 分頁與主畫面/應用程式/設定切換使用相同 pageSlide 左右滑（方向依底欄順序，頂欄標題同步滑、底欄固定），投影中畫面占滿螢幕（設計座標 y0–508），頂欄消失、只保留底欄四項；控制頁與投影之間以 pageSlide 時間淡入淡出（底欄不動），再點底欄 CarPlay 切回控制頁。投影中切到其他分頁時，該分頁的頂欄隨內容滑入、切回投影時隨滑出消失，底欄全程固定；投影中切走只隱藏、連線保留。TextureView 占 y0–508 提供 Surface 給 :carplay 程序的非匯出 ProjectionService，傳給服務的寬高即該區尺寸（1024x600 時 1024x508）。服務的 HandlerThread 依序處理 Messenger 請求。訊息碼、Bundle key、連線模式與狀態名稱的唯一定義在 modules/carplay-api 的 ProjectionProtocol，Launcher 頁面與接收器服務共用，不再雙邊手寫魔術數字。原 DiPlay 舊 UI（DiPlayActivity、CarPlayHostActivity 等未註冊畫面）與只被它們引用的程式已刪除；共用 session 狀態抽到 CarPlayBackgroundSession，由 ProjectionService 發布。DiPlaySessionService 已移除註冊，不與 ProjectionService 並存。未移植原 DiPlay 的浮球、多螢幕及進階診斷選單；車內影片播放器尚無 Launcher UI，CarPlayVideo 只保留 session 狀態。

## 建置

採用 JDK 25、Gradle 9.5.0、SDK 37 和 Build Tools 37.0.0。在專案根目錄使用 bash gradlew :app:assembleDebug --no-configuration-cache。外部模式使用 INCLUDE_DIPLAY=0 bash gradlew :app:assembleDebug --no-configuration-cache，可移除 modules/diplay、common 及 shared。保留 modules/carplay-api。根目錄舊版 build.sh 不適用。兩種建置共用套件名稱，不能並存。

## 授權

DiPlay 以 GPL-3.0 授權（全文見 `LICENSE-DiPlay-GPL-3.0.txt`），基於 xcertplay（GPL-3.0），
UI 改編自 DiAuto（AGPL-3.0）。整合並散布本測試版時，整個程式須依 GPL-3.0 提供完整源碼，
保留 DiPlay/xcertplay 版權聲明。CarPlay 為 Apple 商標，本程式非 Apple 認證產品。

DiPlay 離線認證身分素材（identity.pk8 / certificate.p7b）不在源碼內，建置時以
`DIPLAY_AUTH_ASSETS_DIR` 外部提供（見 DiPlay docs/BUILD.md）；源碼包不含該素材與簽章金鑰。

