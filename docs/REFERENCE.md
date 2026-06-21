# Reference & porting notes

**Desktop Cel (macOS):** [github.com/MRJOHN5ON/cel](https://github.com/MRJOHN5ON/cel)

Android Cel is a native port of the same product — on-device background removal, no cloud. Behavior and model choices were aligned with the desktop app where practical.

## Latest release

**v1.5.3** — sideload APK: `output/Cel-1.5.3-release.apk` (ship via GitHub Releases, not committed to git)

## Models

Three rembg ONNX models (BiRefNet Lite default):

| ID | Name | Notes |
|----|------|-------|
| `birefnet-general-lite` | BiRefNet Lite | Default — best quality/speed balance |
| `isnet-general-use` | ISNet General | People, hair, fine edges |
| `u2net_human_seg` | U²-Net Human | Portraits |

BRIA RMBG was removed in v1.1.0 (memory/crash issues on device).

## Processing options

- **Tighten edges (1 px)** — erodes the mask inward to remove background fringe (on by default)
- **Feather edges (1 px)** — softens the cutout edge after tightening
- **Trim transparent borders** — crop to subject bounds

## Stack

- Kotlin + Jetpack Compose + Material 3
- ONNX Runtime Android (`com.microsoft.onnxruntime:onnxruntime-android`)
- Hilt, DataStore, Navigation Compose, Coil
- Foreground service for long-running removal jobs

## Intentional divergences from desktop

- No Python/rembg runtime — ONNX inference only
- No BRIA model on Android (stability)
- No batch mode in v1.5.x (single-image flow)
- Models downloaded on first launch, not bundled in APK

## Build

```bash
./gradlew assembleRelease
```

Output: `output/Cel-{versionName}-release.apk`

For Play Store distribution, create `keystore.properties` from `keystore.properties.example` and a release keystore.
