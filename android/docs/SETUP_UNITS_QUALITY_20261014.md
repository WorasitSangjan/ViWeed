# Saved-video setup, units and detection rates

User-approved follow-up after area calibration validation on 2026-10-14.
The user selected US units by default and High at 8 fps.

Later same-day refinement: the units selector is now inline/green, and saved
video setup includes Auto check and recording-phone preset selection. See
CAMERA_EDIT_THEME_20261014.md for that subsequent workflow and verification.

## Saved-video field of view

Video > Detect > Edit setup now contains horizontal and vertical field-of-view
inputs below mounting data. Values are degrees, valid from 1 to 170, and must
describe the original recording with its zoom/stabilization crop. Editing either
value marks the source as Manual input. The estimator does not apply another
stabilization crop to those effective values. Saving updates that video's
metadata for subsequent detection, not older analysis snapshots or current
capture setup. Missing/invalid data still produces a red explanation, not a guess.
The same field component is used for manual Camera settings. Preset/auto-check
and original-phone ownership guards from the earlier area work are retained.

## Measurement units

US/Metric is selectable on Setup and saved-video Edit setup. Its preference is
persisted separately from canonical metric data, defaulting to US.

| Quantity | US display/input | Metric display/input |
| --- | --- | --- |
| Camera height and row length | ft | m |
| GPS accuracy | ft | m |
| Estimated green area | ft2 | existing m2/cm2 format |
| Estimated plant volume | ft3 | existing cm3/L/m3 format |
| Estimated liquid spray volume | US gal | L |
| Tilt and field of view | degrees | degrees |

Internal values/storage remain metres, square metres, cubic centimetres and
litres. Feet input uses exact decimal multiplication by 0.3048 m/ft. Partial
decimal entry is retained; unit switching re-renders the same value and never
rewrites saved measurements. Square/cubic feet derive from the same foot
constant. US gallons use 3.785411784 L/US gal, not Imperial gallons. Tiny nonzero
values use a less-than label instead of a false zero. Published source guidance
and reference illustrations retain their original units; no blind text rewriting
is applied. Plant volume still uses assumed height, not measured 3D volume.

## Detection schedules

| Quality | Target sampling | Frame cap |
| --- | --- | --- |
| Fast | approximately 3 fps | 900 |
| Standard | approximately 5 fps | 1500 |
| High | approximately 8 fps | 2400 |

Caps support a five-minute pass. Longer videos distribute capped samples over
the whole recording at a lower rate. Existing sample scheduling/actual-rate
reporting remains; short clips can report a slightly different rate due to
endpoint sampling. UI labels now derive from current enum rates/caps.

Confidence remains 0.10; YOLO26s960, GPU FP32, pooled preparation, intermediate
motion tracking and v19 association rules are unchanged. More observations can
change counts/area and increase time, not guarantee ground-truth accuracy.
Existing analyses retain original sampling labels/results. The historic 3-fps
full-source counting fixture now uses Fast to retain its original timestamps;
fixed-timestamp replay is unchanged. Previous reports must not be relabeled.

## Verification

Build, lint and all 120 unit tests passed. Seven Android tests passed: FOV
edit/save/history reload, decimal input/unit switching, default/persisted units,
quality selection, invalid FOV/display, real detection/export at every new rate,
and replay of the seven accepted counting relationships. Persistence tests use
the test package's own preferences, not the user's history/preferences.

Evidence: [device report](quality_units_validation_20261014.json).
Runner: `tools/run_quality_units_validation.py`.
Screenshots: `build/quality_units_validation_20261014/`.
Screenshots of the FOV fields and quality selector were inspected: readable,
unclipped and non-overlapping. The main app is installed on Samsung SM-S928U1.
It was launched and its process confirmed; the physical screen was locked, so
the full home screen was not visually inspected. Component screenshots above
come from instrumented Compose checks, not an unlocked home-screen capture.

The original requested fixture no longer existed on the phone. Validation uses
the existing reviewed `import_20260831_231130.mp4` instead. An initial 24-26-second
section had zero detections; the final check remuxes seconds 51-54, requiring
positive counts and projected green area. Remuxing can include a preceding
keyframe, so the report records actual clip duration. Geometry is synthetic,
not the recording's measured physical calibration or ground-truth weed area.

| Quality | Sampled frames | Reported weeds | Elapsed seconds |
| --- | --- | --- | --- |
| Fast | 11 | 9 | 5.43 |
| Standard | 18 | 11 | 6.24 |
| High | 29 | 7 | 8.45 |

Every output decoded, diagnostic timestamps increased, final counts matched
diagnostics, and GPU FP32/pooled execution was confirmed. Different counts at
different rates demonstrate that denser sampling is not automatically more
accurate. Ground-truth review at the new rates remains necessary. These are
sequential descriptive short runs, not a controlled speed benchmark. Five-minute
High thermal/memory/latency and other-phone behavior remain untested.

## Next user check

Open Video > Detect > Edit setup, enter that recording's actual height,
Back-angle reading and effective horizontal/vertical FOV, then Save setup.
Use Standard first and visually compare a short detected section against known
weeds. Switch units on Setup or Edit setup to verify the same measurements in
feet/metres. Do not guess missing original geometry. Physical area validation,
segmentation and true plant volume remain pending.
