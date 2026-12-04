<p align="left">
  <img src="android/branding/ViWeed_Android_Adaptive_Icon_Package/ViWeed_icon_256.png" alt="ViWeed logo" width="110" />
</p>

# ViWeed

![License](https://img.shields.io/badge/License-MIT-blue.svg)
![Open Source](https://img.shields.io/badge/Open%20Source-Yes-brightgreen.svg)
![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS%20(planned)-lightgrey.svg)
![Deep Learning](https://img.shields.io/badge/Deep%20Learning-YOLO26s%20%7C%20LiteRT-orange.svg)
![Inference](https://img.shields.io/badge/Inference-Offline%20On--Device-skyblue.svg)
![Research](https://img.shields.io/badge/Research-USDA--ARS%20%7C%20WSU-navy.svg)

**Under-vine weed detection and herbicide decision support in vineyards — offline, on your phone.** *(Pronounced "Vine-Weed")*

Mount a smartphone on the rear of an ATV to record under-vine video during routine vineyard passes. ViWeed runs entirely on-device with no internet required:

- **Detect:** GPU-accelerated YOLO26s (LiteRT) detects under-vine weeds and separates grass (monocot) from broadleaf (dicot) (`mAP50 ≈ 0.72` on held-out field images).
- **Measure:** Tracks and counts each weed once along the row, estimating weed area, percent ground cover, and an experimental volume indicator against your own monitoring limit.
- **Decide:** Lists label-linked active-ingredient references (19 ingredients tied to US EPA label sections, with CA, OR, and WA checks) — decision support only, never a product or rate prescription.

Android is built and running; iPhone (Core ML) is planned from the same model and reference data, with Google Play and Apple App Store releases planned upon completion.

## Watch an App Demo

See how ViWeed works from a row video to spray guidance (2 min 8 sec): Setup, Capture, on-device Video detection, and Analysis with weed counts, area, cover, and herbicide options.

https://github.com/user-attachments/assets/b26c7e5b-f816-44a6-b1f9-0612b8ffc0ae

## Workflow

1. **Setup** — One-time mounting guide, camera height and tilt, row length, and phone field of view.
2. **Capture** — Record a row with the phone camera (Super Steady recommended) or import an existing video.
3. **Video** — Run offline on-device detection (Quick 3 fps, Standard 5 fps, or Thorough 8 fps) with tracking and single-count playback.
4. **Analysis** — Review monocot/dicot counts, weed area, percent cover, your weed area limit, and label-linked herbicide references.

## Layout

| Folder | What it holds | In git |
|---|---|---|
| `android/` | Android app (Kotlin, Jetpack Compose, LiteRT). Open this folder in Android Studio. Also `tools/` (Python, in `model/`, `validation/`, `research/`; see `tools/README.md`) and `scripts/` (Node: reference-catalog checks). App code map: `android/app/README.md`. Project notes in `android/docs/` (start with `PROJECT_FOLLOW_UPS.md`). | yes |
| `ios/` | Future iPhone app (Core ML). See `ios/README.md` for what it must reuse. | yes |
| `shared/model/` | Model contract, labels, and the source weights (`weed_yolo26s_960.pt`) that every phone model is exported from. | yes |
| `shared/reference-data/` | Herbicide label references, vineyard scenarios and guidance text (JSON). Packaged as app assets; fingerprinted (do not edit reviewed text by hand). | yes |
| `shared/reference-sources/` | Herbicide recommendation matrix (`.xlsx`) the rules were built from. | yes |
| `shared/decision-support/` | Python starter for weed size and chemical lookup. | yes |
| `docs/` | Project roadmap (`START_HERE.md`) and workflow (`SKILL.md`). | yes |
| `data/` | Local symlink to `~/Desktop/Paper_ViWeed/data` (field videos, images, labels, YOLO runs). | **no** (local only) |
| `research/` | Local symlink to `~/Desktop/Paper_ViWeed/research` (papers, meetings, poster, manuscript). | **no** (local only) |

`AGENTS.md` is the guide for coding agents working in this repo.

## Build the Android App

```bash
cd android
./gradlew :app:assembleDebug        # needs JDK 17+ (Android Studio's JBR works) and the Android SDK
```

## Python Tools

```bash
cd android
uv venv .model-export-venv --python 3.11
uv pip install --python .model-export-venv/bin/python -r tools/requirements.txt
.model-export-venv/bin/python tools/model/find_hard_frames.py --help
```

Tool defaults read the source weights from `../shared/model/` and data from `../data/`.

## Authors

- Worasit Sangjan
- Rui Liu
- Devin A. Rippner

*USDA-ARS Horticultural Crops Production and Genetic Improvement Research Unit (HCPGIRU), Prosser, WA · Washington State University*

> **Disclaimer:** Herbicide references are for decision support only. Always verify the current EPA label, state registration, weed species and growth stage, PHI, REI, and PPE before any application.

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
