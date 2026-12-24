#!/usr/bin/env bash
# Builds the signed APK with the Android SDK build tools directly (no Gradle).
# Toolchain: JDK 17 + build-tools 34.0.0 + platform android-34.
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/tmp/sdk}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
export JAVA_HOME="${JAVA_HOME:-/tmp/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"

OUT="$APP_DIR/build"
rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile"
"$BT/aapt2" compile --dir "$APP_DIR/src/main/res" -o "$OUT/res/res.zip"

echo "== aapt2 link"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$APP_DIR/src/main/AndroidManifest.xml" \
  -A "$APP_DIR/src/main/assets" \
  --java "$OUT/gen" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 33 --version-name "0.7.15" \
  --auto-add-overlay \
  "$OUT/res/res.zip"

echo "== javac"
find "$APP_DIR/src/main/java" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name '*.java' >> "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM:$BT/core-lambda-stubs.jar" \
  -classpath "$PLATFORM" -d "$OUT/classes" @"$OUT/sources.txt"

echo "== d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$OUT/dex" @"$OUT/classes.txt"

echo "== package"
cd "$OUT"
cp base.apk unsigned.apk
cd "$OUT/dex" && zip -q -X ../unsigned.apk classes*.dex
cd "$OUT"
"$BT/zipalign" -p -f 4 unsigned.apk aligned.apk

echo "== sign"
# The key is kept outside the project. Its canonical record is the vault entry
# "Hadith app signing key (com.elaraby.hadith)"; the build box holds a local
# copy at $HADITH_KEYS (default /workspace/hadith-keys) with mode 600.
KEYS="${HADITH_KEYS:-/workspace/hadith-keys}"
KS="$KEYS/hadith.jks"
PASS="${HADITH_STORE_PASS:-$(cat "$KEYS/store.pass")}"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias hadith \
  --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "$OUT/hadith.apk" aligned.apk

"$BT/apksigner" verify --print-certs "$OUT/hadith.apk" | head -5
ls -la "$OUT/hadith.apk"
