#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:?ANDROID_HOME must be set}"
BUILD_TOOLS_VER="${BUILD_TOOLS_VER:-35.0.0}"
PLATFORM_VER="${PLATFORM_VER:-35}"

BT="$SDK/build-tools/$BUILD_TOOLS_VER"
ANDROID_JAR="$SDK/platforms/android-$PLATFORM_VER/android.jar"

BUILD_DIR="$ROOT_DIR/build"
DIST_DIR="$ROOT_DIR/dist"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$DIST_DIR"

echo "[1/5] Compiling resources..."
"$BT/aapt2" compile --dir "$ROOT_DIR/app/res" -o "$BUILD_DIR/res.zip"
"$BT/aapt2" link \
  -I "$ANDROID_JAR" \
  --manifest "$ROOT_DIR/app/AndroidManifest.xml" \
  -o "$BUILD_DIR/unsigned.apk" \
  --java "$BUILD_DIR/gen" \
  --auto-add-overlay \
  "$BUILD_DIR/res.zip"

echo "[2/5] Compiling Java sources..."
mapfile -t JAVA_SRCS < <(find "$BUILD_DIR/gen" "$ROOT_DIR/app/java" -name '*.java')
javac --release 11 -classpath "$ANDROID_JAR" -d "$BUILD_DIR/classes" "${JAVA_SRCS[@]}"

echo "[3/5] Converting bytecode to DEX..."
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name '*.class')
"$BT/d8" --min-api 29 --lib "$ANDROID_JAR" --output "$BUILD_DIR/dex" "${CLASS_FILES[@]}"

echo "[4/5] Packaging & aligning APK..."
python3 - "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/dex/classes.dex" <<'PY'
import sys, zipfile
apk_path, dex_path = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk_path, "a", compression=zipfile.ZIP_DEFLATED) as zf:
    zf.write(dex_path, "classes.dex")
PY
"$BT/zipalign" -f 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

echo "[5/5] Signing APK..."
KEYSTORE="${KEYSTORE_PATH:-$ROOT_DIR/.keystore/release.jks}"
KEY_PASS="${KEYSTORE_PASS:-tsexittile}"
KEY_ALIAS="${KEYSTORE_ALIAS:-tsexittile}"
mkdir -p "$(dirname "$KEYSTORE")"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass "$KEY_PASS" \
    -keypass "$KEY_PASS" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Tailscale Exit Tile, OU=Personal, O=Getusol, L=Local, ST=Local, C=CN"
fi

OUT_APK="$DIST_DIR/tailscale-exit-tile.apk"
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEY_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$OUT_APK" \
  "$BUILD_DIR/aligned.apk"

"$BT/apksigner" verify "$OUT_APK"
ls -lh "$OUT_APK"
