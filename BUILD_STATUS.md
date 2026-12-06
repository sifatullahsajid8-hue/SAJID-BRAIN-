# Build status

See [TEST_REPORT.md](TEST_REPORT.md) for what was and was not verified.

- Debug build and unit tests: **PASS** (`testDebugUnitTest assembleDebug`).
- Unit tests: **6 passed, 0 failed**.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 21,642,661 bytes (20.64 MiB); APK archive integrity and v2 signature verified.
- Bundled brain model: 5,007,360 bytes, 258,482 triangles, 15 selectable anatomical region IDs.
- GitHub Actions: [run 47619462208](https://github.com/sifatullahsajid8-hue/SAJID-BRAIN-/actions/runs/47619462208) **PASS**; the `sajid-debug-apk` artifact was uploaded and is retained for 14 days. The downloaded APK is 21,642,661 bytes; archive integrity and v2 signature verified.
- Device install, launch, gestures, rendering, startup time, runtime memory, and frame rate: **not verified**.
- Release APK: not configured or verified; no production signing is claimed.
