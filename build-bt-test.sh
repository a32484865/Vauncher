#!/usr/bin/env bash
# Parallel test application, no HOME registration, boot receiver or automatic foreground takeover.
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$PWD/../toolchain/sdk}}"
mkdir -p "$tmp/app/src" "$tmp/modules/carplay-api/src"
cp -r app/src/main "$tmp/app/src/"
cp -r modules/carplay-api/src/main "$tmp/modules/carplay-api/src/"
cp -r tests AndroidManifest.xml build.sh "$tmp/"
(
  cd "$tmp"
  sed -i -e 's/ValPyen-CarLauncher/ValPyen Platform 0.0.3/g' -e '/category.HOME/d' \
    -e '/<receiver/,/<\/receiver>/d' -e 's/carlauncher.navigation/carlauncher.platform2.bttest.navigation/' AndroidManifest.xml
  sed -i 's|link -o|link --rename-manifest-package com.val.carlauncher.platform2.bttest -o|' build.sh
  sed -i '/super.onCreate(saved);/a\        getSharedPreferences("launcher", 0).edit().putBoolean("welcome_done", true).apply();' app/src/main/java/com/val/carlauncher/MainActivity.java
  sed -i '/static void start(Context context) {/a\        if (context.getPackageName().endsWith(".bttest")) return;' app/src/main/java/com/val/carlauncher/WakeService.java
  export LAUNCHER_KEYSTORE="$tmp/test.jks" LAUNCHER_ALIAS=lab
  export LAUNCHER_KS_PASS="$(openssl rand -hex 24)"
  export LAUNCHER_KEY_PASS="$LAUNCHER_KS_PASS"
  keytool -genkeypair -keystore "$LAUNCHER_KEYSTORE" -storepass:env LAUNCHER_KS_PASS -keypass:env LAUNCHER_KEY_PASS -alias lab -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=ValPyen Platform 0.0.3"
  bash build.sh release
)
mkdir -p dist
cp "$tmp/dist/ValPyen-CarLauncher.apk" dist/ValPyen-Platform-0.0.3-Test.apk
