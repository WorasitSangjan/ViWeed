# Feature motion counting (v18)

Historical v18 implementation/fixtures. Current v19 adds verified provisional
motion bridges and broken-chain gap rejection after a user review; see
[targeted counting correction](COUNTING_USER_REVIEW_20261013.md). The historical
measurements below are retained rather than replaced.

Later 2026-10-14: current Fast/Standard/High sampling is approximately 3/5/8 fps.
The model confidence and v19 association algorithm are unchanged. The historical
reviewed 3-fps full-source fixture now runs with Fast, which preserves its old
sample schedule; the replay test uses fixed original timestamps. New-rate smoke
checks do not establish whole-row counting accuracy. See
SETUP_UNITS_QUALITY_20261014.md. The v18 rates/timings below are historical.

The detector remains YOLO26s-960 with confidence threshold 0.10. Fast, Standard,
and High retain their existing inference schedules. Counting now predicts a
weed's image position from measured feature motion between detector samples.

## Implementation

- OpenCV 4.12 pyramidal Lucas-Kanade optical flow runs on frames whose longest
  side is 480 pixels. Intermediate samples are at most 100 ms apart.
- Tracking now decodes the source sequentially with MediaExtractor/MediaCodec,
  rather than seeking and decoding the same compressed sections for every
  intermediate sample. Only selected frames' luminance planes are downsampled;
  video rotation and image crop/strides are respected. Devices without readable
  decoder images fall back to the previous extraction method and log a warning.
- Forward/backward consistency and photometric error reject unreliable points.
- Local points near a weed predict its movement; a RANSAC camera transform is
  a fallback when enough inliers span the image.
- Matching uses the motion-predicted box. A similar green color cannot override
  a contradictory position when the motion chain is available.
- v18 handles partial/full-plant box changes in consecutive detector frames:
  when the centre gate fails, at least 55% of the smaller motion-predicted/current
  box must overlap, IoU must be at least 0.10, and the area ratio must be
  0.15-0.65 with the same class. This exception is unavailable across missed
  detector samples or a broken motion chain. Nearby boxes with weak overlap
  remain separate. The sequential reader from v17 is unchanged.
- A track leaving the image is retired. A failed motion chain cannot be restored
  merely because later frames have good features.
- Each physical track contributes one count and its existing representative
  area/volume estimate. This change does not improve model recall or replace
  the estimated green-area mask.
- A `_tracking.jsonl` companion to each new detected video records timestamps,
  box coordinates, assigned IDs, new-track flags, motion predictions, and
  per-stage decode/tracking/inference/counting/export times.

## Reviewed real-video fixture

Source: `Weed_VDO_5/20250801_083355.mp4`.
Reference: `scan_20261008_235510.mp4`, 250 sampled frames (zero-based indexes below).

| Frames | Manually reviewed identity | Expected unique counts |
| --- | --- | --- |
| 90, 91, 92 | The same weed moves from left to right | 1 |
| 93, 94 | A second weed farther up the image | 1 additional |

The on-phone replay uses the original video and fixed boxes recovered from the
reference detector output. It asserts that these two weeds have exactly two
IDs, and repeats the check after withholding detection frame 91. This evaluates
association separately from model inference.

A second replay covers one reviewed plant at source 14.647-15.645 seconds
(frames 45-48 in `scan_20261009_142313.mp4`). The old centre-only gate split
frames 45 and 46 into IDs 13 and 14 when the detector box expanded from a partial
plant to a much larger box. The replay requires all four observations to keep
one ID. Unit fixtures also cover the smaller-box split at frames 41-42 and
ensure a nearby, weakly overlapping plant cannot claim an ID.

An additional on-phone test runs the actual detector and annotated-video writer
on a short, losslessly remuxed source section at all three qualities. It preserves
video rotation, checks ordered sample timestamps and final diagnostic counts,
and confirms that each exported video can be decoded.

## Speed regression check

On the connected Samsung SM-S928U1, 31 motion samples spanning source seconds
29-32 took 9,714.8 ms with the old random extraction and 1,591.3 ms with sequential
decoding (both include optical flow). This is about 6.1x faster for the tracking
stage only, not for the entire detection pipeline. Orientation and scene-content
comparison passed, as did the two-weed identity/missed-detection replay.

The full 3-second clip pipeline completed in 15.4/26.2/40.3 seconds for
Fast/Standard/High in this run. Those tests produced the same 2/3/4 counts as
the preceding v16 clip tests; additional low-confidence detections are not
proof of additional physical weeds. These timings are device/load-dependent
and are not full-row benchmarks. The YOLO model and inference rates are unchanged.

## Running

```sh
JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb push /Users/ws/Desktop/Paper_Weed/Weed_VDO_5/20250801_083355.mp4 /sdcard/Android/data/com.paperweed.weedscanner/files/tracking_test_source.mp4
adb shell am instrument -w -e class com.paperweed.weedscanner.ml.CameraMotionReplayTest com.paperweed.weedscanner.test/androidx.test.runner.AndroidJUnitRunner
```

The real-video tests are skipped when their source file is absent. A fixture
replay report, tracking speed report, and per-quality pipeline report are written in the app's external
files directory. These reports are test artifacts, not analysis history entries.

## Limits

This is a regression check on a short reviewed sequence, not proof of correct
counts over an entire row. Blur, occlusion, overlapping weeds, failed feature
tracking, and missed or false model detections can still affect counts. The model
cannot count a weed it never detects. Low-confidence false detections at 0.10
are a separate detector issue. Full-video counts require further labeled
sequences from different rows and camera speeds.
One physical plant split into multiple simultaneous detector boxes, or several
plants grouped into one box, is not resolved by this size-change exception.
