# Experimental weed height and volume

## Status

Research prototype only. Not wired into VideoFrameAnalyzer, WeedTrackCounter,
metadata editing, saved analysis, treatment rules or UI. Existing detection
speed, counting, area and on-phone volume behavior are unchanged. No field
accuracy claim is made. See DEVELOPMENT_ROADMAP_20261014.md for agreed priorities.

The current production volume uses area times a fixed class height: class 0
is dicot (16 cm); class 1 is monocot (13 cm); other classes use 14 cm. An earlier
conversation reversed the first two labels. These are assumptions, not measured
heights. This prototype does not silently replace them.

## Geometry

ExperimentalWeedHeightEstimator uses the existing calibration-validity guards
and frame-specific effective FOV convention. Coordinates are in the upright
video frame, NOT the model's letterboxed/resized 960-pixel tensor. Camera tilt
is the optical axis angle down from horizontal (the internal saved tiltDegrees),
NOT the phone Back reading before conversion. Dimensions must match the image
used for the points; do not mix original-frame boxes with resized-frame sizes.

Assumptions: locally level ground, zero camera roll, pinhole projection with
correct effective video FOV, and a top point vertically above an identified
soil contact point. Camera calibration alone does not verify these conditions.
Leaf spread, occlusion, multiple weeds in a box, uneven ground and stabilization
crop/intrinsics errors can violate the model. A mask/box is not a depth map.

The base ray is intersected with the ground. The top ray is fitted against the
vertical line through that base, then the inferred point is reprojected into
the image. The initial 3-pixel rejection tolerance, 2-pixel minimum span and
5-degree ground-ray guard are engineering guards, not validated accuracy or
confidence intervals. Small reprojection error cannot establish that the chosen
points really belong to one upright plant. Pixel thresholds need sensitivity
testing across resolutions, lens distortion and annotations. Axial overhead
views may be degenerate; moving-camera images are not automatically 3D data.

Two separate modes:

- MarkedTopAndBase: explicitly annotated top/base for validation. These are
  still experimental geometric estimates, not ruler measurements.
- AssumedBoxEdges: top-center and bottom-center of a detection box. Clipped
  boxes are rejected; remaining estimates stay unverified. The volume helper
  rejects this mode by default unless a research caller explicitly opts in.

Missing/unconfirmed calibration, invalid points/frame, near-horizon ground,
degenerate/inconsistent geometry and nonpositive height produce named failures,
not fixed fallback heights. No weed-specific top/base detector was added.

## Combining frames and volume

ExperimentalTrackHeights is isolated per video/source and accepts existing
stable track IDs; it does not alter association or counting. It rejects repeated
or out-of-order timestamps, invalid measurements and mixed observation sources.
Its representative height is the median of the latest five usable samples,
not the sum of per-frame heights. Invalid samples are not converted to zero;
the last valid samples remain available for that offline track. It provides
no freshness/confidence guarantee for changing plants or tracking errors.

experimentalCanopyVolumeM3 multiplies a representative area by a representative
height once per physical track. The caller must supply a compatible, validated
ground-footprint estimate. Current ground-projected green area can be distorted
by elevated leaves/fallen grapes; adding a height does not fix area bias.
Area times height is an envelope/cover proxy, not leaf tissue volume, biomass,
spray carrier volume or chemical dose. A positive area with missing height is
unavailable; genuine zero area returns zero. Invalid/overflowed values are rejected.

## Field validation workflow

1. User records a short representative row video using the intended mount,
   rear camera, zoom and stabilization. Keep actual recording calibration.
2. User measures several identified weeds vertically from soil to natural top,
   without stretching foliage. Start with 5-10 diverse weeds as a pilot only.
3. Associate each ruler/photo measurement with the correct weed and timestamp.
   Repeated frames use the same track ID. Manually verify identity; supplied
   IDs are not evidence that production tracking is correct.
4. Extract upright frames; annotate plant top/base and/or provide detection
   boxes. The user need not type coordinates; we can prepare these from their
   shared video/reference photos. Do not put the ruler into all inference frames.
5. Create a one-video JSON manifest matching the explicit synthetic fixture.
   Use dataKind=field only for real observations, actual metadata, and physical
   measurements in metres (inches * 0.0254). Never copy synthetic heights into
   a field manifest. Each measurement identifies one distinct weed/track.
6. Run the Kotlin validation harness, examine failure/availability rates,
   per-weed errors, mean absolute error and signed bias. Evaluate per weed, not
   as if many correlated frames were independent ground-truth samples.
7. Compare separate box-edge and marked-endpoint modes. Then evaluate other
   videos/rows/camera settings as held-out data before app activation. Set
   acceptable error/availability requirements with the intended agronomic use,
   not by choosing a threshold that makes the pilot pass.

The manifest requires schemaVersion=1, dataKind, videoId, frameWidth/frameHeight,
metadata, observations and measurements. Observations have trackId,
timestampMillis, optional top/base arrays [x,y], and optional box [left,top,right,bottom].
At least one mode is required per observation. Timestamps must increase per
track. Ruler measurements are positive heightMeters values keyed by trackId.

## Running

Build main and instrumentation APKs; install both on a test phone, retaining
user data with adb install -r. This does not activate the prototype in the UI.

```sh
JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
adb -s DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s DEVICE_SERIAL install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
python3 tools/run_height_validation.py docs/fixtures/height_validation_synthetic.json --serial DEVICE_SERIAL
```

The last command is a synthetic plumbing/math check, not real-video validation.
Use --adb /path/to/adb when adb is not on PATH; use --output-dir to archive
specific experiments. Substitute a real annotated manifest only after field
measurements exist. The runner uses unique temporary filenames, saves a local
JSON/log report and cleans up only its owned device files. It neither reads
videos nor changes analysis history. Install/uninstall of the instrumentation
APK is deliberately separate from the runner.

## Evidence boundary

Unit tests cover independently projected synthetic points at different ground
positions, scale/portrait FOV, source labels, clipping, invalid calibration,
horizon/degenerate/negative cases, inconsistent endpoints, track medians,
duplicate timestamps and missing/zero/overflow volume. Android checks exercise
the JSON evaluation pipeline. None prove correct height in vineyard footage.

2026-10-14 verification: build/lint and all 153 unit tests passed, including 14
new height/volume tests. Two Android checks passed on Samsung SM-S928U1: the
synthetic report check and the external-manifest runner using the explicit
synthetic fixture. The valid 1/3-metre synthetic target agrees to floating-point
precision; the intentionally clipped target is unavailable. These are constructed
geometry cases, NOT ruler measurements or vineyard accuracy. Raw runner report:
height_geometry_synthetic_validation_20261014.json. Instrumentation log is in
build/height_validation/. Python runner compilation/help checks also passed.
Main test-capable APK was installed; no new height UI or production calculations
were enabled. User recordings/history were not read or modified by these checks.

Single-view metrology background:
https://www.robots.ox.ac.uk/~vgg/publications/1999/Criminisi99/criminisi99.pdf

Depth-based alternatives require a different validated acquisition pipeline:
https://developers.google.com/ar/develop/depth
