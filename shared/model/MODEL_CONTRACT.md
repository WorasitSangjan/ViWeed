# YOLO26 Under-Vine Mobile Model Contract

Fill this in as soon as the trained model is exported. Android and iPhone should both follow this contract.

The target use case is under-vine weed inspection from a phone mounted on the rear of an ATV.

## Model Files

- Training checkpoint:
- ONNX export:
- Android model:
- Future iPhone/Core ML model:

## Classes

```text
0: dicot
1: monocot
```

Source of truth: `android_app/app/src/main/assets/models/weed_model_manifest.json` (`class_map`), which the
Android counter follows (class 0 counted as dicot). Corrected 2026-11-12; this file previously listed the
reverse order. Update this list if the model has more classes.

## Input

- Input tensor name:
- Input shape:
- Image size:
- Color order: RGB
- Normalization:
- Letterbox/padding:

## Output

- Output tensor name:
- Output shape:
- Box format:
- Confidence/objectness index:
- Class score index range:

## Postprocessing

- Confidence threshold:
- IoU threshold for NMS:
- Max detections:
- Frame-to-frame duplicate reduction:

## ATV Mount Calibration

- Phone mount location:
- Phone height from ground:
- Camera angle:
- Camera orientation:
- Approximate distance to under-vine strip:
- ATV speed range:
- Video resolution:
- Video frame rate:
- Frame sampling interval:
- Blur rejection rule:

## Weed Outline (Segmentation) Model

Optional second model used only for area: inside each detected box it marks which pixels are weed, replacing
the green-colour rule (which also counts grapes and vine leaves). Added 2026-11-12. Until a trained file is
bundled, the app keeps the colour rule and results do not change.

- Android file: `android_app/app/src/main/assets/models/weed_seg.tflite` (loaded by `MaskModel`; absent = colour rule)
- Training/export: `android_app/tools/train_weed_segmentation.py` (LR-ASPP MobileNetV3-Large, PyTorch -> LiteRT)
- Training crops: `android_app/tools/export_weed_crops.py`; labels are corrected outlines, 255 = weed, 0 = not weed
- Crop: detector box plus 15% of its width/height on each side, clipped to the frame (`SegmentationCropMargin`,
  `--margin 0.15`); left/top rounded down, right/bottom rounded up
- Input: `[1, S, S, 3]` float32, RGB, 0..1, the crop resized (stretched) to S x S; S = 256 by default.
  ImageNet mean/std normalisation is inside the model.
- Output: `[1, S, S, 1]` float32 weed probability 0..1; a pixel is weed when probability >= 0.5
- Overlapping boxes: each frame pixel is counted for one box only (highest detector confidence first)
- iPhone: export the same PyTorch model to Core ML with the same crop, input and threshold

## Size Estimation

- cm per pixel:
- Height estimation method:
- Volume shape factor:
- Calibration reference object:

## Test Videos And Images

Keep a few fixed under-vine ATV videos and representative frames here or referenced from the dataset. Use the same files to compare desktop, Android, and iPhone results.

```text
test_video_1:
test_video_2:
test_image_1:
test_image_2:
```
