# Building Eldergen-Shattered-Realms APK in ACode (Android Mobile)

This project includes everything required to compile and sign the Android `.apk` and shared `.jar` on an Android device using **ACode** paired with **Termux**:

## Included Build & Signing Files
- **`debug.keystore`** (project root) — Pre-configured PKCS12 debug keystore referenced by `app/build.gradle.kts`:
  - **Alias**: `androiddebugkey`
  - **Store Password**: `android`
  - **Key Password**: `android`
- **`gradlew`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`** — Gradle wrapper pinned to the exact compatible Gradle version.
- **`shared/` module (`Protocol.java`)** — Pure Java 11 cross-platform protocol module (`:shared`).
- **`build-apk.sh`** — One-command helper script to test `:shared`, assemble the signed debug APK, and package the client JAR.

## Termux + ACode Setup Steps on Android
1. Open the project folder in **ACode** (or clone/extract into Termux storage, e.g. `~/Eldergen-Shattered-Realms`).
2. Inside Termux (or ACode's integrated terminal plugin), install Java 21 and Android SDK tools:
   ```bash
   pkg update && pkg upgrade -y
   pkg install -y openjdk-21 git wget unzip aapt2
   ```
3. Ensure an Android SDK directory (`platforms/android-36`, `build-tools/36.0.0`, `platform-tools`) is installed and export `ANDROID_SDK_ROOT`:
   ```bash
   export ANDROID_SDK_ROOT="$HOME/android-sdk"
   export ANDROID_HOME="$ANDROID_SDK_ROOT"
   ```
4. *(ARM64 Android only)* Point Gradle to Termux's native ARM64 `aapt2` binary so resource compilation runs natively on your phone:
   ```bash
   ./gradlew :shared:test :app:assembleDebug :app:packageClientJar -Pandroid.aapt2FromMavenOverride="$(which aapt2)"
   ```
   Or run the helper script:
   ```bash
   bash build-apk.sh -Pandroid.aapt2FromMavenOverride="$(which aapt2)"
   ```
5. Install the built APK from:
   `app/build/outputs/apk/debug/app-debug.apk`
