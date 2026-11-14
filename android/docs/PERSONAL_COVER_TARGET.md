# Personal Weed Area Limit And Detection Results

Current layout and wording: see DETECTION_RESULTS_LAYOUT_20261028.md. It
supersedes the reading order, limit-section layout and explanatory-text
styling described below, which are kept as development history.

Implemented 2026-10-22 at the user's request. This is monitoring support, not
a validated herbicide-treatment threshold or a change to detection/measurement.

Current user-facing names: Detection Results (formerly Preliminary Results),
Your Weed Area Limit, Set/Edit Weed Limit, and Above/At/Below your limit.
The editor asks Maximum weed area (% of monitored ground), with a short Limit
(%) field label so narrow screens can wrap the full prompt without clipping.
Save/Remove Limit and related navigation/reasoning use the same vocabulary.
Internal target identifiers, preference fields and test tags remain unchanged
to preserve existing analyses; this is a wording-only revision.

Limit interpretation is now a two-item list using the shared guidance-bullet
style: Your limit (area and percentage of monitored ground), then the area
above/below it with the relative percentage expressed as higher/lower. At-limit
and zero-limit cases retain correct alternative wording. The bracketed
monitoring note stays directly under the status; other generic advice remains hidden.
Missing measurements show one concise recovery bullet instead of a paragraph.
Arithmetic, percentages and saved limits are unchanged.

Approved wording refinement, 2026-10-23: above-limit bullet 2 now reads
"Estimated weed area exceeds your limit by [area] ([relative]%). Review Basic
control guidance below to help plan weed control." The area is the excess,
not total weed area; percent remains relative to the limit, not percentage
points or a share of all monitored ground. Zero limits omit relative percent.
The second sentence stays in the same bullet and appears only when the blue
guidance block exists. Below/at/unset/unavailable states do not show this hint.
There is no extra link/button, new urgency threshold or instruction to spray.
The 2026-10-23 build/lint and all 292 JVM tests pass. Updated native assertions
cover the two-item list, above-only hint, absent blue block, zero-limit fallback
and existing navigation. This revision is installed on the Samsung. After
unlocking, all six focused native executions pass at 414 dp / font scale 1.0
and 320 dp / font scale 1.5. Screenshots reviewed together: text wraps without
clipping, both guidance navigation paths work, and no duplicate action appears.
Evidence is in `work/weed_limit_hint_20261023/`. No new design suppressions.
Saved video/analysis history and limit checksums match the pre-check baseline.

Guidance has one entry point: the existing blue Basic control guidance block.
Its header now includes a blue 24 dp guidance icon and the same 24 sp section
heading size as Detection Results, with accessible heading semantics. Both
missing-answer and expandable saved-answer states use this hierarchy; smaller
subsection headings and existing actions are unchanged.
The duplicate above-limit "Next step: Start..." sentence and inline link were
removed at the user's request. Missing vineyard conditions open the questions;
saved conditions open detailed guidance directly. The button labels remain
Get detailed guidance / View detailed guidance. Green limit comparisons and
their monitoring scope are unchanged. No new treatment threshold, product
selection or automatic treatment decision is introduced.

Single-action verification: build/lint, 292 JVM tests and six native executions
pass at normal/narrow sizes. Tests cover the unique blue action, missing/saved
conditions, cancellation, another analysis, missing action, limit states and
unchanged physical-area comparisons. Native screenshots and logs are saved in
`work/wording_library_20261022/` with `single_guidance` in their names. Real
video/analysis history checksums, including saved limits, are unchanged.

## Reading Order (superseded 2026-10-28)

The order below was replaced by DETECTION_RESULTS_LAYOUT_20261028.md: a
headline now leads, composition sits inside Weed detection, Volume is its own
group, and the limit section follows with its button under the heading.

The green Detection Results section contains three groups:

1. Measurements: Weed detection (Monocot/Dicot counts), Area (ground monitored
   area first, then total estimated weed area and indented monocot/dicot areas), Volume, and
   expandable Measurement notes. Missing values remain tappable Unavailable
   actions with their own recovery explanations. No total-count row is shown.
2. Weed cover (weed area / ground monitored), then monocot/dicot composition.
   Composition explicitly identifies whether its denominator is weed area or
   counted weeds. A count share is never described as ground cover.
3. Your Weed Area Limit: optional personal limit and above/at/below
   comparison. This replaces the former What this suggests text in production.

Measurement notes mirrors the visible reading order: monitored ground first,
then weed area, usable volume, cover, and the rounding explanation. When no
target is set, the invitation sentence and Set cover target action form one
adjacent group; no advice or guidance paragraphs separate them.

Class areas use the existing validated breakdown, not a split proportional to
counts. Consistent single-group results can assign the total area to that
detected group; consistent zero results show zero. Missing mixed-group areas
stay unavailable. Measurement notes no longer repeat class-area rows.
Class-area labels and values use the existing 14-sp secondary text with the
muted green-neutral color; main measurements remain 16-sp. Unavailable values
retain the red accessible disclosure action. Close total/class values get
additional display decimals (up to six) rather than appearing equal because
of two-decimal rounding. This is display precision, not calibrated accuracy.

## Target Rules

- Starts unset. No default 10%, zero or assumed grower goal.
- Grower can save, edit or remove a finite target from 0 to 100%.
- Saved separately for each analysis ID, not shared by source-video ID.
- Compare unrounded validated weed area / monitored ground * 100 with target.
- Convert the target to area: monitored ground * target percent / 100. Report
  the weed-area difference and relative percentage of that target area. Example:
  100 m2 monitored, 10% target = 10 m2 target weed area. A 6.5 m2 weed estimate
  is 3.5 m2 below target, or 35% below the target area (not 3.5% and not 35% of
  monitored ground). For a zero target, show an area-only difference; never
  divide by zero or invent a relative percentage. Percentage-point differences
  remain in the internal assessment for regression checks, not the main UI.
