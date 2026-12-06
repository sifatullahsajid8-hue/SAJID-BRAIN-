# Test report

## Automated checks

- `./gradlew testDebugUnitTest assembleDebug`: **PASS** in the Android SDK 35 build container (JDK 21, Gradle 8.14.3).
- JVM unit tests: **6 passed, 0 failed** (4 brain-model tests and 2 existing quiz-scoring tests).
- Brain-model tests cover bundled GLB parsing, all 15 selectable IDs mapping to anatomy content, triangle ray picking, visibility-layer filtering, ray misses, and explicit rejection of an invalid GLB.
- Debug APK assembly: **PASS**. The resulting APK is 21,642,661 bytes; ZIP integrity and APK v2 signature verification passed.
- Bundled model: 5,007,360 bytes, 258,482 triangles, and 15 selectable region IDs.
- GitHub Actions: [push run 47619462208](https://github.com/sifatullahsajid8-hue/SAJID-BRAIN-/actions/runs/47619462208) and the associated PR check **PASS**. The `sajid-debug-apk` artifact was uploaded (21,117,597-byte artifact archive, 14-day retention); the downloaded 21,642,661-byte APK passed ZIP integrity and v2 signature checks.

## Device and interaction checks

No physical Android device is attached. An API 35 x86_64 emulator image was installed, but emulator startup failed because this environment does not grant the current user KVM access; forced software CPU emulation also exited before boot. APK installation, application launch, rendered appearance, rotation, pinch zoom, pan, camera presets, selection highlighting, screen-reader behavior, low-memory behavior, and returning from background have therefore **not** been device-verified.

Startup time, runtime memory, and frame rate have not been measured. Compile and unit-test success do not establish device runtime or visual verification.
