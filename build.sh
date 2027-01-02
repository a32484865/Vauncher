#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$PWD/../toolchain/sdk}}"
if [[ -z ${JAVA_HOME:-} && -d ../toolchain/jdk ]]; then export JAVA_HOME="$PWD/../toolchain/jdk"; fi
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
[[ -x "$BT/aapt2" ]] || BT="$SDK/build-tools/37.0.0"
[[ -x "$BT/aapt2" ]] || BT="$SDK/build-tools/android-15"
[[ -x "$BT/aapt2" ]] || BT="$SDK/build-tools/android-14"
AJ="${ANDROID_JAR:-}"
if [[ -z "$AJ" ]]; then
  for platform in 37 37.0 36 35 34 33; do
    AJ="$SDK/platforms/android-$platform/android.jar"
    [[ ! -f "$AJ" ]] || break
  done
fi
[[ -f "$AJ" && -x "$BT/aapt2" ]] || { echo 'Need Android SDK 33+ and build-tools (set ANDROID_JAR / BUILD_TOOLS)' >&2; exit 1; }
out="$PWD/dist"
mkdir -p "$out"
b=$(mktemp -d)
trap 'rm -rf "$b"' EXIT
mkdir "$b"/{gen,classes,dex}
"$BT/aapt2" compile --dir app/src/main/res -o "$b/res.zip"
"$BT/aapt2" link -o "$b/app.apk" -I "$AJ" --manifest AndroidManifest.xml --java "$b/gen" -A app/src/main/assets "$b/res.zip"
excludes=()
if [[ "${INCLUDE_TS18:-1}" == 0 ]]; then excludes=(! -path '*/platform/ts18/*'); fi
mapfile -d '' sources < <(find app/src/main/java/com/val/carlauncher modules/carplay-api/src/main/java "$b/gen" "${excludes[@]}" -name '*.java' -print0)
# Resolve symbols, enforce dependencies and emit classes in the same compiler task.
java tests/architecture/ArchitectureCheck.java "$AJ:$BT/core-lambda-stubs.jar" "$b/classes" "${sources[@]}"
mapfile -d '' classes < <(find "$b/classes" -name '*.class' -print0)
"$BT/d8" --release --lib "$AJ" --min-api 26 --output "$b/dex" "${classes[@]}"
(cd "$b/dex"; zip -q "$b/app.apk" classes.dex)
"$BT/zipalign" -f 4 "$b/app.apk" "$b/aligned.apk"
case "${1:-unsigned}" in
unsigned) cp "$b/aligned.apk" "$out/ValPyen-unsigned.apk";;
release)
  : "${LAUNCHER_KEYSTORE:?Set path to the original keystore}"
  args=()
  if [[ -n ${LAUNCHER_KS_PASS:-} ]]; then args+=(--ks-pass env:LAUNCHER_KS_PASS); fi
  if [[ -n ${LAUNCHER_KEY_PASS:-} ]]; then args+=(--key-pass env:LAUNCHER_KEY_PASS); fi
  "$BT/apksigner" sign --ks "$LAUNCHER_KEYSTORE" --ks-key-alias "${LAUNCHER_ALIAS:?Set your signing key alias}" "${args[@]}" --out "$b/signed.apk" "$b/aligned.apk"
  "$BT/apksigner" verify --verbose "$b/signed.apk"
  cp "$b/signed.apk" "$out/ValPyen-CarLauncher.apk";;
*) echo "Usage: bash build.sh [unsigned|release]" >&2; exit 2;;
esac
