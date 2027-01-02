#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
b=$(mktemp -d)
trap 'rm -rf "$b"' EXIT
compiler=(javac)
if ! command -v javac >/dev/null; then compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${compiler[@]}" -encoding UTF-8 -d "$b" \
    app/src/main/java/com/val/carlauncher/{platform/RuntimeProfile,core/LauncherController,core/LauncherState,vehicle/DriveState,media/PlaybackProgress,startup/WakeGate,ui/SettingRow,ui/TapAction,localization/Strings,setup/SetupLayout,setup/SetupState,navigation/NavigationGate,navigation/NavigationPlacement,ui/Layout}.java tests/stubs/android/tw/john/TWUtil.java tests/stubs/android/graphics/*.java tests/*.java
for test in platform.ProfileTest LogicTest ui.SettingsTest RegressionTest StateTest navigation.NavigationTest ui.NavigationPlacementTest; do
    java -cp "$b" "com.val.carlauncher.$test"
done
if [[ -d app/src/main/java/com/val/carlauncher/platform/ts18 && ${INCLUDE_TS18:-1} != 0 ]]; then
    "${compiler[@]}" -encoding UTF-8 -cp "$b" -d "$b" app/src/main/java/com/val/carlauncher/platform/ts18/{SourceGate,Ts18Source}.java tests/ts18/SourceTest.java
    java -cp "$b" com.val.carlauncher.platform.ts18.SourceTest
fi
ticket=shared/src/main/java/com/shilapi/xcertplay/network/P2pResetTicket.java
if [[ -f "$ticket" && ${INCLUDE_DIPLAY:-1} != 0 ]]; then
    "${compiler[@]}" -encoding UTF-8 -d "$b" "$ticket" tests/p2p/P2pConsentChecks.java
    java -cp "$b" com.shilapi.xcertplay.network.P2pConsentChecks
fi
