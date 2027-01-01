# Vauncher

[English](README.md) | **繁體中文**

一款模組化、可換主題的 Android 車機啟動器，內建 CarPlay 支援，專為後裝車機設計。
---
Vauncher 由 ValPyen 在 AI 協助下開發（Muse 與 ChatGPT）。設計、產品決策與實機測試由作者完成；程式碼與文件由 AI 工具撰寫。

> **注意：** Vauncher 與 Apple Inc. 無關。CarPlay 是 Apple Inc. 的商標。本專案未經 Apple 認證。詳見[授權](#授權)與[免責聲明](#免責聲明)。

---

## 功能

- **導航優先主畫面** — 左側大面積地圖區（至少 16:9），右側時速卡與可滑動的音樂／車輛卡，底部功能列。
- **內建 CarPlay 模組** — 無線（Wi-Fi Direct／手動熱點）與有線（USB）CarPlay 投影，滿版只保留底欄；切換分頁保留連線。
- **模組化架構** — CarPlay 接收器是獨立模組。沒有模組時，底欄 CarPlay 照舊開啟外部 App（例如 Zlink）；有模組時進入內建 CarPlay 分頁。
- **可換主題** — 主題各自放在資料夾（`theme.json`＋圖片），自動偵測載入。外部主題放進 App 專屬 `Theme/` 目錄即可，不用重新編譯。
- **響應式版面** — 任何橫向車機滿版無黑邊，以 1024×600 為設計基準，縮放不拉長 icon 或圖片。
- **真實導航視窗** — 主畫面地圖區直接承載 Google Maps App 的自由視窗（無假地圖、無 PiP、無 Maps SDK），需裝置支援自由視窗。
- **音樂控制** — 以 MediaSession 為基礎的播放卡，含封面，支援 Spotify、YouTube Music、Apple Music（Android 版）、藍芽音訊等。
- **車機模組** — 平台偵測加各機種專屬模組（例如 TS18 藍芽音源控制），偵測到硬體才顯示。
- **初次設定流程** — 引導式歡迎流程：語言、主題、權限、導航與 CarPlay 來源。
- **語言** — 繁體中文與简体中文，App 內即時切換不用重啟。

## 截圖

| 主畫面 | CarPlay 投影 | CarPlay 控制頁 |
|------|---------|----------|
| ![主畫面](docs/screenshots/home.png) | ![CarPlay 投影](docs/screenshots/carplay.png) | ![CarPlay 控制頁](docs/screenshots/carplay-control.png) |

| 應用程式 | 設定 | 關於 |
|------|----------|------|
| ![應用程式](docs/screenshots/apps.png) | ![設定](docs/screenshots/settings.png) | ![關於](docs/screenshots/about.png) |

## 安裝

1. 從 [Releases](../../releases) 下載最新 APK。
2. 安裝到車機（若提示，允許未知來源安裝）。
3. 把 Vauncher 設為預設桌面 App。
4. 依初次設定流程授予權限，並選擇導航／CarPlay 來源。

**需求：** Android 8.0（API 26）以上、橫向螢幕。在 Topway TS18 車機（Android 12、1024×600）上開發與實測；其他機種行為可能不同，特別是自由視窗、藍芽堆疊與 Wi-Fi Direct。

## 建置

Vauncher 是 Gradle 多模組專案。

```bash
git clone https://github.com/a32484865/Vauncher.git
cd Vauncher
./gradlew assembleRelease
```

### CarPlay 模組開關

以 DiPlay 為基礎的 CarPlay 模組可在建置時排除：

```bash
# 不含 CarPlay 模組建置（底欄 CarPlay 開啟外部 App）
INCLUDE_DIPLAY=0 ./gradlew assembleRelease
```

### 身分素材

CarPlay 接收器需要離線身分素材，該素材**不包含在此 repo 中**。只用源碼建置出的啟動器，CarPlay 模組在外部提供素材前無法完成認證（透過 `DIPLAY_AUTH_ASSETS_DIR` 環境變數指向本機目錄）。此做法遵循上游 DiPlay 的政策。

### 簽章

Release 簽章使用你自己的 keystore，透過環境變數／本機設定提供。此 repo 不含任何 keystore——切勿提交金鑰。

## 架構

Vauncher 把啟動器核心與選配模組分離：

```
app/                    啟動器核心（介面、設定、導航視窗、主題）
modules/
  carplay-api/          CarPlay 模組介面＋IPC 協定常數
  diplay/               DiPlay 模組膠合層（唯一認識 DiPlay 的地方）
common/                 CarPlay 接收器服務（無頭、:carplay 程序）
shared/                 CarPlay 協定核心（以 xcertplay 為基礎）
```

核心原則：

- **核心不依賴接收器。** 啟動器只透過 `carplay-api` 介面與 Messenger IPC 協定跟 CarPlay 模組溝通。拿掉模組，啟動器行為與之前完全相同。
- **接收器以無頭方式跑在自己的程序**（`:carplay`）。接收器崩潰不會拖垮啟動器，投影頁（控制介面＋影像畫面）由啟動器擁有。
- **主題與特效是資料，不是程式碼。** 顏色／圖片放在各主題資料夾；過渡時間放在 `effects.json`，所有頁面共用。
- **平台模組隔離。** 廠商專屬程式碼（例如 TS18）放在平台介面之後，可排除建置；設定項目只在偵測到平台時顯示。

## 授權

Vauncher 以 **GNU General Public License v3.0** 授權——詳見 [LICENSE](LICENSE)。

內建 CarPlay 模組以以下專案為基礎：

- [DiPlay](https://github.com/shihabal3amri/DiPlay)（GPL-3.0）— Android 車機 CarPlay 接收器
- [xcertplay](https://github.com/shihabal3amri/DiPlay)（GPL-3.0）— CarPlay 協定核心

感謝 DiPlay 與 xcertplay 的作者。為 Vauncher 所做的修改記錄在源碼歷史中；完整對應源碼即此 repo。

## 免責聲明

- CarPlay 是 Apple Inc. 的商標。Vauncher 與 Apple 無關，未經 Apple 背書或認證。
- CarPlay 接收器使用以公開韌體衍生的軟體模擬配件身分，與上游 DiPlay 相同。它不是 Apple MFi 認證產品，未來的 iOS 更新可能停止接受該身分。
- 使用風險自負。請勿以分散駕駛注意力的方式操作啟動器或 CarPlay 控制。

## AI 揭露

Vauncher 由 ValPyen 在 AI 協助下開發（Muse 與 ChatGPT）。設計、產品決策與實機測試由作者完成；程式碼與文件由 AI 工具撰寫。

## 贊助

<!-- TODO: donation link / QR code -->

如果 Vauncher 對你有用，歡迎支持開發。_（贊助連結即將推出。）_
