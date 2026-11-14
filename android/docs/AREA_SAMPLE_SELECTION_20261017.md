# Area sample selection v3 (2026-10-17)

## Scope and behavior

User approved improving per-weed area selection before continuing volume work.
This change is not a new detector, tracker, colour filter or camera calibration.
The green-pixel projection remains v2 geometry; the saved area-method label is
now v3 to distinguish the changed representative-selection rule.

Previously, each counted track used the median of its latest five valid green
area measurements, including observations clipped at the image boundary.
`TrackAreaMeasurements` now:

- Requires valid area, frame/box geometry and detector confidence.
- Excludes boxes entering a margin of 1% of the shorter frame dimension, with a
  one-pixel minimum, on any of the four frame edges.
- Retains at most five eligible observations with the highest detector
  confidence. Equal-confidence ties favor newer observations.
- Computes their median, not their maximum. Selection does not rank by area.
- Preserves an existing eligible measurement when subsequent observations are
  clipped, lower-confidence or otherwise unusable.
- Leaves area unknown when no eligible measurement exists. `IncompleteView`
  explains edge-only observations. Calibration/projection failures are not
  silently converted to zero or overridden by an edge diagnosis.

The tracker still replaces each counted ID's contribution, rather than adding
area at every appearance. Class-specific totals and existing assumed-height
volume use the same selected area. Any counted track with no eligible area
keeps the full total/volume unavailable; no partial subtotal is represented as
the full row. The existing red error presentation explains the new reason.
Real zero green area remains a valid measurement for an eligible view.

Confidence is a heuristic ranking aid, NOT a blur metric or proof of a complete
plant. The edge margin is an engineering guard, not a validated physical
threshold. An interior box can still omit foliage or contain grapes/background.
Equal-confidence incomplete interior views can still replace earlier samples.
No sharpness estimator, image segmentation or completeness classifier was added.

## Saved-video replay

Read-only `AreaSelectionReplayTest` replays the original 97-ID detection log
using the shared colour decoder and original stored metadata, without inference,
new track associations or history writes. It compares v2 selection against the
new production selector on the same green measurements.

- Analysis: 1792045015240, source import_20260831_231130.mp4.
- 275 observations across 185 frames with detections; 97 existing IDs.
- Old replay total exactly reproduced saved 0.6328374157164093 m2.
- 80 IDs have eligible selected measurements; 17 have only incomplete views.
- Old subtotal for those same 80 IDs: 0.4637191943672851 m2.
- New subtotal for those 80 IDs: 0.47735454450540277 m2 (about 2.94% higher).
- This subtotal is NOT a new whole-video area result. The v3 complete total is
  null because 17 tracks are unmeasured, rather than reporting missing weeds as
  zero. Those 17 had contributed 0.16911822134912435 m2 under the old rule.

This does not establish that representative selection explains the user's
expected 3-4 m2. Green-mask accuracy and original recording geometry remain
unvalidated. No 3-4 m2 target, multiplier or bounding-box substitution was used.
No camera height, tilt, FOV, row length, source video or historical result changed.

The raw timing recorded sample selection updates at 1.67 ms (old) and 8.31 ms
(new) across 275 observations. These are descriptive operation-only timings,
not a full processing benchmark or general performance guarantee. Production
adds no model calls, image decoding, blur analysis or full-video second pass.
The diagnostic replay itself took 36.9 seconds including decoding/masks; that
replay is not part of normal video detection.

Raw report: [selection replay](area_selection_replay_20261017.json).

## Verification and migration

- All 168 JVM unit tests pass, including new selector, clipping, confidence,
  zero/missing measurement and frame-rate identity/count-parity regressions.
- Debug app/test APK builds and lint pass.
- Read-only saved-ID Android replay passed on Samsung SM-S928U1.
- New incomplete-view explanation is visible and red at 1.3x font scale; its
  cause survives history serialization in isolated test-package preferences.
- Six actual detector/export calibration cases on a two-second source section
  retain identical detections/IDs/counts: three dicots in every case, GPU FP32
  and pooled input. Valid synthetic geometry gives `IncompleteView`, while
  invalid calibration cases give their specific mounting/FOV reasons.
- All seven selected Android tests passed: saved-ID area replay, red edge-only
  status, isolated failure-reason persistence, six-case calibration pipeline,
  two bitmap/area checks, and the existing reviewed counting-identity replay.
  The bitmap checks cover a positive fully visible selected area (0.36 m2 under
  synthetic calibration) and full-resolution overlap ownership. All seven
  historical same/different-weed relationships still pass in their fixed-time
  motion replay; this is not whole-row counting ground truth.
- The first pipeline attempt used the old fixture's 24-26-second range on this
  different source and failed the positive-area fixture assertion (no weeds).
  The test now accepts explicit clip times, checks for detections, and exercises
  0-2 seconds. It only permits a missing calibrated area for the explicit new
  incomplete-view condition; calibration error assertions remain strict.

Pipeline evidence: [six cases](area_selection_pipeline_20261017.json).
Counting relationships: [review summary](area_selection_counting_review_20261017.json).
Warning screenshot: build/area_selection_20261017/area_edge_reason_20261017.png.

Saved analyses keep their original v2 method and values. New detections use v3;
detect again to exercise it. Installation updates the main app in place without
clearing data. Physical green area, counting ground truth and true weed volume
are not validated by these implementation tests. Continue mask/physical-scale
validation before relying on area for volume or decision support.
