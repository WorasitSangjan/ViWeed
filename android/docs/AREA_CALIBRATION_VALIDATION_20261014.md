# Area calibration validation: 2026-10-14

Implemented after the user accepted counting v19 for now and approved moving
to area/calibration validation. Installed on Samsung SM-S928U1, Android SDK 36.

## Changes

- Exact ideal-pinhole, flat-ground integration across each green pixel row.
- The 5-degree near-horizon guard now checks normalized corner rays using the
  horizontal extent of the green pixels, not an unnormalized downward component.
- Reject negative/non-finite tilt, invalid/overflowing height and invalid FOV.
  Negative legacy tilt is not silently made positive. No stored metadata is
  automatically rewritten.
- New height, tilt and FOV defaults are blank. Missing historical FOV stays
  missing; history loading no longer fabricates 70/55 degrees.
- Generic/unconfirmed FOV sources cannot enable area. A named original-phone
  preset is distinct from a universal fallback estimate, but remains approximate.
- Stabilizer changes use the original selected phone preset, or auto-check data
  belonging to this phone. They cannot substitute the current phone's lens for
  an imported video's phone. Manual effective FOV is cleared on mode change.
- Camera/zoom changes invalidate old FOV; presets preserve the user's camera
  and zoom and only apply to rear 1x. Other settings require explicit manual FOV.
- Auto/preset FOV formatting preserves two decimal places instead of truncating
  to integer degrees. Blank values show Not set and can be entered manually.
- Red unavailable explanations distinguish mounting, FOV, near-horizon and
  unusable-pixel/frame issues. A valid zero remains green, not unavailable.

No extra neural inference or video decoder pass was introduced. YOLO26s960,
confidence 0.10, GPU FP32, pooled preparation, detector sampling and counting
v19 are unchanged. Green classification, overlap ownership and per-track median
accumulation are retained. Chemical guidance/database is untouched.

## Geometry and independent reference

The ideal pinhole convention follows the normalized-ray/intrinsic framework
described in [OpenCV's calibration documentation](https://docs.opencv.org/doc/doxygen/html/d4/d93/group__calib.html).
The following ground-area integral is our derivation, not a quoted OpenCV formula.

Let H be vertical camera height and theta its downward optical-axis angle from
horizontal. For normalized image coordinates u/v, the ground-ray downward
component is D(v) = sin(theta) + v cos(theta). The area Jacobian is H^2 / D(v)^3.
For a pixel row with upper/lower downward components Dt/Db, its exact average
factor is (Dt + Db) / (2 Dt^2 Db^2). Multiply by green pixel count and the
horizontal/vertical normalized-ray pixel widths. This form remains stable when
theta = 90 degrees. FOV crop uses tangent-space conversion, not linear degrees.

An independent reference intersects four corner rays with the ground and
computes quadrilateral area with the shoelace formula. Tests agree within
1e-10 m2 at 10/100/1000-pixel resolutions and 35/45/58/90-degree tilts for
the tested ideal geometry. Other tests check raster-resolution invariance,
portrait/landscape centered crops, horizontal-edge horizon rejection, invalid
pixel rows, zero green area and input validity. This does not model real lens
distortion, uneven ground or a proprietary stabilization pipeline.

## Verification

- Build, Android test APK build and lint passed.
- All 114 JVM unit tests passed, including counting and new calibration tests.
- All 10 Android tests passed: persistence (3), UI/error display (4), Bitmap
  vegetation area (1), six-case pipeline validation (1), reviewed counting replay (1).
- The four Compose tests ran in separate instrumentation invocations to avoid
  a shared activity lifecycle failure observed in an earlier class-batch run.
- Exported screenshots were inspected at normal and 1.3x font scale: reasons
  are readable, red, unclipped and non-overlapping. Valid-zero text is green.

Raw evidence: [device validation report](area_calibration_validation_20261014.json).
Runner: `tools/run_area_calibration_validation.py`.
Screenshots: `build/area_calibration_validation_20261014/`.

On a roughly two-second section of the original 97-second source, Standard
produced 7 sampled frames and counts of 7 weeds (6 monocot, 1 dicot). The
synthetic calibration H=1.2 m, theta=55 degrees, supplied FOV=53/41 degrees
produced 0.16144161216134825 m2. These deliberately chosen fixture measurements
are not the actual source video's measured camera setup or a ground-truth area.
Negative/missing tilt, missing FOV/height and positive-but-unconfirmed FOV each
returned null area and the expected cause. All six cases had identical frame
timestamps, detections, classes and track identities/counts. Output videos were
readable. All seven user-reviewed counting relationships remained correct in
the separate replay regression; this is not whole-row counting ground truth.

The valid fixture took 5.32 seconds overall; the invalid cases took 3.97-4.20
seconds. Its combined counting/green-area stage summed to 135.29 ms across the
7 sampled frames. These are sequential descriptive runs, including a first
initialization, not a paired old/new speed benchmark or isolated area timing.

Tests did not save new user history or alter existing video metadata. Temporary
exports were deleted by the tests. Final cleanup removes only this validation's
private reports/screenshots and test APK after saving the evidence locally.

## Remaining limits and user action

Use the original recording's measured mounting height. Enter its mounted
phone Back-angle reading (0-90 degrees, no sideways roll) in Edit setup; ViWeed
stores downward camera tilt as 90 minus that reading. Existing video's height
and tilt can be corrected via Video > Detect > Edit setup, then saved and
detected again. Changing global Setup alone does not update that old video.
For missing/unconfirmed camera FOV, select/enter the recording camera's data in
Camera settings and import the original again; do not guess from a different phone.

Later same-day follow-up: saved-video Edit setup now includes both field-of-view
inputs, so correcting those values no longer requires reimporting. New sampling
rates are 3/5/8 fps and US/metric display is selectable. The tests/timings above
remain the earlier 2/3/5-fps calibration evidence; do not relabel the old reports.
See SETUP_UNITS_QUALITY_20261014.md for the subsequent update.

Next physical validation should film a known flat ground patch with measured
area and the actual recording setup. Compare estimated projected area and
repeat under the stabilization modes used in practice. No universally accurate
Super Steady crop factor or manufacturer FOV database was established here.
The existing video-orientation/center-crop heuristic remains approximate.

Area remains green ground-projected cover, not weed-only leaf surface area:
fallen grapes/vine leaves, above-ground foliage, sloping ground, occlusion and
tracking splits/merges affect it. Near-horizon rejection is retained rather than
loosening its threshold to force a number. Complete totals remain unavailable
if a tracked weed never receives a usable area measurement.

Surveyed-strip width currently assumes the image's horizontal direction is
cross-track; that assumption still needs validation for side-looking ATV videos.
Do not treat row-length coverage/density/pressure as physically validated by
these pixel-area tests. Volume still multiplies area by assumed weed height
(13/16 cm for the two weed classes); true plant height/3D volume is not solved.
Weed-specific lightweight segmentation and tests on other phones remain pending.
