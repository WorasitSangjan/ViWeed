# ViWeed

Under-vine weed inspection from ATV-mounted phone video. A phone on the rear of an ATV records the under-vine strip;
the app detects weeds on the phone (YOLO26s, grass/monocot vs broadleaf/dicot), counts them along the row, estimates
weed area, cover and (experimentally) height and volume, and shows label-based herbicide references. Offline, on-device.

Android first; iPhone later from the same model and reference data.

## Layout

| Folder | What it holds | In git |
|---|---|---|
| `android/` | Android app (Kotlin, Jetpack Compose, CameraX, LiteRT). Open this folder in Android Studio. Also `tools/` (Python, in `model/`, `validation/`, `research/`; see `tools/README.md`) and `scripts/` (Node: reference-catalog checks). App code map: `android/app/README.md`. Project notes in `android/docs/` (start with `PROJECT_FOLLOW_UPS.md`). | yes |
| `ios/` | Future iPhone app. See `ios/README.md` for what it must reuse. | yes |
| `shared/model/` | Model contract, labels, and the source weights (`weed_yolo26s_960.pt`) that every phone model is exported from. | yes |
| `shared/reference-data/` | Herbicide label references, vineyard scenarios and guidance text (JSON). The Android app packages these as assets; the iPhone app must use the same files. Fingerprinted: do not edit reviewed text by hand. | yes |
| `shared/reference-sources/` | The herbicide recommendation matrix (.xlsx) the rules were built from. | yes |
| `shared/decision-support/` | Python starter for weed size and chemical lookup. | yes |
| `docs/` | Project roadmap (`START_HERE.md`) and workflow (`SKILL.md`). | yes |
| `data/` | Shortcut to the local data folder (`~/Desktop/Paper_ViWeed/data`): field videos (`videos/`), images, detector and segmentation labelling sets, YOLO training runs. About 130 GB. On another computer, create this shortcut (or folder) yourself. | **no** (local only) |
| `research/` | Shortcut to `~/Desktop/Paper_ViWeed/research`: papers, meetings, poster, manuscript, old screenshots. | **no** (local only) |

`AGENTS.md` is the guide for coding agents working in this repo.

## Build the Android app

```
cd android
./gradlew :app:assembleDebug        # needs JDK 17+ (Android Studio's JBR works) and the Android SDK
```

## Python tools

```
cd android
uv venv .model-export-venv --python 3.11
uv pip install --python .model-export-venv/bin/python -r tools/requirements.txt
.model-export-venv/bin/python tools/model/find_hard_frames.py --help
```

Tool defaults read the source weights from `../shared/model/` and data from `../data/`.
