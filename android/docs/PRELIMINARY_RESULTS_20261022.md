# Compact Preliminary Results

## Scope

Layout superseded: DETECTION_RESULTS_LAYOUT_20261028.md describes the current
Detection results block. This document is development history.

Current revision: see PERSONAL_COVER_TARGET.md. Results now group detection,
area (including class areas), volume and Measurement notes before cover and
composition. Total count is removed. Preliminary interpretation compares an
optional per-analysis grower target; the older What this suggests versions
described below are development history, not the current production layout.
Metric weed volume now displays in m3 (US remains ft3), not litres. No physical
measurements were recalculated. Target storage appends one optional field.

Implements the agreed cover-and-composition presentation using saved analysis
data and the offline wording library. This does not change detection, counting,
area/volume formulas, chemical catalogs or suitability rules.

The later treatment/monitoring wording refinement is documented in
PRELIMINARY_DECISION_RULES.md. It replaces density in What this suggests with
conditional field checks using saved vine age. Safety precautions are now
embedded in the blue section, and the reasoning action uses warning amber.
Earlier sections below retain the progression and verification history.

## Two-Stage Green / Blue Flow

The green Preliminary Results band retains the detected counts, weed area,
weed volume, monitored ground, cover, composition and measurement notes.
The separate blue Basic control guidance band owns Get detailed guidance.
Before vineyard conditions are saved for that analysis, only a brief invitation
and the blue action appear; ingredient references are not rendered. Saving
conditions opens the existing scenario-assessed guidance page. Returning to
results makes the expandable basic references and View detailed guidance
available. Cancelling or a failed save does not unlock them. Another analysis
without saved conditions remains locked even after viewing a completed one.

Blue styling continues through the vineyard questions, selected options, save
action, guidance heading, edit action and reference/source links. The green
results keep their own identity; the outer gap between sections is 20 dp while
spacing inside the measured results remains compact. Source and safety limits
are retained; saved answers do not establish product suitability automatically.

The user's 10% cover, weed-height, spray-volume and next-week examples are not
implemented as treatment rules. The reviewed UC IPM grape guidance emphasizes
vine age, weed identity and management context, not a universal 10% trigger:
https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/
The current volume still uses assumed class heights, so it cannot classify
measured weed height or set herbicide/carrier quantities. A locally supported
threshold, validated measurements and product-specific application information
are needed before adding those decisions. This remains a pending research and
validation task, not a wording-only database change.

## Standalone Section And Takeaways

The green results band now owns the Preliminary Results heading; it is not an
umbrella heading over the blue control-guidance band. Removed the redundant
Weeds detected subheading and shortened count labels to Monocot/Dicot, with
grass/broadleaf definitions retained in the composition legend. Main-band gaps
are 12 dp and value-row gaps 4 dp; the two-stage refinement separates the outer
sections by 20 dp. Font sizes and 48 dp unavailable/disclosure touch targets are
retained.

What this suggests uses at most two evidence-linked points:

- If a group has fewer counts but more validated class area, explain why
  reviewing only the more numerous group overlooks part of the footprint.
- Where monitored ground is valid, show estimated counted weeds per 100 ft2 or
  100 m2 so passes of different lengths can be compared with consistent setup
  and detection settings. This is a count/ground ratio, not cover or a cutoff.
- Otherwise retain a relevant both-groups coverage or species/stage check.

Zero/inconsistent counts have no takeaway. Missing, invalid or stale class areas
cannot support a count/area mismatch; missing ground cannot support density.
Small positive densities do not round to zero, and nonfinite ratios are hidden.
Camera-height, tilt, field-of-view or invalid-frame failures also suppress
density even if a legacy record still contains a numeric monitored-ground area.
Volume is not used to infer height, weed size, biomass or a treatment rate.
No density thresholds, patchiness claims or treatment instructions are added.
Derived presentation values are not persisted or used to select ingredients.

## Reading Order

