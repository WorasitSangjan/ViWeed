# Under-Vine Weed Inspection Mobile App: Start Here

> Status 2026-11-16: the Android app is built. It uses a LiteRT model (not ONNX), records with the phone's camera app (not CameraX) and keeps saves in a Room database. The plan below is the original roadmap; for the current code see `android/app/README.md` and `AGENTS.md`.

## Recommended Path

Build Android first for ATV-mounted under-vine inspection, but keep the model and app logic portable so iPhone can follow without redesigning everything.

The first milestone should be a small Android MVP for vineyard operators:

1. Select the operation mode: Record video, Import video, or Live detect.
2. Mount the phone at the rear of the ATV.
3. Enter or confirm block, row, timestamp, and optional GPS metadata.
4. Start a row scan and record under-vine video, or choose an existing video.
5. Save recorded row video inside the app's local phone storage.
6. Analyze the recorded video on the phone, either immediately or later.
7. Run YOLO26 on sampled frames and separate monocot/dicot weeds.
8. Avoid double counting the same weed across nearby frames.
9. Show weed type, confidence, estimated size/volume, and row summary.
10. Save the report for field review.

Live detection can come later. The first reliable workflow should be **record now, analyze later**.

## Why Android First

- Easier field testing with APK installs.
- Faster iteration around camera and local model inference.
- Lower friction before publishing.
- A good place to validate whether YOLO26 is accurate enough on ATV-mounted under-vine video.

## Keep iPhone In Mind

Use a shared model contract from the beginning:

- Phone/camera metadata captured automatically.
- Portrait video orientation.
- Upper-frame target zone for under-vine weeds.
- Input image size.
- Color format, usually RGB.
- Normalization values.
- Output tensor shape.
- Confidence threshold.
- NMS settings.
- Class labels.
- Size-estimation assumptions.
- Phone mount height and angle.
- Video sampling rate.
- Tracking/deduplication assumptions.

Android and iPhone must use the same preprocessing and postprocessing rules, otherwise the same model can behave differently on each phone.

The default recording assumption is portrait phone video from the rear ATV mount, with the most useful under-vine weed area appearing in the upper part of the frame.

## Model Export Plan

Start from the trained YOLO26 model file, usually a `.pt` or similar training checkpoint.

Recommended export flow:

1. Export YOLO26 to ONNX.
2. Test ONNX inference on desktop with sample field images.
3. Convert or run on Android:
   - Option A: ONNX Runtime Mobile.
   - Option B: TensorFlow Lite, if conversion works cleanly.
4. Later convert to Core ML for iPhone.

For the first Android MVP, ONNX Runtime Mobile is often the easiest if the ONNX export is clean. TensorFlow Lite can be faster on some phones, but conversion can take more debugging.

## Android App Technology Choice

Recommended for this project:

- Kotlin
- Android Studio
- CameraX
- Media3 or Android video APIs for recorded video handling
- ONNX Runtime Mobile or TensorFlow Lite

This gives the best control over camera, video files, image buffers, and inference performance.

Record Video opens the phone's own camera app (Super Steady; user decision 2026-11-14). The in-app CameraX screen was removed. Under-vine lines are set per video in Detection setup.

Flutter is still a good later option if sharing UI code becomes more important than low-level camera/model control.

## Folder Plan

Current structure (2026-11-13; details in `../README.md`):

```text
android/            Android app, tools/, scripts/, docs/
ios/                future iPhone app (README only)
shared/model/       MODEL_CONTRACT.md, labels.txt, weed_yolo26s_960.pt
shared/reference-data/   herbicide / scenario / guidance JSON used by both apps
docs/               this roadmap and SKILL.md
data/, research/    local only, not in git
```

## Immediate Next Steps

1. Install Android Studio.
2. Create a new Android project:
   - Template: Empty Activity
   - Language: Kotlin
   - Minimum SDK: 26 or newer
   - Name: WeedDetector
