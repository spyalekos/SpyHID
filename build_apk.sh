#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="/usr/lib/jvm/java-17-openjdk-amd64"
export ANDROID_HOME="/home/user/Android/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

BUILD_TYPE="debug"
if [[ "${1:-}" == "--release" ]]; then
    BUILD_TYPE="release"
fi

if [[ -x "./gradlew" ]]; then
    GRADLE_BIN="./gradlew"
else
    GRADLE_BIN="$(find "$HOME/.gradle/wrapper/dists/gradle-8.14-bin" -maxdepth 5 -path '*/bin/gradle' 2>/dev/null | head -n1 || true)"
    if [[ -z "$GRADLE_BIN" ]]; then
        GRADLE_BIN="$(command -v gradle || true)"
    fi
fi

if [[ -z "$GRADLE_BIN" ]]; then
    echo "Error: Neither ./gradlew nor cached Gradle 8.14 found." >&2
    exit 1
fi

echo "Using Gradle: $GRADLE_BIN ($BUILD_TYPE)"
if [[ "$BUILD_TYPE" == "release" ]]; then
    TASK="assembleRelease"
    SRC_APK="app/build/outputs/apk/release/app-release.apk"
else
    TASK="assembleDebug"
    SRC_APK="app/build/outputs/apk/debug/app-debug.apk"
fi

"$GRADLE_BIN" "$TASK" \
    --no-daemon \
    --max-workers=1 \
    -Dorg.gradle.jvmargs="-Xmx768m -XX:+UseSerialGC"

mkdir -p build/apk
if [[ -f "$SRC_APK" ]]; then
    cp "$SRC_APK" build/apk/SpyHID.apk
    ls -lh build/apk/SpyHID.apk
else
    echo "Error: Expected APK not found at $SRC_APK" >&2
    exit 1
fi
