---
name: weed-detection-mobile-app
description: Use this skill when building or planning the Paper_Weed mobile application for YOLO26 under-vine weed inspection from ATV-mounted phone video, especially Android-first development with a future iPhone/Core ML path. It covers model export, mobile model contracts, Android CameraX/video inference, row-level reports, monocot/dicot visualization, and keeping preprocessing/postprocessing consistent across platforms.
---

# Under-Vine Weed Inspection Mobile App

## Core Decision

Build Android first for ATV-mounted under-vine video inspection, but keep the model contract portable for iPhone.

Preferred first MVP:

1. Let the operator select operation mode: Record video, Import video, or Live detect.
2. Record or import under-vine video from a rear-mounted ATV phone.
3. Save vineyard block, row, timestamp, automatically captured phone/camera metadata, and optional GPS metadata.
4. Analyze the recorded video on-device now or later.
5. Sample portrait video frames, preserving orientation.
6. Prioritize the upper-frame target zone where weeds are expected.
7. Run YOLO26 inference and classify monocot/dicot weeds.
8. Reduce double counting across adjacent frames.
9. Generate a row-level report with annotated representative frames.
10. Save results locally.

Do not start with a large multi-screen app. Prove the record-now-analyze-later workflow first. Add live detection after recorded-video analysis is reliable.

## Project Files To Check First

- `docs/START_HERE.md`: product and implementation roadmap.
- `shared/model/MODEL_CONTRACT.md`: required model input/output details.
- `shared/model/labels.txt`: class labels.
- `shared/model/`: place exported `.onnx`, `.tflite`, or future Core ML files here.
- `shared/decision-support/weed_decision.py`: Python starter for weed size estimation and chemical database lookup.
- `android/`: place the Android app project here.

If the trained model file is missing, ask the user where the YOLO26 checkpoint is or help export it from the training environment.

## Model Workflow

Use this order unless the user gives a different model format:

1. Locate the trained YOLO26 checkpoint, usually `.pt`.
2. Export to ONNX.
3. Validate ONNX on desktop with fixed sample field images.
4. Use ONNX Runtime Mobile for the first Android MVP if export is clean.
5. Consider TensorFlow Lite only after ONNX works or if Android performance requires it.
6. Later convert from ONNX or the original checkpoint to Core ML for iPhone.

Always update `shared/model/MODEL_CONTRACT.md` after export. The contract must include input size, normalization, output tensor shape, confidence threshold, IoU threshold, NMS behavior, and labels.

## Android MVP Stack

Preferred stack:

- Kotlin.
- Android Studio.
- CameraX.
- Android recorded-video APIs or Media3.
- ONNX Runtime Mobile first.
- Minimum SDK 26 or newer unless the user has a stricter requirement.

Initial implementation order:

1. Create app shell.
2. Add model and labels as Android assets.
3. Add operation mode selector: Record video, Import video, and Live detect.
4. Add row scan form: height, tilt, block, row, operator notes, optional GPS.
5. Implement CameraX video recording or system video picker import.
6. Implement frame extraction/sampling from video.
7. Implement image preprocessing and model inference on sampled frames.
8. Implement YOLO postprocessing and NMS.
9. Add simple tracking or grouping to reduce duplicate detections across adjacent frames.
10. Draw boxes or masks on representative frames.
11. Save row report and metadata locally.
12. Wire the Live detect mode only after recorded-video analysis is correct.

## Cross-Platform Rules

Android and iPhone must match:

- Image resize and letterbox/padding.
- RGB/BGR ordering.
- Float or quantized input scaling.
- Confidence threshold.
- IoU threshold.
- NMS algorithm.
- Label order.
- Box coordinate conversion back to original image size.
- Size-estimation assumptions.
- Video frame sampling rate.
- Portrait orientation and upper-frame target zone.
- Phone model, camera ID, frame dimensions, and lens metadata when the device exposes them.
- Camera mount height, angle, and orientation.
- Detection tracking/deduplication method.

When detection differs between desktop, Android, and iPhone, inspect preprocessing and postprocessing before blaming the model.

## Field Product Priorities

Optimize for farm/field use:

- Offline operation.
- Fast capture-to-result feedback.
- Legible overlays outdoors.
- Minimal controls.
- Visible mode switch for Record video, Import video, and Live detect.
- Saved results with timestamp.
- Row-level reports for vineyard blocks.
- App-owned local storage for raw row videos, metadata, temporary frames, and reports.
- Optional GPS later, after detection works.
- Chemical suggestions only from verified local label/database entries.

Avoid account systems, cloud sync, dashboards, or live treatment automation in version 0.1 unless the user explicitly asks.

Record Video should save raw row videos to app-owned local phone storage first. Store block, row, height, tilt, orientation, camera/video metadata, and analysis status with the file. Do not automatically export raw videos to the public photo gallery; add explicit export/share/delete controls later.

Record Video should use the app's own CameraX preview rather than launching the external phone Camera app. Build camera-app-like controls inside the app: pinch or preset zoom, tap/focus lock, exposure adjustment, portrait recording, automatic metadata capture, and the under-vine target overlay.

## Weed Size And Chemical Support

The app may estimate weed area, height, and volume from under-vine video, then use monocot/dicot classification to query a chemical database.

Keep this as a separate decision-support layer:

1. Use detection masks when available; fallback to bounding boxes.
2. Convert pixels to centimeters with automatically captured camera metadata and ATV mount calibration.
3. Estimate height only when phone height/angle, reference geometry, or calibration data exists.
4. Estimate volume as approximate canopy area times height times a shape factor.
5. Query a verified database by crop, region, weed group, and size.

For imported videos, open the phone's system video picker so the operator can select from Photos, Gallery, or Files. Reuse the same first-page setup values for imported and recorded videos: height, tilt angle, block, row, and notes.

If calibration is incomplete, allow detection and row reports but mark volume as approximate or unavailable.

Do not invent herbicide products, rates, or legal recommendations. Chemical selection must come from approved labels, local regulations, crop restrictions, and expert-reviewed database rows.

## Validation Checklist

Before calling a version complete:

- The same test image produces comparable detections on desktop and Android.
- The same short test video produces repeatable row summaries.
- Bounding boxes or masks align correctly with the original image.
- Confidence values look plausible.
- Monocot/dicot labels are preserved correctly.
- Duplicate detections across adjacent frames are reduced.
- Inference time is measured and displayed or logged.
- The app works offline.
- The app handles no-detection images gracefully.

## If Tooling Is Missing

If Android Studio, Gradle, or Flutter are not available in the terminal, do not block. Create repo files, app plan, and model export scripts as needed, then tell the user what to install.

Use Android Studio-generated projects when possible instead of hand-writing a full Gradle Android project from scratch.
