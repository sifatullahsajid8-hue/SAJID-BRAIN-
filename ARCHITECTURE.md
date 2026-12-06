# Architecture

## Application layers

- **UI:** Compose screens and navigation in `MainActivity.kt`; the dark theme is centralized in `ui/SajidTheme.kt`.
- **3D rendering:** `ui/BrainViewer.kt` hosts a lifecycle-aware OpenGL ES 2.0 `GLSurfaceView` in Compose. `ui/BrainGlbLoader.kt` reads the bundled static GLB 2.0 scene, validates its buffers/accessors, and resolves its named mesh nodes to `ui/BrainModel.kt` region metadata. Meshes are uploaded to GPU vertex/index buffers; the CPU copy is retained for picking. A ray is unprojected through the current camera and tested against visible mesh triangles, with per-mesh bounds as a broad phase. Selection highlights only the hit region.
- **3D model:** `app/src/main/assets/brain.glb` contains 15 BodyParts3D-derived region IDs. Surface and deep mesh visibility are separate; switching to internal meshes reveals only structures present in the asset. The GLB is built from the licensed BodyParts3D OBJ downloads by `tools/build_brain_asset.py`; source details, modifications, and attribution are in `ASSET_LICENSES.md`.
- **Camera and lifecycle:** Single-finger drag rotates, the Pan control switches drag behavior, and `ScaleGestureDetector` handles pinch zoom. Dedicated front/back/left/right/top/bottom views and reset update the same camera state. Multi-touch gestures cannot trigger picks or rotation. The view pauses/resumes with its lifecycle owner and preserves its EGL context on pause.
- **Educational content/domain:** immutable, bundled content models and quiz scoring in `data/NeuroscienceContent.kt`.
- **Persistence:** Room entities and DAO in `data/LocalData.kt` store notes, quiz attempts, bookmarks, and lesson completion. Preferences DataStore stores language and onboarding state. `SajidApplication` owns the lazily created database.

## Data flow and offline behavior

The content library is compiled into the app. Each selectable model ID maps to an entry in `data/NeuroscienceContent.kt`, whose location, functions, relationships, connections, and references are shown on selection. A Pashto anatomical name is displayed only when that entry has a verified translation; otherwise the English name is used. Compose observes Room and DataStore through Flow; user edits are made through suspend DAO and preference operations in coroutines. The app has no runtime network dependency, account, API, server, or cloud sync.

## Database evolution

The initial Room schema is version 1 and is exported under `app/schemas`. Future schema changes must increment the version and provide explicit migrations; destructive migration fallback is not enabled.

## Boundaries

This release is a single Android app module, not a fully split Clean Architecture/domain-module implementation. It does not include user profile authentication, cloud backup, full lesson prose, a clinically validated atlas, an actual mid-sagittal cut/slice, or localization of all scientific reference content. The viewer supports the bundled static GLB subset; it does not claim to be a general-purpose glTF renderer. The model's source is an adult-male anatomical CAD dataset, not a scan-derived specimen.
