<p align="center">
  <img src="./media/icon/app_icon.png" alt="Cel app icon" width="120" />
</p>

<h1 align="center">Cel</h1>

<p align="center">
  <strong>Local background removal for Android</strong><br>
  Pick a photo · get a transparent PNG · nothing leaves your phone
</p>

<p align="center">
  <a href="https://github.com/MRJOHN5ON/cel">macOS version</a>
  ·
  <img src="https://img.shields.io/badge/Android-8.0%2B-green?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Compose" />
  <img src="https://img.shields.io/badge/powered%20by-rembg-7C3AED?style=flat-square" alt="rembg" />
  <img src="https://img.shields.io/badge/privacy-local--only-28D7FF?style=flat-square" alt="Local only" />
  <img src="https://img.shields.io/badge/License-MIT-lightgrey?style=flat-square" alt="MIT" />
</p>

---

## What it is

Cel removes backgrounds from photos **entirely on your phone** — no cloud APIs, no credits, no subscription. Pick a portrait, product shot, or any image and save a full-resolution transparent PNG.

Named after the animation **cel** — a transparent layer with your subject on it. Powered by [rembg](https://github.com/danielgatis/rembg) ONNX models running locally via [ONNX Runtime](https://onnxruntime.ai/).

**Also on macOS:** [Cel for Mac](https://github.com/MRJOHN5ON/cel) — same idea, built for desktop.

**Latest release:** [v1.5.3](https://github.com/MRJOHN5ON/cel-android/releases/tag/v1.5.3) — download the APK from Releases, or build it yourself below.

## Examples

<p align="center">
  <img src="./media/screenshots/home.png" alt="Choose a photo" width="280" />
  &nbsp;&nbsp;
  <img src="./media/screenshots/setup.png" alt="Processing options — model and edge settings" width="280" />
</p>

<p align="center">
  <img src="./media/screenshots/compare.png" alt="Before and after — compare slider in Cel" width="560" />
</p>

<p align="center"><sub>Compare view · BiRefNet Lite · on-device</sub></p>

## Quick start (sideload)

1. Download **Cel-1.5.3-release.apk** from [Releases](https://github.com/MRJOHN5ON/cel-android/releases/tag/v1.5.3)
2. Open the APK on your phone and allow **Install unknown apps** when prompted
3. On first launch, download models over Wi‑Fi (~570 MB for all three)

After that, Cel works fully offline.

### Requirements

- Android 8.0+ (API 26)
- ~600 MB free storage for all models
- Wi‑Fi recommended for first-run model download

## Models

| Model | Best for | Size | Notes |
|-------|----------|------|-------|
| **BiRefNet Lite** *(default)* | General use, quality + speed | ~200 MB | Recommended starting point |
| **ISNet General** | People, hair, fine edges | ~170 MB | Great for portraits and detail |
| **U2Net Human** | Full-body portraits | ~168 MB | Optimized for human subjects |

Switch models on the setup screen before processing, or **Try another model** on the results screen to rerun.

BRIA RMBG is not included on Android (memory/stability on mobile). See the [macOS app](https://github.com/MRJOHN5ON/cel) if you need it on desktop.

## How to use

1. **Choose a photo** — tap the drop zone or pick from your gallery (JPG, PNG, WEBP)
2. **Pick your model** — BiRefNet Lite is the default
3. **Remove Background** — wait for the progress screen (large images can take a minute)
4. **Preview** — compare side-by-side or with the slider
5. **Save or Share** — export PNG or JPG to your gallery or another app

## Tips & tricks

- **Leftover background fringe** — turn on **Tighten edges (1 px)** (on by default). Pulls the cutout slightly inward.
- **Softer edges** — **Feather edges (1 px)** softens the cutout after tightening. Turn off for a harder cut.
- **Trim borders** — enable **Trim transparent borders** to crop empty space around the result.
- **Try another model** — ISNet General for hair and fine edges; U2Net Human for full-body portraits.
- **Low-res warning** — if the source looks tiny or heavily compressed, Cel flags it before you process.
- **Dark mode** — follows system theme; change in Settings.

## Build from source

```bash
git clone https://github.com/MRJOHN5ON/cel-android.git
cd cel-android
./gradlew assembleRelease
```

Output: `output/Cel-{version}-release.apk`

For Play Store signing, copy `keystore.properties.example` → `keystore.properties` and create a release keystore with `keytool`. Never commit signing secrets — they're gitignored.

Porting notes: [docs/REFERENCE.md](docs/REFERENCE.md)

## Project structure

```
├── app/src/main/java/com/cel/bg/
│   ├── ui/              # Compose screens & components
│   ├── ml/              # ONNX inference & mask post-processing
│   ├── data/            # Model cache, settings, downloads
│   ├── domain/          # Use cases
│   └── processing/      # Foreground service for long jobs
├── media/               # README icon & screenshots
├── docs/REFERENCE.md
└── output/              # Release APK (gitignored — ship via Releases)
```

## Options reference

| Option | Default | Notes |
|--------|---------|-------|
| Model | BiRefNet Lite | Also: ISNet General, U2Net Human |
| Tighten edges (1 px) | On | Erodes mask inward to remove background fringe |
| Feather edges (1 px) | On | Softens the cutout edge |
| Trim transparent borders | Off | Crops to subject bounds |
| Export format | PNG | JPG with white background also available |

## Privacy

Photos stay on your device. Cel does not upload images, track you, or require an account. The only network calls are model downloads from public rembg release URLs.

## License

Cel is MIT licensed — see [LICENSE](LICENSE).

Third-party libraries and ML models are credited in the in-app **About & licenses** screen. Model weights come from [rembg](https://github.com/danielgatis/rembg) (MIT). ONNX Runtime is MIT. BiRefNet, ISNet, and U²-Net models are Apache 2.0.
