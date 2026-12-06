# Build status

See [TEST_REPORT.md](TEST_REPORT.md) for what was and was not verified.

- Debug build and unit tests: **PASS** (`testDebugUnitTest assembleDebug`).
- Unit tests: **6 passed, 0 failed**.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 21,642,661 bytes (20.64 MiB); APK archive integrity and v2 signature verified.
- Bundled brain model: 5,007,360 bytes, 258,482 triangles, 15 selectable anatomical region IDs.
- GitHub Actions: workflow file is configured in this working tree, but it is not present on the remote default branch; no remote run or uploaded artifact exists yet.
- Device install, launch, gestures, rendering, startup time, runtime memory, and frame rate: **not verified**.
- Release APK: not configured or verified; no production signing is claimed.
