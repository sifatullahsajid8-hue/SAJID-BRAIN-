# Build guide

## Requirements

- JDK 17 (the CI workflow uses Temurin 17)
- Android SDK platform 35 and Build Tools 35.0.0
- Android Gradle Plugin 8.10.1; the Gradle wrapper pins Gradle 8.14.3
- Android API 26 or newer for installation

## Build and test

From the repository root:

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Install on a connected device with:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The GitHub Actions workflow at `.github/workflows/android.yml` runs the unit test task and debug APK build, then uploads `sajid-debug-apk`. No signing keys are required for the debug APK. There is no configured release-signing pipeline or verified release APK.

For local builds, set `ANDROID_HOME` to the SDK installation. Gradle resolves AndroidX and Kotlin dependencies from Google Maven and Maven Central. Runtime functionality has no network dependency.
