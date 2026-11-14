# Area And Personal Target Review

## Later Copy Simplification

The user subsequently requested a shorter target section. Measurement notes
now starts with monitored ground and follows the measurement order. The unset
target's invitation and action are adjacent in a single group. After Target
weed area, only the numeric above/at/below comparison remains: removed generic
monitoring, control-focus and product-amount prose from this section. Existing
blue guidance, reasoning/safety, calculations and saved targets are unchanged.
This supersedes the control-focus presentation described in the earlier audit
below, not its arithmetic findings or scientific limitations.

Simplification verification: build/lint and 287 JVM tests pass. All 19 native
presentation tests pass at 320 dp / 1.5 font scale and at 414 dp / normal text
(38 executions). Verified note order, adjacent invitation/action grouping,
removed paragraph absence, unchanged numeric comparisons and target editing.
Normal/narrow screenshots inspected; no correction needed, no new detector
findings/suppressions. Evidence: `work/wording_library_20261022/*target_invitation_grouped*`,
`*measurement_notes_ordered*` and `viweed_compact_target_notes_*`.
App installed on Samsung; test APK removed and normal app reopened. This
turn's analysis/video history hashes remained unchanged (analysis baseline
`16e09aa4d7decae680b41597549f31a51701164610a371a67ac91dcd19c7816f`).

## User-Observed Equal Area Values

Traced the producer: WeedTrackCounter maintains a separate area accumulator
per class, removes an old sample/class contribution before adding a revised
one, and sends total/monocot/dicot values through VideoFrameAnalyzer into the
recommendation record. Presentation checks class areas against total and does
not replace a mixed total with the dicot subtotal or allocate area by counts.

Saved analysis 1792045015240 has:

- Total weed area: 0.6328374157164093 m2.
- Monocot area: 0.0007761436050322578 m2.
- Dicot area: 0.6320612721113771 m2.

The two class areas sum to the total. Two-decimal display made the total and
dicot both read 0.63 m2. The results now use 0.633, 0.001 and 0.632 m2 for this
example. Extra display decimals distinguish the estimates, not their accuracy.
True equality remains correct when only dicots have a measured area; then the
monocot area is zero. Missing class measurements stay unavailable.
Read-only audit of all saved records found two complete mixed-group breakdowns;
both sums agree with their saved totals within the presentation consistency
tolerance. This is an arithmetic audit, not physical-scale validation.

No green-area, tracking, geometric projection or volume formula was changed.
Independent measured-reference validation of physical scale remains pending.

## Presentation And Comparison

- Area order: Ground monitored area, Estimated weed area, then smaller muted
  indented monocot/dicot rows. Other main measurements retain standard sizing.
- Monitoring-target scope note directly under Above/At/Below status.
- Target area = monitored area * chosen target percentage / 100.
- Area difference = estimated weed area - target area.
- Relative difference = abs(area difference) / target area * 100, only for
  positive target area and finite output. Zero targets use area-only wording.
- Example: 6.5 m2 weed area, 100 m2 monitored, 10% target -> 3.5 m2 (35%) below
  the target area. This is not a 35-percentage-point cover difference and not
  the amount of ground the grower must spray.
- Targets remain optional, per-analysis and unchanged by this update.
- Control-focus wording follows the detected groups, without selecting a
  product, species-specific susceptibility or application rate. Product amounts
  remain unavailable without label/application data; weed volume is not spray
  volume. See PERSONAL_COVER_TARGET.md for sources and scientific limits.

## Verification Scope

Tests cover the saved rounding example, true single-group equality, invalid
class breakdowns, class reassignment and repeated views at 3/5/8 fps, target
area/relative-denominator math, US/metric conversion, zero targets, unavailable
measurements, and smaller secondary rows/reading order on the phone.

Final verification:

- Debug/test APK build and Android lint pass; 287 JVM tests pass.
- 26 native tests pass at 320 dp / 1.5 font scale (19 presentation plus 7
  persistence), and all 19 presentation tests pass at 414 dp / normal text:
  45 total final native executions.
- Normal and narrow screenshots inspected together. Class subtotals are
  visibly secondary, ground precedes total, and the target scope is directly
  under its status. No clipping, design-detector findings or new suppressions.
  No visual correction was needed after this inspection.
- Tests retain existing guidance gating, unavailable-value disclosure,
  history persistence and target save/edit/remove behavior.
- Phone history hashes unchanged from this turn's baseline:
  analysis `263e6458994c6b53d2dbc044fcbdbcef7c2ab05dd901d9d9a7c959c14ae8c204`;
  videos `c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e`.
  Grower-saved targets present at the start of this turn were retained.
- Evidence/logs: `work/wording_library_20261022/*distinct_area_breakdown*`,
  `*area_target_below*`, and `viweed_area_target_review_*`.
