# ViWeed for iPhone (not started)

The iPhone app comes after the Android app is validated. It must give the same results as Android for the same video,
so it reuses everything in `../shared/` instead of copying it:

| Reuse | From | How |
|---|---|---|
| Detector | `../shared/model/weed_yolo26s_960.pt` | Export to Core ML (ultralytics `format="coreml"`, 960 px input). Check against `../shared/model/MODEL_CONTRACT.md` and compare outputs with Android on the same fixed test frames. |
| Labels | `../shared/model/labels.txt` | Class 0 = dicot (broadleaf), 1 = monocot (grass). |
| Reference data | `../shared/reference-data/*.json` | Bundle the same files; keep the review fingerprint checks (`reviewedCatalogSha256` etc.). |
| Pre/post-processing | Android `ml/` (ModelInputPreprocessor, WeedModel NMS, WeedTrackCounter, WeedSizeEstimator, MotionHeight, UnderVineZone) | Port the logic, not the UI. Thresholds: score 0.10, NMS IoU 0.45 or 75% cover of the smaller box. |
| Saved data layout | Android `WeedDatabase.kt` (drives + weeds tables) | Same tables, so exports match. |

Platform specifics to plan: AVFoundation recording (portrait, the under-vine lines), Photos picker import, Core Motion
for phone tilt, and camera field of view from AVCaptureDevice.