1. Main values: monocot count, dicot count, estimated weed area and
   estimated weed volume. These four results are visible without expanding notes.
   A short assumed/unconfirmed-height qualifier stays beside a usable volume.
   Ground monitored is also visible, rather than hidden in measurement notes.
2. Estimated weed cover, explicitly a percentage of monitored ground, followed
   by monocot/dicot composition with green/blue segments and text labels.
3. Total weeds counted, evidence-linked What this suggests, and expandable
   Measurement notes inside the green results band. Notes retain class areas
   and short calculation bullets. The
   nested How these estimates work section and its repeated counts,
   interpretations, next steps and frame count are removed.
4. Blue Basic control guidance: Get detailed guidance invites vineyard answers.
   Recommendations stay hidden until those answers are saved for this analysis.
5. After saving: expandable basic references, retaining ingredient alternatives,
   interpretation, species confirmation and reference limits, plus the blue
   View detailed guidance action into the existing conditional guidance page.
6. Existing reasoning/safety and weed-specific precautions remain accessible.

## Data Rules

- Cover reuses the existing validated weed-area / monitored-ground ratio.
- Composition uses class areas only when total/class areas agree and saved
  categories match the current counts. Otherwise it uses consistent counts and
  explicitly says "Share of counted weeds, not ground cover."
- Zero counts do not produce an empty or invented composition percentage.
- Invalid counts suppress the numerical summary and ingredient guidance.
- Tiny positive shares retain "less than 0.1%" / "more than 99.9%" wording.
- Missing measurements stay visible as red, underlined Unavailable actions.
  Tapping a value expands its own cause/recovery text immediately below; tapping
  again collapses it. Reasons start collapsed and reset when their value or
  reason changes. Zero values remain numbers, not unavailable actions.
- Invalid-count values use the same explanation-on-request pattern. Ingredient
  guidance remains suppressed; duplicate category/count warnings are not added.
- No severity, height, distribution or image-quality classification is added.
  These still require separate methods and validation. Volume is not spray
  volume or a basis for choosing a herbicide rate.

## Accessibility

Both bar segments have corresponding text labels and percentages. The bar has
a spoken description containing both groups and its denominator. Legends stack
on narrow screens or with enlarged system text. The app's existing typography
and green/blue theme are retained. Disclosures announce expanded/collapsed state.
Unavailable actions have descriptive screen-reader click labels and enlarged
touch targets. Their newly expanded explanations are announced politely.

## Area And Cover Terminology

Estimated weed area is an area in ft2/m2. Weed cover is that area divided by
ground monitored, expressed as a percentage. Monocot/dicot composition has its
own clearly labelled denominator: weed area, or counts when class area is not
usable. These ratios are not interchangeable. No measurements were recalculated
by this copy/layout change.

## Verification

Current grouped-target revision: build/lint, 283 JVM tests and 41 final native
test executions pass. Both normal and narrow/large-text screenshots inspected;
one alignment correction confirmed. No new detector findings or suppressions.
Updated app installed; real histories unchanged. See PERSONAL_COVER_TARGET.md
and work/wording_library_20261022/viweed_grouped_targets_final_* for evidence.

The following was the initial compact-layout verification, before the four-value
restoration and tappable-reason refinement. That refinement is recorded below
after its own phone checks.

- Build, debug APK, Android test APK and lint tasks pass.
- All 267 JVM tests pass, including area/count composition selection, missing or
  invalid data, zero counts, single groups and very small positive shares.
- All 12 native presentation tests pass at 320 dp / 1.5 font scale and at
  414 dp / normal text (24 final executions). Actual bar pixels and its spoken
  percentages are checked, as are US/metric values, disclosure contents,
  retained precautions, and navigation into and back from detailed guidance.
