#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/data/data/com.termux/files/home/.suroot/android-sdk}}"

if [ -n "${ANDROID_PLATFORM:-}" ] && [ -f "$ANDROID_PLATFORM/android.jar" ]; then
    PLATFORM_DIR="$ANDROID_PLATFORM"
else
    PLATFORM_DIR=""
    for candidate in \
        "$SDK/platforms/android-37" \
        "$SDK/platforms/android-36" \
        "$SDK/platforms/android-35"; do
        if [ -f "$candidate/android.jar" ]; then
            PLATFORM_DIR="$candidate"
            break
        fi
    done
fi

if [ -z "$PLATFORM_DIR" ] || [ ! -f "$PLATFORM_DIR/android.jar" ]; then
    echo "Android platform not found under $SDK/platforms" >&2
    exit 1
fi
ANDROID_JAR="$PLATFORM_DIR/android.jar"

BT_VERSION="${BUILD_TOOLS_VERSION:-}"
if [ -z "$BT_VERSION" ]; then
    BT_VERSION="$(ls "$SDK/build-tools" | sort -V | tail -n1)"
fi
BT="$SDK/build-tools/$BT_VERSION"
if [ ! -x "$BT/aapt2" ]; then
    echo "Build tools not found at $BT" >&2
    exit 1
fi

MIN_SDK="${MIN_SDK:-26}"
TARGET_SDK="${TARGET_SDK:-36}"
ABI="${ABI:-arm64-v8a}"

VERSION_NAME="$(sed -n 's/^VERSION_NAME=//p' version.properties | head -n1)"
VERSION_CODE="$(sed -n 's/^VERSION_CODE=//p' version.properties | head -n1)"
VERSION_NAME="${VERSION_NAME:-1.0.0}"
VERSION_CODE="${VERSION_CODE:-1}"

for ENV_FILE in "$ROOT/env_DiskUsage" "$ROOT/env_diskusage"; do
    if [ -f "$ENV_FILE" ]; then
        set -a
        . "$ENV_FILE"
        set +a
        break
    fi
done

rm -rf "$ROOT/build"
mkdir -p "$ROOT/build/res" "$ROOT/build/gen" "$ROOT/build/classes" "$ROOT/build/dex"

echo "Compiling resources..."
"$BT/aapt2" compile --dir app/src/main/res -o build/res/compiled.zip

echo "Linking resources..."
sed -e "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VERSION_CODE\"/" \
    -e "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VERSION_NAME\"/" \
    app/src/main/AndroidManifest.xml > build/AndroidManifest.xml
"$BT/aapt2" link \
    -o build/app-unsigned.apk \
    -I "$ANDROID_JAR" \
    --manifest build/AndroidManifest.xml \
    -R build/res/compiled.zip \
    --java build/gen \
    --auto-add-overlay \
    --min-sdk-version "$MIN_SDK" \
    --target-sdk-version "$TARGET_SDK" \
    --version-code "$VERSION_CODE" \
    --version-name "$VERSION_NAME"

echo "Compiling Java..."
find app/src/main/java build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -Xlint:-options \
    -classpath "$ANDROID_JAR:libs/*" \
    -d build/classes \
    @build/sources.txt

echo "Dexing..."
mapfile -t CLASS_FILES < <(find build/classes -name '*.class')
"$BT/d8" --lib "$ANDROID_JAR" --min-api "$MIN_SDK" --output build/dex \
    "${CLASS_FILES[@]}"

( cd build/dex && zip -q ../app-unsigned.apk classes.dex )

if [ -d "app/src/main/jniLibs/$ABI" ]; then
    echo "Adding native libraries for $ABI only..."
    mkdir -p "build/apk-libs/lib/$ABI"
    cp -R "app/src/main/jniLibs/$ABI/." "build/apk-libs/lib/$ABI/"
    ( cd build/apk-libs && zip -qr ../app-unsigned.apk "lib/$ABI" )
fi

echo "Aligning..."
"$BT/zipalign" -f 4 build/app-unsigned.apk build/app-aligned.apk

KS_PATH="${KEYSTORE:-}"
case "$KS_PATH" in
    /*) ;;
    *) KS_PATH="$ROOT/$KS_PATH" ;;
esac
if [ -n "${KEYSTORE:-}" ] && [ -f "$KS_PATH" ] \
        && [ -n "${STORE_PASS:-}" ] && [ -n "${KEY_ALIAS:-}" ]; then
    echo "Signing with $KEYSTORE..."
    KEY_PASS="${KEY_PASS:-$STORE_PASS}"
    "$BT/apksigner" sign \
        --ks "$KS_PATH" \
        --ks-pass "pass:$STORE_PASS" \
        --key-pass "pass:$KEY_PASS" \
        --ks-key-alias "$KEY_ALIAS" \
        --out "build/DiskUsageX-$VERSION_NAME.apk" \
        build/app-aligned.apk
else
    echo "Signing with generated debug key..."
    DEBUG_KS="$ROOT/build/debug.keystore"
    if [ ! -f "$DEBUG_KS" ]; then
        keytool -genkeypair \
            -keystore "$DEBUG_KS" \
            -alias androiddebugkey \
            -storepass android \
            -keypass android \
            -keyalg RSA \
            -keysize 2048 \
            -validity 10000 \
            -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
    fi
    "$BT/apksigner" sign \
        --ks "$DEBUG_KS" \
        --ks-pass "pass:android" \
        --key-pass "pass:android" \
        --ks-key-alias androiddebugkey \
        --out "build/DiskUsageX-$VERSION_NAME.apk" \
        build/app-aligned.apk
fi

"$BT/apksigner" verify --print-certs "build/DiskUsageX-$VERSION_NAME.apk"
echo "Built build/DiskUsageX-$VERSION_NAME.apk"
