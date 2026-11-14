# Camera editing and themed controls

Follow-up requested by the user on 2026-10-14, after selectable units and 3/5/8-fps
detection schedules. This change does not modify detection/counting/area math.

## Interface changes

- Measurement units remain the first setting, now a compact inline US/Metric
  segmented control beside its label. Selected green/white colors and an
  8-dp outer radius match the existing operational palette; no theme defaults.
- Dropdown surfaces are white, selected rows pale green with dark green bold
  text, and native dropdown arrows replace Select/Close text. The shared control
  styles apply to camera, zoom, stabilization and phone selections.
- Camera/Zoom stay side by side at ordinary size. They stack below 300 dp of
  available width or above 1.15 font scale to avoid clipping the camera value.
- Saved-video setup is titled Edit video setup and includes the existing camera
  settings and phone-model selection workflow, not just raw FOV fields.

## Automatic field of view without wrong-camera substitution

For an existing video, Auto check asks the user to confirm that this phone
recorded it. Cancel leaves metadata unchanged. Confirmation queries this phone's
Camera2 characteristics and fills FOV using the edited video's stabilization mode.
It preserves height, tilt, row, distance, GPS, selected camera and selected zoom.
Rear-1x calibration is not silently applied to another camera/zoom. Unsupported
or unavailable checks clear the old FOV and offer manual selection/input.

The camera-query callback now receives the metadata being edited rather than
mutating global capture metadata. For a different recording phone, Manual opens
the existing preset list and fills its rear-1x FOV automatically. Choosing Manual
/ not listed exposes direct FOV fields. Saving affects that video only; old
analyses remain snapshots. Auto check and presets remain estimates of video
FOV, particularly under proprietary stabilization crop, not physical calibration.

## Lower-spec phone guidance

Start with Fast (3 fps), then try Standard (5 fps) on a short video if processing
time is acceptable. High (8 fps) adds observations/work, not a different model.
The default remains Standard; no speculative phone-model-based classification
or automatic quality downgrade was introduced. All modes use YOLO26s960 at
confidence 0.10, so Fast reduces detector calls but not the model's static size.
Denser sampling can change counts; it does not guarantee greater accuracy.

Hardware acceleration depends on the device. Google's
[LiteRT Android GPU guide](https://developers.google.com/edge/litert/android/gpu)
describes compatible GPU execution and CPU execution when GPU support is absent.
The app's existing backend/fallback behavior is unchanged. Samsung results do
not establish performance, memory sufficiency, heating or reliable operation on
budget/other-brand devices. Further multi-phone benchmarks are still needed.
Concise Fast/Standard guidance now appears on Detection Setup.

## Verification

Build/lint and all 123 unit tests passed. Eight Android checks passed, including
large-font inline control geometry/green color, confirm/cancel camera editing,
original-phone preset filling, actual Samsung Camera2 callback isolation, units
without metadata mutation, FOV persistence, and saved-row-length save/back behavior.
Each Compose test runs in a separate invocation. Test preferences/fixtures do
not replace user records. The app is installed on Samsung SM-S928U1.

Report: [camera-edit/theme checks](camera_edit_theme_validation_20261014.json).
Runner: `tools/run_camera_edit_theme_validation.py`.
Screenshots: `build/camera_edit_theme_validation_20261014/`.
The initial screenshot review found a clipped camera label at 1.3 font scale;
the responsive stacking adjustment addresses it. The confirmation round checks
that layout. No new model inference or whole-row accuracy evaluation is claimed.

Later width refinement: at the user's request, the units control now grows from
156 to 180 dp as available layout width increases. Height, text styles, colors
and inline alignment remain unchanged. Build/lint and 123 unit tests passed;
two targeted Android checks passed for wide/narrow layouts and 1.3 font scale.
The three exported units screenshots were visually verified. The reusable
camera/theme runner now includes this additional width check for future runs.
