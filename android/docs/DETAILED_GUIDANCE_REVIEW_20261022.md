# Detailed Guidance Readability Review

## Scope

Review the next guidance stage against saved detection evidence and vineyard
answers. Keep the existing ingredient-first database and restrictions. This is
a presentation review, not a new pesticide approval or a complete label audit.

The saved mixed result inspected on the phone has 2 monocots and 95 dicots,
without saved vineyard answers. No answers were invented or written into that
record. Native tests use separate, explicitly synthetic vineyard conditions,
including young/established/unknown vines, growth stage, harvest and location.

## Findings And Changes

- Detailed Guidance was not providing the shared plain-language summary
  library to its text. It now loads the same exact-match summaries as results.
  New or changed source wording still falls back to the complete source text.
- All 20 use patterns were previously one long list. The UI now partitions
  the existing assessments into three groups, without changing their status:
  existing-weed references first, prevention-only references in a disclosure,
  and conflicts in a separate warning-colored disclosure.
- Conflict status takes priority over purpose. A conflicting prevention use
  cannot appear in the prevention options; conflicting existing-weed uses
  cannot appear in the existing-weed list.
- Label-review status is not promoted to eligibility. Existing-weed label
  review warnings and paraquat hazard reasons remain visible beside those
  references. All other restrictions, precautions, REI and source links remain
  reachable in their existing controls.
- Added eight short, exact-source-matched bullet summaries for weed-group
  checks and selected young-vine, fruit-development and harvest explanations.
  Original scenario text and source identities remain in the packaged catalog.
- Removed repeated generic permission/rate notices from individual expanded
  uses. Shared limits remain at section level. Individual precautions are
  explicitly titled as a label summary, not complete application directions.
- Retained blue guidance typography and controls, amber review/conflict-group
  headings, red individual conflicts/hazards, and the existing text-size roles.

## Unchanged Limits

No ingredient selection rules, label data, registration checks, thresholds,
inference, counting, measurements, unit conversions or saved results changed.
References are not approval to apply, combine products or choose a rate.
Weed canopy area and assumed-height volume do not set a chemical quantity.
Physical area still needs a measured field reference for scale validation.

The distinction between existing-weed control and prevention, plus the need
to identify species and follow exact label directions, was cross-checked with
[UC IPM Integrated Weed Management for Grape](https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/)
on 2026-10-22. Product-specific restrictions were not rewritten in this task.

## Verification

- Debug app/test builds and final lint pass; all 292 JVM tests pass.
- Twelve native tests pass: the full nine-test product-guidance UI suite,
  connected results-to-guidance at normal and narrow/large-text sizes, and
  packaged ingredient/matrix/source consistency. Coverage includes every
  retained restriction and precaution, source expansion, group changes, empty
  detections, unsupported country, missing/stale catalog, and saved conditions.
- Inspected normal (414 dp, font scale 1.0) and narrow (320 dp, font scale 1.5)
  screenshots together. Wrapping and text-layout assertions pass. No new
  design suppressions were needed; none were added.
- The initial run was interrupted by the phone locking after eight passing
  checks. A test-activity-only keep-screen-on flag was added; the complete rerun
  passes. The phone's timeout setting was not changed.
- Installed the debug update on Samsung SM-S928U1. Real video/analysis history
  checksums match the fresh pre-task baseline, including saved weed limits.

See `work/detailed_guidance_review_20261022/` for normal and narrow/large-text
native screenshots and the final verification logs. Test fixtures never save
vineyard conditions into the grower's real analysis history.

## Worked Example Presentation, 2026-10-23

Implemented the user's requested plain-language example in the existing flow:
Your vineyard, Based on this detection, Vine protection, Harvest precautions,
Weed checks, Local checks, and Herbicide options to review. Existing-weed uses
remain first; prevention-only and conflicting uses keep separate disclosures.
Ingredient precautions, status, exact product references and source links remain
available. No brand endorsement, dose or permission to apply is added.

Expanded exact-match copy from eight to all 26 scenario rules, adding 18 pairs
of short bullets for other ages, stages, harvest answers and locations. Original
rule text, conditions, priorities, source identities and fingerprints are
unchanged. Unknown or changed wording still falls back to its complete text.
The new summaries retain establishment/replacement-vine qualifications,
nonbearing fruit-free-year checks, seasonal timing and local-registration limits.

Kept the vineyard answers grouped together before their smaller update timestamp.
The saved detection summary now uses the shared 16 sp body role. No new form
questions, made-up grower answers, changed histories, treatment selection,
measurement-to-dose conversion or area/volume calculations are introduced.

Native fixtures reproduce the example (California, 2 years, fruit development,
harvest Yes, 60 monocots and 40 dicots) at normal, narrow/large-text and landscape
sizes. They check relevant ingredient references, expanded conditions, separation
of the conflicting nonbearing-only reference, Edit answers and return navigation.
Evidence: `work/guidance_example_20261023/`.

Build/lint and 292 JVM tests pass. Seventeen native cases pass: the twelve-case
ingredient/scenario UI suite (including the three worked-example sizes), exact
short-copy coverage for every scenario, linked results-to-guidance navigation,
and three save/reopen/edit/cancel and save-error cases. Inspected the example
screenshots in one batched pass; no new layout defect or suppression. Scenario
fixtures use synthetic timestamps/answers and do not alter actual grower records.
Main APK installed on Samsung SM-S928U1; actual video and analysis histories
match the pre-task checksums. Additional physical phone models were not tested.

## Short First View, 2026-10-23

The user found the worked-example presentation too long. Keep its contents but
use the established chevron disclosure controls instead of reducing font sizes:

- Your vineyard starts collapsed; expand it to review saved answers and Edit.
- The saved detection counts and two weed-check bullets remain visible.
- Vine and harvest precautions starts collapsed with a visible reminder to
  review it before choosing a treatment. Both original subsections remain inside.
- Local checks starts collapsed. Missing/unsupported location errors and invalid
  saved-count/category warnings still appear without requiring an expansion.
- For weeds already growing starts collapsed and shows the ingredient-reference
  count. Opening it reveals the original references, statuses and warnings.
- Prevention-only references and conflicts remain separate, collapsed groups;
  conflicts are never promoted to options. Each revealed reference still shows
  label-review, conflict and high-hazard reasons beside its status.
- Keep one visible reference-only notice. The exact-label qualification moves
  into Before choosing a treatment with the other checks, not into repeated
  warnings beside every option. Local report text is shown once in the relevant
  reference list (or Before choosing when no existing-weed references exist).

No advice, restrictions, sources or saved answers are deleted. No database,
matching rule, label status, rate, measurement or persistence logic changes.
Evidence: `work/guidance_disclosures_20261023/`.

Build/lint and 292 JVM tests pass. Twenty native cases pass: all twelve
ingredient/scenario UI cases, three save/reopen/error cases, three complete
result-to-conditions size cases, and two linked results/guidance cases (including
US/metric rendering). Worked-example tests assert that supporting content starts
hidden, opens on tap and disappears again when closed. Expanded tests still check
every restriction, precaution, source and conflict status. Screenshots reviewed
together at normal, narrow/large-text and landscape sizes; no new suppressions.
Installed on Samsung SM-S928U1. Histories match this task's fresh baseline;
the user's intervening saved analysis updates are preserved.
