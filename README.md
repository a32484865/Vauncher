# Vauncher

**Android 車機啟動器 · Android launcher for in-car head units**

**This project was developed collaboratively with Muse and ChatGPT, with the developer responsible only for testing.**

**這份專案透過muse與ChatGPT共同協力完成，開發者僅負責測試**

[繁體中文](#zh-tw) · [English](#en) · [畫面預覽 / Screenshots](#gallery) · [編譯 / Build](#build)

**v0.0.5** · Android 8.0+ · TS18 · CarPlay

![Vauncher 主畫面 / Vauncher home screen](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/home.png)

<a id="zh-tw"></a>

## 繁體中文

Vauncher 是一款為 Android 車機設計的桌面啟動器。主畫面整合導航小視窗與音樂控制，底部保留「主畫面、CarPlay、應用程式、設定」四個分頁。使用內建 CarPlay 投影時，也能直接從底欄切換分頁。

### v0.0.5 更新內容

- 修正進入或離開 CarPlay 畫面時的閃爍問題。
- 加大 CarPlay 頁面的藍牙設定視窗，解決原本視窗過小的問題。
- 更新 Vauncher 標誌。
- 修正 CarPlay 連線過程中可能發生的問題。

### 功能與操作

| 功能 | 使用方式 |
| --- | --- |
| 主題 | 在初次設定精靈或設定頁選擇 iOS 6 或 SYNC 3 風格。 |
| 導航與音樂 | 在主畫面查看 Google Maps 小視窗及控制音樂播放。小視窗需要車機系統支援。 |
| 內建 CarPlay | 透過 Wi-Fi Direct、手動熱點或 USB 連線。投影時再次點選底欄的 CarPlay，可返回連線控制頁。 |
| 外部 CarPlay | 已安裝 ZLink 等接收器的車機，可在設定中選擇對應的外部應用程式。 |
| TS18 藍牙音樂 | 偵測到相容的原廠服務後，設定頁會顯示藍牙控制選項，可設定手機連線或螢幕喚醒後的自動啟動行為。 |

### 第一次使用

1. 安裝已簽署的 APK，開啟 Vauncher，依照精靈選擇語言、主題與所需權限。
2. 選擇 CarPlay 來源。若沿用車機上的 ZLink，選取外部應用程式即可。
3. 若選擇內建接收器，先確認認證方式可用，再點選底欄的 **CarPlay**，選擇連線方式並按下「連線」。使用 USB 時，先接上 iPhone，再依系統提示授權。
4. 如需取代原廠桌面，請在 Android 的預設應用程式設定中將 Vauncher 設為主畫面。部分車機韌體會在休眠喚醒時自行開啟原廠桌面。

> **公開版限制**  
> 原始碼不含私人簽章金鑰或離線認證素材。內建接收器的 LOCAL 模式需要另行提供合法可用的認證素材。外部 ZLink 使用自己的連線與認證流程。

內建 CarPlay 連線期間，即使切回主畫面，Google Maps 小視窗也會保持關閉。斷線後，Vauncher 會在主畫面重新啟動小視窗。如果當時停留在其他分頁，則會等到返回主畫面才啟動。

<a id="gallery"></a>

## 畫面預覽 / Screenshots

| CarPlay 投影 / Projection | CarPlay 控制 / Connection controls |
| :---: | :---: |
| ![CarPlay 投影畫面 / CarPlay projection](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/carplay.png) | ![CarPlay 連線控制頁 / CarPlay connection controls](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/carplay-control.png) |
| **應用程式 / Apps** | **設定 / Settings** |
| ![應用程式清單 / App drawer](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/apps.png) | ![Vauncher 設定 / Vauncher settings](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/settings.png) |

<details>
<summary>關於啟動器 / About Vauncher</summary>

![關於啟動器 / About Vauncher](https://raw.githubusercontent.com/a32484865/Vauncher/main/docs/screenshots/about.png)

</details>

<a id="en"></a>

## English

Vauncher is a home screen for Android head units. It brings navigation and music controls together and keeps four tabs within reach: **Home**, **CarPlay**, **Apps**, and **Settings**. The bottom bar stays visible during built-in CarPlay projection, so you can switch tabs without ending the session.

### What's new in v0.0.5

- Fixed screen flickering when entering or leaving CarPlay.
- Enlarged the Bluetooth settings window on the CarPlay page.
- Updated the Vauncher logo.
- Fixed potential issues when establishing a CarPlay connection.

### Features and controls

| Feature | How it works |
| --- | --- |
| Themes | Choose the iOS 6 or SYNC 3 style during setup or in Settings. |
| Navigation and music | View Google Maps in a small window and control music from Home. The map window requires support from the head unit. |
| Built-in CarPlay | Connect over Wi-Fi Direct, a manually configured hotspot, or USB. Tap the CarPlay tab again during projection to open the connection controls. |
| External CarPlay | Select an installed receiver app such as ZLink in Settings. |
| TS18 Bluetooth music | Compatible factory services enable extra controls for starting Bluetooth music when a phone connects or the screen wakes. |

### Getting started

1. Install a signed APK and open Vauncher. Follow the setup wizard to select a language and theme and grant the permissions you need.
2. Choose a CarPlay source. To keep using ZLink, select it as the external app.
3. For the built-in receiver, make sure your authentication method is available. Open **CarPlay**, choose a connection method, and tap **Connect**. For USB, plug in the iPhone first and approve the Android permission prompt.
4. To use Vauncher as your default launcher, select it as the Home app in Android settings. Some head units still open the factory launcher when waking from sleep.

> **Public build limitation**  
> This repository excludes private signing keys and offline authentication assets. The built-in receiver's LOCAL mode requires separately supplied, authorized credentials. External apps such as ZLink handle their own connection and authentication.

While built-in CarPlay is connected, the Google Maps window stays closed even if you switch to Home. After disconnection, Vauncher restores it when Home is visible. If you're on another tab, it waits until you return.

<a id="build"></a>

## 從原始碼編譯 / Build from source

| 項目 / Component | 設定 / Value |
| --- | --- |
| Version / Version code | `0.0.5` / `11` |
| Application ID | `com.val.carlauncher.cptest` |
| Minimum / Target SDK | 26 / 36 |
| Compile SDK / Build Tools | 37 / 37.0.0 |
| JDK / Gradle Wrapper | 25 / 9.5.0 |

安裝上述 JDK 與 Android SDK，將 `ANDROID_HOME` 指向 SDK 目錄，再從專案根目錄執行下列指令。  
Install the JDK and Android SDK listed above, set `ANDROID_HOME` to your SDK directory, and run the following commands from the repository root.

### Windows PowerShell

```powershell
java -classpath ".\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:assembleDebug --no-configuration-cache
```

### Linux / macOS

```bash
bash gradlew :app:assembleDebug --no-configuration-cache
```

**Debug APK** · `app/build/outputs/apk/debug/app-debug.apk`

### 選配模組 / Optional modules

只使用外部 CarPlay 時，可在編譯前設定 `INCLUDE_DIPLAY=0`，排除內建接收器及其相依模組。  
For an external-only build, set `INCLUDE_DIPLAY=0` before building to exclude the built-in receiver and its dependencies.

| 模組 / Module | 用途 / Purpose |
| --- | --- |
| `:app` | 桌面、設定與 TS18 整合 / Launcher UI, settings, and TS18 integration |
| `:carplay-api` | 共用通訊協定 / Shared messaging protocol |
| `:diplay-module` | 內建接收器整合 / Built-in receiver integration |
| `:common` | 投影服務與工作階段管理 / Projection service and session management |
| `:shared` | 網路、通訊與影音處理 / Networking, transport, and media processing |

### 正式版簽署 / Release signing

將建置任務換成 `:app:assembleRelease`。只有在下列四個環境變數都已設定時，Gradle 才會自動簽署正式版 APK。未簽署的 APK 無法直接安裝。  
Replace the build task with `:app:assembleRelease`. Gradle signs the release APK only when all four environment variables below are set. An unsigned APK cannot be installed directly.

- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

請將簽章金鑰與認證素材保存在版本庫外。請勿公開包含私人認證素材的 APK。  
Keep signing keys and credentials outside the repository. Do not publish APKs containing private authentication assets.

## 第三方元件與聲明 / Third-party components and notices

內建接收器整合了 DiPlay 與 xcertplay 的程式碼。第三方授權與來源說明請參閱 [DiPlay 授權文件](LICENSE-DiPlay-GPL-3.0.txt) 與 [整合說明](README-CPTEST.md)。CarPlay 是 Apple Inc. 的商標。Vauncher 為獨立專案，未獲 Apple 認證。

The built-in receiver integrates code from DiPlay and xcertplay. See the [DiPlay license](LICENSE-DiPlay-GPL-3.0.txt) and [integration notes](README-CPTEST.md) for third-party notices and attribution. CarPlay is a trademark of Apple Inc. Vauncher is an independent project and is not certified by Apple.
