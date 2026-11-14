# Counting correction from user-reviewed video (v19)

Project date: 2026-10-13. Annotated video identified on the connected phone as
`scan_20261013_223046.mp4` (user typed `scan_20261013_22306.mp4`). Saved analysis
identifies its source as `row_videos/import_20260831_231130.mp4`, approximately
83 seconds, Standard quality, 250 detector samples. The prior algorithm was
`feature_motion_tracks_v18`. Original user video/history entries were preserved.

## Reviewed identities

Frame numbers below are one-based detector sample numbers; IDs are the original
annotations, not permanent physical labels to hardcode into the tracker.

| Earlier frame/time/ID | Later frame/time/ID | Expected relationship |
| --- | --- | --- |
| 156 / 51.596 s / 46 | 158 / 52.262 s / SAME 46 | Different weeds |
| 207 / 68.573 s / 64 | 209 / 69.239 s / SAME 64 | Different weeds |
| 218 / 72.235 s / 72 | 220 / 72.901 s / SAME 72 | Different weeds |
| 221 / 73.233 s / 73 | 222 / 73.566 s / 74 | Same weed |
| 221 / 73.233 s / 73 | 223 / 73.899 s / SAME 73 | Different weeds |

Five relationships were reported by the user and reviewed against extracted
annotated frames. Two additional checks were added: frame 222 must differ from
223 (a consequence of the user's identity statements), and the small plant in
223 continues into 224 / 74.232 s (visually reviewed from extracted frames).
These are local identity labels, not a complete ground-truth count of the row.

## Diagnosis

In the reported false merges the camera-motion chain was broken, then the
fallback reused stale detection coordinates and appearance across a missed
sample. Large matching windows allowed a different plant to claim an old ID.
The 73 -> 74 split also lost motion, but between consecutive detections: local
features disappeared for two intermediate steps as the partial box changed to
a larger plant box. Merely loosening the distance gate would risk more merges.

## Implemented changes

1. A broken motion chain cannot reconnect across missed detector samples using
   stale coordinates/green appearance. The no-motion test path remains available
   for existing controlled fixtures, but real broken chains are not treated as
   known stationary motion.
2. Preserve consistent local feature points even when a global affine fit is
   unavailable, implausible or supported by too few points. A global fit is
   still subject to its original reliability requirements; failed fits are not
   accepted as whole-scene movement.
3. Allow at most two provisional intermediate steps during a local feature
   dropout, only after observed motion and while the frame still has accepted
   flow features elsewhere. Extrapolate the last observed normalized displacement,
   accumulate uncertainty and retain the existing 0.04 uncertainty limit.
4. Provisional predictions cannot match detections or retire tracks. Fresh
   feature-supported motion must resume and agree with the prior direction/
   displacement before the bridge becomes matchable. A third unsupported step,
   complete loss of frame motion, excessive uncertainty or conflicting fresh
   motion breaks the chain; later good flow cannot blindly restore it.
5. Use the existing size-change/overlap gates after confirmed motion; no box
   matching thresholds, model confidence, network resolution or precision were
   relaxed to obtain these relationships.

The pipeline's intermediate steps remain <=100 ms apart, so the provisional
bridge covers at most approximately 200 ms in that path. It is a heuristic with
renewed feature support, not proof of physical identity during occlusion. Only
small per-track arithmetic was added; no extra inference or decoder pass is
introduced. Diagnostic motion records now distinguish `provisionalSteps` from
fully connected motion. The saved method identifier is v19.

## Validation completed

- 98 JVM unit tests passed, including five new tests for gap rejection at
  200/333/500 ms detector intervals, unconfirmed bridges, confirmed short bridges,
  excessive dropouts and contradictory fresh motion. Existing area/volume
  accumulation tests remain passing.
- App lint and debug/test APK builds passed, with existing lint warnings.
- A short replay from the original video uses 29 recorded detection frames
  across three sections, the source-frame appearance descriptors and actual
  intermediate feature motion. The baseline reproduced four of the five
  reported identity errors; the shorter replay already separated the 72 pair.
  This difference from the full original output is retained as a limitation,
  not mislabeled as a reproduced baseline failure.
- All seven reviewed relations passed twice with the revised code. Replay
  boxes were held fixed to isolate association from YOLO detector output.
- The prior two-weed/missed-detection replay and partial/full-box replay passed
  on their separate real-video fixture. A short actual detector/export test
  passed at all three qualities (7/11/17 frames; approximately 5.38/5.43/6.60 s).
  Those are short pipeline checks, not full-video timing or new accuracy metrics.
- The default GPU + pooled-input smoke test passed. GPU/runtime, sampling,
  confidence 0.10, area equations and saved metadata were not changed.

The complete source-video Standard validation also passed: 250 detector frames,
73.03 seconds elapsed, 77 counted tracks, with all seven reviewed relationships
correct. The original run contained 74 tracks; neither total is established
whole-row ground truth. Reference timestamps and detection counts/classes/boxes
matched in the 29 fixture frames (box IoU >=0.99). The initial ID 73 and its
following expanded box 74 now both map to ID 76; the next small plant has ID 77.
This is documented in `counting_full_review_20261013.json`. Its timing is not
paired with a newly timed v18 run, so do not claim a specific speed improvement
or absence of overhead from this result. This strengthens the short replay
evidence without replacing broader counting validation.

## Evidence and reproduction

- `app/src/androidTest/assets/counting_review_20261013.json`: recorded box/identity fixture.
- `counting_user_review_baseline_20261013.json`: before-change replay.
- `counting_user_review_revised_20261013.json`: final short replay.
- `counting_regression_20261013.json`: repeat checks and prior phone regressions.
- `UserCountingReviewTest`, `CameraMotionReplayTest`, `WeedTrackCounterTest`.
- `tools/run_user_counting_review.py`, `tools/run_counting_regression_check.py`,
  `tools/run_counting_full_review.py`. Tests need the original phone source and
  the test APK; the older replay source is copied to app-private test storage.

Annotated before/after videos and contact sheets are kept in local
`build/counting_review_20261013/` for inspection, not added to the user's phone
analysis history. Build artifacts should be archived separately before they
are used in a manuscript. Raw JSON reports are in `docs/`.

## Remaining limits

This is targeted identity validation, not a measured whole-row accuracy gain.
Blur, missing/false detections, plant groups/box fragmentation, parallax and
occlusion can still split or merge tracks. The user-reviewed source was tested
at Standard; exact same-scene Fast/High ground-truth validation remains pending.
The review video's saved mounting tilt is -12 degrees; area is not validated
from that legacy setup. No metadata was silently corrected. Re-detect the
original source to obtain v19 annotations; existing exported videos are unchanged
and later ID numbers can shift after corrections.
