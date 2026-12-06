# SAJID — Advanced 3D Neuroscience

SAJID is an offline-first native Android educational app (Kotlin, Jetpack Compose, Room, DataStore, and OpenGL ES 2.0). It includes an interactive, segmented 3D brain model, anatomy summaries, pathway outlines, a twelve-nerve reference, local notes, practice questions, and locally calculated learning activity.

## Current implementation status

The brain viewer now loads a real segmented anatomical CAD model from BodyParts3D. Fifteen region IDs have separate mesh-based picking and highlighting, including cortical lobes and supported deep structures; the surface and internal meshes can be shown separately. It is not a scan-derived or clinically validated atlas, and it does not provide a sagittal slice. Model licensing and conversion details are in [ASSET_LICENSES.md](ASSET_LICENSES.md). Full limitations and verification status are in [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md) and [BUILD_STATUS.md](BUILD_STATUS.md).

## Build

See [BUILD_GUIDE.md](BUILD_GUIDE.md). The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The configured GitHub Actions workflow is set to run JVM unit tests and assemble/upload this APK on pushes, pull requests, or manual dispatch; no remote run has yet been confirmed.

## Privacy and medical use

The app requests no network or other runtime permissions. Notes, bookmarks, quiz attempts, and lesson completion are stored on-device. Read [MEDICAL_DISCLAIMER.md](MEDICAL_DISCLAIMER.md) before using the educational content.

## Sources and licenses

The bundled 3D model is attributed BodyParts3D geometry under CC BY 4.0. Source details and modifications are listed in [ASSET_LICENSES.md](ASSET_LICENSES.md).
