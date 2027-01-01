# Vauncher

**English** | [繁體中文](README.zh-TW.md)

A modular, themeable Android car launcher with built-in CarPlay support, designed for aftermarket head units.
---
Vauncher was developed by ValPyen with AI assistance (Muse and ChatGPT). Design, product decisions, and on-device testing by the author; code and documentation written with AI tools.

> **Note:** Vauncher is not affiliated with Apple Inc. CarPlay is a trademark of Apple Inc. This project is not Apple-certified. See [License](#license) and [Disclaimer](#disclaimer).

---

## Features

- **Navigation-first home screen** — large map area on the left (at least 16:9), speed card and swipeable music/vehicle card on the right, feature dock at the bottom.
- **Built-in CarPlay module** — wireless (Wi-Fi Direct / manual hotspot) and wired (USB) CarPlay projection, full-screen with only the dock retained. Tab switching keeps the connection alive.
- **Modular architecture** — the CarPlay receiver is an independent module. Without the module, the dock CarPlay button opens an external app (e.g. Zlink) as usual; with the module, the integrated CarPlay page is used.
- **Themeable** — themes live in their own folders (`theme.json` + images) and are picked up automatically. External themes can be dropped into the app-specific `Theme/` directory without rebuilding.
- **Responsive layout** — full-bleed on any landscape head unit, designed around 1024×600 and scaling without stretching icons or images.
- **Real navigation window** — the home map area hosts the actual Google Maps app in a freeform window (no fake map, no PiP, no Maps SDK), on devices that support freeform windows.
- **Music controls** — MediaSession-based now-playing card with cover art, supporting Spotify, YouTube Music, Apple Music (Android), Bluetooth audio, and more.
- **Vehicle modules** — platform detection with per-device modules (e.g. TS18 Bluetooth audio source control), shown only when the hardware is detected.
- **First-run setup** — guided welcome flow for language, theme, permissions, navigation and CarPlay source.
- **Languages** — Traditional Chinese and Simplified Chinese, switchable instantly in-app.

## Screenshots

| Home | CarPlay | CarPlay control |
|------|---------|-----------------|
| ![Home](docs/screenshots/home.png) | ![CarPlay](docs/screenshots/carplay.png) | ![CarPlay control](docs/screenshots/carplay-control.png) |

| Apps | Settings | About |
|------|----------|-------|
| ![Apps](docs/screenshots/apps.png) | ![Settings](docs/screenshots/settings.png) | ![About](docs/screenshots/about.png) |

## Installation

1. Download the latest APK from [Releases](../../releases).
2. Install it on your head unit (allow installation from unknown sources if prompted).
3. Set Vauncher as the default home app.
4. Follow the first-run setup to grant permissions and choose your navigation / CarPlay source.

**Requirements:** Android 8.0 (API 26) or newer, landscape display. Developed and tested on a Topway TS18 head unit (Android 12, 1024×600); other units may behave differently, especially freeform windows, Bluetooth stacks, and Wi-Fi Direct.

## Building

Vauncher is a Gradle multi-module project.

```bash
git clone https://github.com/a32484865/Vauncher.git
cd Vauncher
./gradlew assembleRelease
```

### CarPlay module switch

The DiPlay-based CarPlay module can be excluded at build time:

```bash
# Build without the CarPlay module (dock CarPlay opens an external app)
INCLUDE_DIPLAY=0 ./gradlew assembleRelease
```

### Identity assets

The CarPlay receiver requires offline identity assets that are **not included in this repository**. A build from source alone produces a launcher whose CarPlay module cannot complete authentication until those assets are supplied externally (via the `DIPLAY_AUTH_ASSETS_DIR` environment variable pointing at a local directory). This follows the upstream DiPlay policy.

### Signing

Release signing uses your own keystore, supplied via environment variables / local properties. No keystore is included in this repository — never commit one.

## Architecture

Vauncher separates the launcher core from optional modules:

```
app/                    Launcher core (UI, settings, navigation window, themes)
modules/
  carplay-api/          CarPlay module interface + IPC protocol constants
  diplay/               DiPlay module glue (only place that knows DiPlay)
common/                 CarPlay receiver services (headless, :carplay process)
shared/                 CarPlay protocol core (based on xcertplay)
```

Key principles:

- **Core has no dependency on the receiver.** The launcher talks to the CarPlay module only through the `carplay-api` interface and a Messenger IPC protocol. Remove the module and the launcher behaves exactly as before.
- **Receiver runs headless in its own process** (`:carplay`). A receiver crash does not take down the launcher, and the projection page (control UI + video surface) is owned by the launcher.
- **Themes and effects are data, not code.** Colors/images live in per-theme folders; transition timings live in `effects.json` and are shared by all pages.
- **Platform modules are isolated.** Vendor-specific code (e.g. TS18) sits behind a platform interface and can be excluded from the build; settings entries appear only when the platform is detected.

## License

Vauncher is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).

The built-in CarPlay module is based on:

- [DiPlay](https://github.com/shihabal3amri/DiPlay) (GPL-3.0) — CarPlay receiver for Android head units
- [xcertplay](https://github.com/shihabal3amri/DiPlay) (GPL-3.0) — CarPlay protocol core

Thanks to the DiPlay and xcertplay authors. Modifications made for Vauncher are described in the source history; the complete corresponding source is this repository.

## Disclaimer

- CarPlay is a trademark of Apple Inc. Vauncher is not affiliated with, endorsed by, or certified by Apple.
- The CarPlay receiver uses a software-simulated accessory identity derived from publicly available firmware, as in upstream DiPlay. It is not an Apple MFi-certified product, and future iOS updates may stop accepting the identity.
- Use at your own risk. Do not operate the launcher or CarPlay controls in ways that distract from driving.

## AI disclosure

Vauncher was developed by ValPyen with AI assistance (Muse and ChatGPT). Design, product decisions, and on-device testing by the author; code and documentation written with AI tools.

## Support / Donations

<!-- TODO: donation link / QR code -->

If Vauncher is useful to you, consider supporting development. _(Donation link coming soon.)_
