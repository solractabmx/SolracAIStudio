# Solrac AI Studio

Open-source Android application for coordinating local AI engines for audiovisual production.

## Current status: foundation / prototype

The repository starts with a Kotlin + Jetpack Compose Android application shell. It is intentionally modular: model weights are not bundled into the APK.

### Planned capabilities
- Separate workspaces for text, image, video and voice.
- Model catalog with verified source URLs, licenses, sizes, hashes and device requirements.
- Model download, installation, testing and removal.
- Individual engine tests and multi-engine workflow tests.
- Shared project memory and an orchestrator for script/scene continuity.
- Timeline editing and local video export.

### Current implementation
- Android app skeleton and navigation.
- Demonstration model catalog (not downloadable yet).
- Private-storage HTTPS downloader with optional SHA-256 verification.
- Initial screens for workspaces, synchronization and test bench.
- Local production-project manager with separate production bibles.
- JSON backup export/import for text and project data, plus ZIP archive export/import including character and scene reference images.
- Per-project character manager with appearance, personality, wardrobe, voice, continuity notes and a private gallery image reference (up to 15 MB per image).
- Per-project scene manager with descriptions, dialogue, a private gallery image reference, production status and direct links to character records.
- Version 3 JSON backups include the production bible, character records and scenes; imports remap character IDs so scene links remain valid. Version 1 and 2 JSON backups remain supported. ZIP archives package the project JSON and image references; imported media is copied into the app's private storage. JSON backups intentionally remain text-only.

**Important:** no inference engine is wired yet. A model name in the demo catalog is not a promise of Android compatibility. Download entries will only be enabled after verifying the exact artifact, official source, license, checksum, runtime and device requirements.

## Build
- JDK 17
- Android SDK 35
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21

Open this repository as a Gradle project in Android Studio or a compatible IDE such as CodeAssist.

## Package
`com.solrac.aistudio`

## Open source and contributions
The project is licensed under Apache-2.0. Contributions are welcome. Please include device details, Android version, logs and reproduction steps when reporting runtime issues.

## Roadmap
1. Verified remote model catalog and robust download manager.
2. Device compatibility checks and model inventory.
3. Real local text and Piper voice adapters.
4. Project memory, scene planning, project backup/restore and orchestration.
5. Image/video engines, timeline and MP4 export.
