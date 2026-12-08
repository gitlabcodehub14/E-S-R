#!/usr/bin/env bash
set -euo pipefail

echo "=== Eldergen-Shattered-Realms APK & Client JAR Builder ==="

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java JDK not found. Install OpenJDK 21 (Termux: pkg install openjdk-21)."
  exit 1
fi

if [ -z "${ANDROID_SDK_ROOT:-}" ] && [ -z "${ANDROID_HOME:-}" ]; then
  echo "ERROR: ANDROID_SDK_ROOT / ANDROID_HOME is not set."
  echo "Set it to your Android SDK directory (e.g. export ANDROID_SDK_ROOT=\$HOME/android-sdk)."
  exit 1
fi

if [ ! -f "./debug.keystore" ]; then
  echo "ERROR: Missing ./debug.keystore in project root."
  exit 1
fi

chmod +x ./gradlew
./gradlew :shared:test :app:assembleDebug :app:packageClientJar "$@"

echo ""
echo "Build complete:"
echo "  APK: app/build/outputs/apk/debug/app-debug.apk"
echo "  JAR: app/build/libs/eldergen-client-1.0.jar"