- Missing/invalid measurements, inconsistent counts, stale category or a
  contradictory zero result cannot produce a management comparison.
- After the target-area line, show only the numeric area/relative comparison.
  The user removed the generic monitoring, control-focus and product-amount
  paragraphs. Target comparisons do not prescribe treatment or a recheck date.
- Always distinguish the grower's monitoring target from an automatic
  herbicide-treatment threshold. Its bracketed scope note appears immediately
  below Above/At/Below your limit. No product, rate or spray quantity is derived.

Weed-group control focus, label checks and safety remain in the existing blue
guidance/reasoning flow, not repeated after the target comparison. Legacy
wording keys remain in the catalog for development history but are not rendered
by this target section. Weed canopy area and assumed weed volume are not
substituted for treatment area or spray-liquid volume.

Reviewed for the amount limitation on 2026-10-22:
https://ipm.ucanr.edu/agriculture/grape/herbicide-treatment-table/
https://nepis.epa.gov/Exe/ZyPURL.cgi?Dockey=P1017DIK.txt
The UC table requires the exact product label and differentiates application
timing/rates. The EPA-supported applicator manual distinguishes application
rates, treated area and sprayer calibration. This revision adds no dose calculator.

Blue Basic control guidance still requires saved vineyard conditions and
retains its separate ingredient/reference rules and safety restrictions.

## Units And Storage

Physical weed volume displays in cubic feet (US) or cubic metres (metric), not
litres. Canonical stored volume remains cm3; calculations are unchanged.
Liquid/carrier quantities retain US gallons or litres. Volume still uses
assumed weed heights, not measured height, biomass or spray volume.

`SavedAnalysisRecord.personalCoverTargetPercent` is nullable. The flat history
format appends it at field index 64; all preceding positions are unchanged.
Old, missing and malformed target values load as unset without losing records.
Saving a target uses a confirmed preference commit; failure keeps the editor
open. Tests use isolated app-owned test preferences, never user histories.

## Validation Limits

Area scale still needs an independently measured field reference. The personal
target does not validate the area, counting accuracy, weed-height assumption
or an agronomic action threshold. No severity, patchiness or image-quality
classification is added here. No inference, tracking, green-area extraction,
chemical catalog or scenario-suitability rules changed.

## Verification

Above-limit link revision: build/lint and 288 JVM tests pass. Four focused
native tests pass at both 320 dp / 1.5 font scale and 414 dp / normal text
(8 executions). Real touch tests activate the inline Get/View link and verify
the existing questions/saved-guidance screens, cancel without saved answers,
another analysis's context isolation, and absent-link behavior for below/at/
unset/invalid/no-callback cases. Numeric results and zero-limit handling remain
unchanged. Both captures inspected in one batch; no correction, detector
findings or new suppression. Installed on Samsung; real history hashes match
baseline, test APK removed and normal app reopened. Evidence:
`work/wording_library_20261022/*above_limit*`.

Bullet revision: build/lint and all 288 JVM tests pass. Three focused native
tests pass at 320 dp / 1.5 font scale and at 414 dp / normal text (6 executions).
Verified two shared-style bullets, updated simple wording, unchanged math,
US/metric and at/zero/unavailable cases, plus editor save/edit/remove/failure.
Normal/narrow screenshots inspected in one batch; no correction or new detector
findings/suppressions. Saved histories unchanged; app installed, test APK
removed and normal app reopened. Evidence: `work/wording_library_20261022/*limit_bullets*`.

Naming revision: build/lint and 288 JVM tests pass. Five focused presentation
tests pass at both 320 dp / 1.5 font scale and 414 dp / normal text; three
persistence checks also pass (13 native executions). Verified new headings,
guidance return navigation, editor wrapping, save/edit/remove/failure,
US/metric and zero-limit wording, and unchanged saved values. Normal/narrow
captures inspected in one batch; no correction or new design suppression.
No old Preliminary Results/cover-target phrases remain in production UI copy.
App installed on Samsung, test APK removed and normal app reopened. Real
histories match this turn's baseline (analysis hash
`3e0c836c274ea2cf7964e943e134d7fbd807853b51cb705774a523f1b450ac50`).
Evidence: `work/wording_library_20261022/*weed_limit*`.

The following checks describe the initial grouped-target implementation. The
later area-comparison and display audit is recorded in AREA_TARGET_REVIEW_20261022.md.

- Build, debug/test APKs and Android lint pass; all 283 JVM tests pass.
- All 24 native checks pass at 320 dp / 1.5 font scale: 17 presentation,
  3 target persistence and 4 grower-context persistence tests.
- All 17 presentation checks also pass at 414 dp / normal text, giving
  41 final native test executions across the two configurations.
- Target tests cover unset, invalid input, failed saves, save/edit/remove,
  old records, per-analysis isolation and unchanged measurements. Class-area
  tests include mixed, single-group and true-zero results.
- Normal and narrow screenshots inspected in one batch, then one alignment
  correction and confirmation. Large numeric rows stack and right-align;
  the target dialog remains readable. No design-detector findings or new
  suppressions in the revised components.
- Evidence: `work/wording_library_20261022/*grouped*` and
  `*cover_target*`. Examples shown in tests are fixtures, not vineyard results.
- Real video and analysis history hashes match the pre-change baseline.
- Updated app installed on Samsung SM-S928U1. Test-only APK removed and normal
  app reopened. No example target was saved into the grower's real history.
