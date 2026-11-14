# Phone layout validation

User requested support for smaller phone screens without shrinking the app's
standard text or changing its green theme. This is a layout-only follow-up.

## Changes

- Paired mounting/FOV fields, Camera/Zoom and Auto check/Manual controls stack
  when available space is narrow or text is enlarged. Ordinary roomy layouts
  retain their paired arrangement.
- Selected dropdown/read-only values can wrap. Editable fields retain native
  horizontal scrolling while typing.
- Primary buttons have minimum heights, not fixed heights, so long labels can
  wrap without being cut off.
- Video View/Share/Delete/Detect actions wrap into another row. The initial
  320-dp/1.5-font review found Detect outside the visible row.
- Analysis history keeps statistics above actions on narrow/enlarged layouts;
  ordinary roomy layouts retain the side-by-side arrangement. Result actions
  wrap and summary pairs stack when needed.
- Navigation labels do not split words. Below 360 dp of available width with
  enlarged text, all four destinations use two rows instead of shrinking text.
- Bottom system-navigation and root keyboard insets are consumed. This does
  not modify the user's system display size or font preference.

Typography tokens, theme colors, image assets, metadata persistence, model,
GPU execution, confidence, 3/5/8-fps schedules, counting v19 and area/volume
calculations are unchanged. No user recordings or saved analyses were replaced.

## Evidence

Build, debug/test APK assembly, all 123 unit tests and lint passed. Lint reports
zero errors and 64 warnings; this is not a claim that every warning was fixed.
The design detector returned no findings for the changed UI files.

Nine instrumented configurations passed: widths 320/360/414 dp, viewport height
640 dp, each with font scales 1.0/1.3/1.5. Each configuration inspected actual
production composables for Setup, Mounting, Camera, Capture, Record, Video,
empty Video, Quality, Detecting, detection error, Analysis, empty Analysis,
Results and Details. Scroll anchors include primary commands and the previously
unreachable Detect action. Text-layout checks ignore subpixel rounding and
intentional editable-field scrolling, but fail on visible text clipping or
split navigation labels. Three contact sheets were visually confirmed together.

These are simulated native constraints on Samsung SM-S928U1, not nine physical
phones or emulators. Font overrides do not certify every Android version's
nonlinear accessibility font scaling. Landscape, tablets/foldables, font sizes
above 1.5, and live keyboard behavior still need separate device checks.

The unlocked Samsung also passed a real MediaPlayer/TextureView test using a
two-second remux from an existing original recording. It verified varied,
nonblank decoded pixels, Analysis absent initially, Analysis present after
completion, and its callback. This is a playback/UI test, not new model
inference, annotated-overlay accuracy, or aspect-ratio certification. The
temporary clip was deleted; the original recording was not changed.

Nine existing camera/theme/units/edit-isolation checks passed again, including
the actual Samsung Camera2 query and saving/discarding selected-video metadata.
Total: 19 instrumented checks in this follow-up, including repeated layout
configurations, not 19 distinct test methods.

## Reproduction

- Runner: `tools/run_responsive_layout_validation.py` (install main/test APKs first).
- Layout evidence: [responsive matrix](responsive_layout_validation_20261014.json).
- Playback evidence: [player check](responsive_player_validation_20261014.json).
- Regression evidence: [camera/edit checks](camera_edit_theme_validation_20261014.json).
- Local screenshots and initial baseline: `build/responsive_review_20261014/`.
- Tests: `ResponsiveAppLayoutTest`, `ResponsiveVideoPlayerTest`.

The updated main APK is installed. Test-only artifacts and the instrumentation
APK are cleaned up after export. Multi-brand physical-device testing remains
necessary before claiming universal layout or runtime compatibility.
