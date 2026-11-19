# Paper_Weed Agent Guide

## Project Goal

Build a phone application for YOLO26 under-vine weed inspection. The plan is Android first, with iPhone support later.

The mobile app should support a vineyard operator who mounts a phone on the rear of an ATV, records under-vine video while driving vineyard rows, and analyzes the video on the phone either immediately or later. Keep the first version small and practical.

The detector should separate weeds into monocot and dicot classes. Later decision support may estimate weed size/volume and query a verified chemical database.

## Current Decision

Native Android app (built and running; updated 2026-11-16):

- Kotlin, Jetpack Compose, Android Studio.
- Recording opens the phone's own camera app (Super Steady); the earlier in-app CameraX camera was removed. Videos can also be imported with the system video picker.
- Automatic phone/camera metadata capture; camera tilt typed in setup, camera height from the paper reference.
- LiteRT (TensorFlow Lite format) model, on-device; keep the export portable so iPhone can use Core ML.
- Offline operation.
- Monocot/dicot output.
- Row-level reports.
- Portrait video with an upper-frame under-vine target zone.

Keep the model path portable so a future iPhone version can use Core ML.

## Important Files

Repository layout (reorganised 2026-11-13; see `README.md`):

- `android/`: the Android app (Gradle project; open in Android Studio), Python `tools/` (model/, validation/, research/), Node `scripts/`, and project notes in `android/docs/` (`PROJECT_FOLLOW_UPS.md` is the running log).
- `ios/README.md`: plan for the future iPhone app and what it must reuse from `shared/`.
- `shared/model/`: `MODEL_CONTRACT.md`, `labels.txt`, and the source weights `weed_yolo26s_960.pt` (every phone model is exported from it).
- `shared/reference-data/`: herbicide label references, vineyard scenarios and guidance JSON. Packaged into the Android app from here. Review-fingerprinted: never edit reviewed wording by hand (the catalog then refuses to load).
- `shared/reference-sources/`: the herbicide recommendation matrix (.xlsx).
- `shared/decision-support/weed_decision.py`: Python starter for weed size estimation and chemical candidate lookup.
- `docs/START_HERE.md`: high-level roadmap. `docs/SKILL.md`: reusable workflow.
- `data/` (not in git): field videos (`data/videos/Weed_VDO_*`), images, `detector_data/`, `segmentation_data/`, YOLO `training_runs/`.
- `research/` (not in git): papers, meetings, poster, manuscript.

## Current Workspace State

As of 2026-11-16:

- The Android app (ViWeed) is built and runs on the user's phone: YOLO26s detector (LiteRT), tracking and counting, area, experimental motion-height volume, under-vine zone lines, Room database storage, label-based herbicide references (checked against EPA labels and CDMS).
- The trained checkpoint is `shared/model/weed_yolo26s_960.pt`; its training runs are in `data/training_runs/`.
- Build with `android/gradlew` using Android Studio's JBR as JAVA_HOME. Python tools use `android/.model-export-venv` (rebuild from `android/tools/requirements.txt`).
- Keep `data/` and `research/` out of git; keep shared files in `shared/`, not copied into a platform folder.

Check again before acting, because the user may add files later.

## How To Proceed

Steps 1-10 are done (the model ships as LiteRT, not ONNX); this list is the original plan, kept for order.

1. Find or ask for the trained YOLO26 model checkpoint.
2. Export the model for the phone (now LiteRT via `android/tools/model/export_mobile_candidate.py`).
3. Fill in `shared/model/MODEL_CONTRACT.md`.
4. Validate the phone model on desktop with fixed sample images.
5. Create the Android app under `android/`.
6. Build the operation mode selector first: Record video, Import video, and Live detect.
7. Build recorded-video capture/import.
8. Extract or sample frames from video and run still-frame inference.
9. Add duplicate-reduction across adjacent frames.
10. Draw detections on representative frames and save row reports.
11. Add size estimation and database-driven chemical candidates after detection is reliable.
12. Only then consider live detection, GPS mapping, cloud sync, or iPhone.

## Product Scope For Version 0.1

Include:

- Camera capture or image selection.
- Under-vine video recording or import.
- Mode selector showing Record video, Import video, and Live detect.
- Weed detection from sampled video frames.
- Monocot/dicot classification.
- Annotated result.
- Confidence and inference time.
- Local row report saving.
- App-owned local storage for raw row videos, metadata, temporary analysis frames, and reports.

For Import Video, use the phone's system video picker so the operator can choose from Photos, Gallery, or Files. Use first-page setup values plus automatic camera/video metadata and model masks or boxes for later weed size and volume estimation.

For Record Video, save raw row videos inside app-owned local phone storage first. Do not automatically place raw videos in the public gallery; add explicit export/share/delete controls later.

Defer:

- Cloud account/login.
- Dashboard.
- Treatment recommendations.
- Live video detection.
- iPhone app.
- Cross-platform rewrite.

Treatment recommendations should move from "deferred" to "included" only when a verified product/rate database is available.

## Engineering Rules

- App code map: `android/app/README.md` (folders data/, reference/, guidance/, measure/, capture/, ml/, ui/). Saves go
  through `data/ViWeedStorage` (Room database viweed.db), settings through `data/AppSettings`, reference files through
  `reference/ReferenceData`; screens never read files or the database directly.
- Screen styling follows `DESIGN.md` and `ui/AppStyle.kt` (VisualStandardsTest enforces it). Text shown to users is
  simple, short and plain; every shown fact has a source link.
- Reference files in `shared/reference-data` are fingerprinted; reseal only after a source check
  (`android/scripts/seal-*.mjs`).

- Keep Android and future iPhone behavior aligned through the model contract.
- Do not assume a single universal camera frame; use device camera metadata and user-entered height/tilt calibration.
- Preserve portrait video orientation and account for the upper-frame target zone during analysis.
- Treat preprocessing and postprocessing as part of the model, not app decoration.
- Use fixed test images to compare desktop and phone outputs.
- Do not hardcode herbicide recommendations; use verified label/database rows.
- Prefer simple, reliable field workflow over polished but untested features.
- Do not overwrite user data, model files, videos, or extracted frames.