3. Export the YOLO26 model to ONNX.
4. Add short under-vine ATV video clips from the dataset.
5. Build recorded-video import/record flow first.
6. Sample frames from video and run still-frame inference.
7. Add row-level report generation.
8. Add live preview detection only after recorded-video analysis is correct.

## First MVP Screens

- Row scan screen: camera preview, block/row fields, mode selector, start/stop video recording.
- Analyze screen: selected video from the phone video picker, processing progress, sampled-frame count.
- Report screen: row summary, monocot/dicot counts, estimated weed volume, chemical candidates.
- History screen: saved row reports.

Avoid extra screens until recorded-video detection works reliably.

The scan screen should show both modes from the beginning:

- Record video: phase 1 default, records the row and analyzes later.
- Live detect: phase 2 mode, visible in the UI so users understand the future workflow.
- Import video: lets the operator choose an existing row video from the phone video picker, such as Photos, Gallery, or Files.

## Operator Workflow

1. Select operation mode.
2. Confirm ATV phone mount and camera view.
3. Select vineyard block and row.
4. Start row recording, start live detection, or import a saved video.
5. Drive the ATV through the row if recording or detecting live.
6. Analyze sampled frames on the phone.
7. Review the row report.
8. Save the report and move to the next row.

## ATV Mount And Calibration

Use a consistent rear ATV phone mount. The app should capture available camera metadata automatically. The grower only needs to enter the physical setup values:

- Phone height from ground.
- Camera angle.
- Camera orientation.
- Approximate distance to under-vine strip.
- ATV speed range.
- Video frame rate and resolution.

This calibration is important for estimating weed height and volume. Detection can run without full calibration, but volume should be marked approximate or unavailable until height, tilt, and camera metadata are available. If the phone or mount changes, repeat calibration.

Volume estimation should combine the first-page setup values, automatic phone/video metadata, and model output:

- Setup page: height, tilt angle, block, row, and notes.
- Automatic data: camera metadata, frame size, orientation, and video properties when available.
- Model output: monocot/dicot class plus segmentation mask area or bounding box area.

## Video Analysis Rules

Recorded-video analysis should:

1. Sample frames at a fixed interval or distance interval.
2. Skip blurry frames when possible.
3. Prioritize the upper-frame target zone where under-vine weeds usually appear.
4. Run monocot/dicot detection per sampled frame.
5. Track or group detections across adjacent frames to reduce double counting.
6. Summarize results by block and row.
7. Store representative annotated frames, not necessarily every frame.

Recorded videos should be stored as app-owned local data first, not automatically mixed into the phone photo gallery. Keep metadata beside each raw video: block, row, height, tilt, camera/video metadata, created time, and analysis status. Later, add explicit export/share and delete-after-analysis options for storage control.

## Size And Chemical Decision Support

The model should classify weeds as `monocot` and `dicot`.

After detection works, add a decision-support layer:

1. Estimate weed canopy area from the detection mask or bounding box.
2. Estimate height using camera calibration, a reference object, fixed camera mount, or known camera geometry.
3. Estimate approximate weed volume from area and height.
4. Query a verified chemical database by crop, region, weed type, and weed size.
5. Show candidate product information and label notes.

Python starter code is available in `shared/decision-support/weed_decision.py`.

Do not hardcode chemical recommendations in the app. Product choice and rate must come from a verified database based on approved labels, local regulations, crop restrictions, and expert guidance.

## Interface Prototype

The early web prototype was retired on 2026-11-13; the Android app in `android/` replaces it.

Use it to review the basic workflow before the model is ready:

- ATV row scan screen.
- Mock under-vine video report screen.
- Saved row history screen.


## Success Criteria For Version 0.1

- Runs fully offline.
- Records or imports an under-vine ATV video.
- Detects weeds from sampled video frames.
- Separates monocot and dicot detections.
- Shows boxes or masks in the correct position.
- Reduces double counting across adjacent video frames.
- Saves a row-level report locally.