- Both overview captures inspected. Enlarged text stacks rather than clips;
  normal text shows the compact summary and actions without crowded labels.
  Evidence: work/wording_library_20261022/*_compact_overview.png.
- Layout detector reports no findings in the two revised presentation files;
  no new suppression was added.
- Updated debug app installed on Samsung SM-S928U1. Both saved video and
  analysis history hashes remain unchanged. Test-only package removed and
  normal app reopened after checks.

### Four-Value Restoration And Tappable Reasons

- Build/lint and all 267 JVM tests pass. All 13 native presentation tests pass
  at both 320 dp / 1.5 font scale and 414 dp / normal text (26 final executions).
- Verified the four values occur above the comparison, both measurement units,
  valid/zero/missing/invalid values, independent reason expansion/collapse,
  accessible click actions, and existing guidance and safety content.
- The unavailable value gets an equal-width column or stacks when the measured
  word will not fit, instead of splitting the final letter onto another line.
- Normal/narrow captures inspected. Evidence includes *_four_results.png,
  320_unavailable_volume.png and 414_unavailable_area.png in
  work/wording_library_20261022/.
- Layout detector reports no findings; no suppression added. Updated app
  installed on Samsung; saved video/analysis histories unchanged.

### Terminology And Measurement Notes

- Clarified the two different quantities as Estimated weed area (ft2/m2) and
  Weed cover (%). Ground monitored is now a main result, with its own expandable
  unavailable reason. It is not repeated in notes.
- Measurement notes is inside the green preliminary-results band. It retains
  class-area values and concise method bullets, not repeated counts, group
  interpretation, next steps or frame totals. The nested explanation is removed.
- Build/lint, 267 JVM tests and all 14 native presentation tests pass at both
  normal and narrow/large-text sizes (28 executions). Tests verify a single
  cover label, notes ancestry, simple method copy, and known weed area with
  missing ground/cover. Three overview/notes captures inspected; no detector
  findings or new suppressions. App installed; histories unchanged.

### Standalone Section And Useful Interpretation Verification

- Build/lint and all 273 JVM tests pass. All 15 presentation tests pass at
  414 dp / normal text and 320 dp / 1.5 font scale (30 final executions).
- New tests cover count/area reversals, US/metric density denominators, missing
  and stale data, invalid calibration, zero/invalid counts, numerical extremes,
  unchanged volume interpretation and unchanged saved values.
- Native tests verify the heading belongs to the green section, control
  guidance is outside it, four primary values remain, and takeaways disappear
  when their inputs become unusable. Existing navigation, unavailable reasons,
  guidance safety and measurement-note checks pass.
- Batched normal/narrow captures inspected, followed by one layout correction
  and confirmation. Value widths now use available text space so units stay
  with their numbers when possible; fonts and touch targets are unchanged.
- No layout-detector findings or added suppressions. Updated app installed on
  Samsung. Video and analysis history hashes unchanged; test-only APK removed
  and normal app reopened after checks.

### Two-Stage Green / Blue Verification

- Build, lint and all 273 JVM tests pass. All 16 native presentation tests pass
  at 320 dp / 1.5 font scale and 414 dp / normal text (32 final executions).
- The new form-flow test covers the initial locked state, cancellation,
  incomplete answers, failed save, successful save, conditional guidance,
  return to basic references, and switching to another unsaved analysis.
  All four primary result values remain unchanged. Inconsistent detection
  counts still suppress reference contents even when conditions are saved;
  recovery asks for detection review, not another conditions form.
- Normal/narrow screenshots inspected, one correction batch and confirmation.
  Layout detector has no findings; no new suppression added. Test-only screen
  wakefulness prevents lock-screen screenshot failures without modifying phone
  lock settings; it is restored when the test view is disposed.
- Final evidence and build/test logs: work/wording_library_20261022/
  (blue_guidance_locked, blue_guidance_saved, blue_vineyard_conditions,
  blue_detailed_basis and viweed_two_sections_*).
- Updated app installed on Samsung SM-S928U1. Video and analysis history hashes
  remain unchanged. Test-only package removed and normal app reopened.
