# Optional recording identification

Implemented 2026-10-19 after the user requested flexible grower identification.

## Behavior

- Mounting setup and Edit video setup use one primary field:
  `Location / label (optional)`.
- Block and Row remain optional behind Add/Hide. Existing populated Block/Row
  records initially show these fields. Hiding the fields never clears them.
- New setup no longer invents Block A / Row 4. Identification is not required
  to record, import, or start detection. Geometry requirements remain separate.
- Display-name priority: trimmed label, then populated legacy Block/Row, then
  an automatic date/time name. Unsaved capture with no identification says
  `New video`.
- Saved automatic names use the video ID's save/import timestamp, not the
  current render time or an assumed original recording date. Analysis records
  use the source video ID so their automatic name matches the video.
- History, detection setup, analysis results/list, sharing and save/delete
  messages use these display names. File paths, filenames and IDs do not change.
- Block/Row remain stored even when a label takes display priority.

## Compatibility

The video store appends the label at column 19 (20 fields total), and the
analysis store appends it at column 62 (63 fields total). Existing field indexes
are unchanged. Missing or malformed label fields read as empty. Old records
retain their Block/Row names, geometry and results.

New labels are encoded as a JSON array field to escape pasted history separators,
quotes and newlines. No database reset, video recreation or user-history rewrite
was performed. Existing serialized columns retain their historical format.

## Verification

- Debug/unit/test APK builds and lint passed; 172 unit tests passed.
- 15 Android tests passed on Samsung SM-S928U1: label storage/legacy compatibility,
  source-video naming, optional field interaction, blank-identification capture
  method callbacks, selected-video editing/detection metadata, existing area
  failure display and tilt guide regressions.
- Native UI fixtures checked at 414 dp / normal text and 320 dp / 1.5 font scale;
  expanded optional fields wrap/stack without clipped text. The initial strict
  text-overflow assertion flagged fractional text-layout rounding; the final
  assertion uses the existing app audit's 2-pixel tolerance. No production font
  reduction or layout workaround was needed.
- Screenshots visually reviewed, including the actual mounting screen.
  Local evidence: `build/location_label_20261019/`.
- Video and analysis preference-file checksums matched before/after device tests.
  Test-package/isolated preferences were used for test records, never user history.
- Production APK installed in place. User measurement-unit preference unchanged.

Counting, inference speed, area, volume, FOV and recommendation calculations are
unchanged. Pending physical area calibration and pixel-ownership work remain
separate tasks; this UI/data change does not validate measurements.
