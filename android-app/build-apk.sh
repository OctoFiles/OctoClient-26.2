#!/usr/bin/env bash
# Builds the OctoClient Dev APK without Gradle: aapt2 + javac + d8 + apksigner.
set -euo pipefail

APP="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_SDK_ROOT:-/home/doctofrog/.local/android-sdk}"
JDK="${JAVA_HOME:-/home/doctofrog/.local/opt/jdk-25.0.5.1+2}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
OUT="$APP/build"
DIST="$APP/dist"
KEYSTORE="$APP/octoclient-dev.keystore"
APK="$DIST/OctoClient-Dev.apk"

rm -rf "$OUT"
mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex" "$DIST"

if [ ! -f "$APP/assets/cosmetics_bundle.zip" ]; then
  echo "Missing $APP/assets/cosmetics_bundle.zip" >&2
  exit 1
fi

# Keep the zip asset uncompressed so Android can stream it with a known length.
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/compiled/res.zip"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$APP/AndroidManifest.xml" \
  -A "$APP/assets" \
  -0 zip \
  --java "$OUT/gen" \
  --min-sdk-version 24 \
  --target-sdk-version 35 \
  "$OUT/compiled/res.zip"

mapfile -t SOURCES < <(find "$OUT/gen" "$APP/java" -name '*.java' | sort)
"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM" -d "$OUT/classes" "${SOURCES[@]}"

mapfile -t CLASSES < <(find "$OUT/classes" -name '*.class' | sort)
"$BT/d8" --min-api 24 --lib "$PLATFORM" --output "$OUT/dex" "${CLASSES[@]}"

cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  "$JDK/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass octoclient -keypass octoclient \
    -alias octoclient -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=OctoClient Dev, O=OctoClient, C=DE" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:octoclient --key-pass pass:octoclient \
  --out "$APK" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$APK" | head -5
ls -lh "$APK"
