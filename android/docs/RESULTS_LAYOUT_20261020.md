# Results and guidance layout

The Preliminary Results section below is superseded by
DETECTION_RESULTS_LAYOUT_20261028.md. The Detailed Guidance notes still apply.

The user approved reorganizing the two result levels, keeping measurements,
saved analyses, chemical references and assessment rules unchanged.

## Preliminary Results

- Weeds detected: total, grass-type (Monocot) and broadleaf (Dicot) counts.
- Area and volume: the saved, validated measurements with unavailable reasons
  and a visible warning that weed volume is not water or chemical amount.
- What your results mean: count interpretation, ground-cover percentage and
  valid per-group area comparisons. No treatment threshold is introduced.
- How these estimates work: expandable count shares, green-area limitations,
  volume-height assumptions, next checks and frames checked.
- Basic control guidance: the existing options, with plain-language headings.
  Unknown saved headings are retained, not guessed.
- Weed-specific precautions and reasoning/safety remain available. The final
  action opens vineyard-specific questions or the saved detailed guidance.

Analyses with preliminary guidance no longer also show the separate detection
summary grid above it. Analyses without treatment data retain that fallback.
Frames checked remain in the expandable explanation and model details.

## Detailed Guidance

- Your vineyard: the saved answers with Edit answers.
- Based on this detection: a compact count summary and View preliminary results,
  which returns to the selected analysis. Stale category/count warnings remain.
- What changes for your vineyard: existing age, stage, harvest, weed-group and
  jurisdiction rules, split into readable sentence bullets without dropping text.
- Herbicide options to review: ingredient-first references, weed relevance,
  purpose and status. Ordinary conditions and application notes are expandable.
- Conflicts, label-review reasons and paraquat certification/handling reasons
  stay visible when their conditions are collapsed. They are not repeated inside
  the expanded conditions. All application notes, REI, exact-label scope and
  source identities/links remain available.
- Sources and limits remain expandable. There is no automatic rate, tank mix,
  local registration approval or newly selected ingredient.

The detailed page does not repeat the complete counts/area/volume explanation.
Neither page rewrites saved data or changes database versions or calculations.

## Verification

- Debug app/test builds and Android lint passed; 250 JVM tests passed.
- Five catalog integrity tests and the 4,410-combination scenario audit passed.
- Twenty Samsung native data/store tests and 27 native UI test executions passed.
  The UI checks covered 320 dp / 1.5x text and 414 dp / normal text, both unit
  systems, all ingredient conditions/application notes, visible conflict/review
  and paraquat warnings, source links, saved-answer editing and navigation.
- The View preliminary results action was clicked and returned to the same
  analysis. The detailed page was checked not to repeat the full measurements.
- Seven layout screenshots were inspected. No overlapping text or horizontal
  overflow was found. Test timestamps near 1970 are fixture values, not user data.
- The design detector reported no findings. Updated app installed on Samsung
  SM-S928U1. Both history hashes match the pre-change baseline. The test-only
  package was removed and the normal app reopened after verification.

Physical area and volume scale validation remains a separate pending task.

## Preliminary Reading-Style Correction

The user found the first reorganization visually noisy: large competing text,
red notices on an orange surface and too many caution messages. The follow-up
is limited to Preliminary Results and its adjacent weed-precautions disclosure.
Detailed Guidance and the global typography tokens remain unchanged.

- White, unframed results band instead of the orange card.
- Existing type roles: 24 sp page heading, 21 sp main topics, 17 sp weed-group
  subheadings, 16 sp results/recommendation body, 14 sp supporting notes/actions.
  Native font scaling remains enabled. Counts no longer look like topic titles.
- One neutral reference note alongside the control options replaces the two
  top notices. Exact-label and unverified-local-registration limits remain.
- Interpretation uses hanging-indent bullets. Ordinary precautions use a quiet
  neutral band with a green disclosure action, not a red alert panel. All stored
  precaution wording remains available when expanded.
- Count inconsistencies, stale-category issues and missing/invalid measurements
  still show in red. Recorded area failure reasons are shown directly, instead
  of asking users to find another warning. Legacy treatment-area fallback must
  not trigger a false missing-area warning.
- No database, saved values, formula, ingredient assessment or treatment trigger
  is changed. Cover and assumed-height volume limitations are retained.

Correction verification: debug builds/lint and all 250 JVM tests passed. All nine
presentation tests passed at both 320 dp / 1.5x text and 414 dp / normal text
(18 final native test executions). Checks cover neutral background pixels, exact
type roles, one reference notice, no red text on normal preliminary results,
retained/expandable precaution wording, the legacy area fallback and specific
red area-error text. Six screenshots were inspected without text overlap or
horizontal overflow. The design detector was clean. Installed the updated app;
both history hashes are unchanged. Test-only package removed after verification.

## Detailed Guidance Reading-Style Correction

On the user's request to continue, the same reading hierarchy was applied to
Detailed Guidance: 24 sp page heading, 21 sp major topics, 17 sp subtopics,
16 sp reading text and 14 sp supporting notes/statuses. The questions page and
global type tokens retain their existing styles. Vineyard location uses an
adaptive pair; it stacks on narrow screens or with larger system text. Edit
answers stays within the vineyard group. The saved video title is neutral
supporting information, not an apparent action.

The generic red no-product notice at the top is consolidated into the neutral
ingredient-reference introduction. Local registration remains explicitly
unverified. Purpose labels describe control versus prevention without treating
prevention as an error. Conflict status is red, label-review status amber and
unverified status neutral; none means approval. Explanations use dark hanging-
indent bullets, remain visible for conflicts/reviews and retain every reason.
Paraquat certification/handling reasons remain red and visible. Missing data,
failed sources and unsupported/out-of-scope assessments still show actionable
errors. Expanded label-summary scope notices are neutral, not repeated alerts.

No assessment logic, ingredient filtering, label restrictions, dates, sources,
saved answers, measurements or history formats are changed.

Build/lint, 250 JVM tests, five catalog integrity tests and the scenario audit
passed. Twenty Samsung native store tests also passed. The update is installed;
both history hashes match the baseline. After unlock, 29 native UI test executions
passed: 20 presentation/reference/question-flow checks with the 320 dp / 1.5x
presentation viewport, followed by nine presentation checks at 414 dp / normal
text. Reference and question-flow tests also include both device sizes internally.
Checks cover the exact type/color roles, every condition and application note,
source access, saved-answer editing and return navigation. Four screenshot views
were inspected without overlapping or horizontally clipped text. The design
detector was clean. Test-only package removed; normal app reopened.

## Bracketed Disclaimer Notes (2026-10-21)

User approved square brackets for short supporting disclaimers in Preliminary
Results. The reference-only/exact-label/local-registration note and the valid
volume's size-versus-spray-amount note now use brackets with the existing 14 sp
muted text style. Counts, measurements, interpretation, missing-value messages
and actionable red errors remain unbracketed. Longer technical explanations and
all safety/source details are retained. No data, database or calculation changes.

Verified with build/lint, 250 JVM tests and focused native checks at 320 dp / 1.5x
and 414 dp / normal text. Tests check brackets, muted color and 14 sp size, both
unit systems, unchanged result text and red measurement errors. Two screenshot
views inspected without clipping. Installed on Samsung; histories unchanged;
test-only package removed after checks.

## Preliminary Results Report Layout (2026-10-21)

User asked for a clearer visual organization beyond the earlier type/color
cleanup. Preliminary Results now uses aligned label/value rows for total and
per-group counts, estimated weed-covered area, monitored ground, ground-cover
percentage, validated per-group areas and saved weed volume. Values have a
consistent right edge and semibold weight; labels retain the standard 16 sp
reading style. Both columns can wrap with native font scaling. No fixed row
height or text truncation is used.

The interpretation keeps a short mixed-weed summary and the validated class-area
comparison. Count proportions, the fuller count-based interpretation, area
limitations, height assumptions and next checks remain under How these estimates
work. No missing measurement is replaced with zero. Invalid counts, category
mismatches, inconsistent areas and recorded calibration failures retain their
guards and actionable red messages.

Basic control guidance is one tightly grouped section with 17 sp group headings,
14 sp supporting category labels and 16 sp reading text. Reference ingredient
names are listed together, explicitly labelled as alternatives, not a mixture.
Every ingredient and original precaution remains accessible. The approved
bracketed reference/volume notes and the separate precautions disclosure remain.

Structured presentation fields use the same existing validated measurements and
unit formatters; no string parsing, recalculation, database, detection, dosing,
history-format or Detailed Guidance changes were made.

Verification: build/lint and 251 JVM tests passed. All ten presentation tests
passed at 320 dp / 1.5x text and 414 dp / normal text (20 final native test
executions). The first pass caught a right-aligned text sizing issue and two
ingredient assertions needing explicit scope; both were corrected before the
final run. Checks cover both unit systems, large values, missing measurements,
type/color roles, original safety text, disclosure navigation and red errors.
Final screenshots were inspected as a batch; larger text wraps without overlap
or horizontal clipping. The layout detector is clean. Installed on Samsung;
both video and analysis history hashes match their pre-update values. Evidence:
work/preliminary_report_20261021/. Test-only package removed after checks.

## Two Reading Tones (2026-10-21)

User requested two distinct color groups. Weeds detected, Area and volume,
What your results mean and their calculation disclosure now share one soft-green
full-width band. Basic control guidance uses one soft-blue full-width band.
These are reading groups, not clickable or nested cards. The page heading and
reasoning action remain on white; existing type sizes, wording, measurement
validation, ingredients and separate precautions are unchanged. Text remains
dark; the blue group's helper text uses a matching muted blue. Red remains for
actual data problems, not routine disclaimers. Named theme tokens are scoped to
these two groups without changing existing app surfaces.

Verified with build/lint, 251 JVM tests and 20 native presentation test executions
across 320 dp / 1.5x text and 414 dp / normal text. Contrast tests include dark
body text, supporting text and red errors on both backgrounds; native pixel
checks verify the two actual band colors. Four screenshots were inspected with
no text overlap or horizontal clipping. Layout detector clean; app installed
on Samsung and both saved-history hashes unchanged. Evidence:
work/preliminary_tones_20261021/. Test-only package removed after verification.

## Emphasize Interpretation And Ingredients (2026-10-21)

User clarified that interpretation matters more than the raw measurements.
Counts, area and volume are combined under one Detection summary heading on a
softer green background. What your results mean is a separate, stronger green
band with a dark-green heading and dark body text. Calculation details remain
available in their disclosure. A category-mismatch error remains red on the
white surface immediately below interpretation, preserving readable contrast.

Basic control guidance retains a quiet blue background. Monocot/Dicot headings
and each reference-ingredient group use stronger blue highlights and dark-blue
text. No rounded card, action affordance, extra warning or larger type is added.
Ingredient alternatives, all restrictions, saved values and formulas remain
unchanged. The combined summary replaces the two previous topic headings only.

Verification: build/lint and 251 JVM tests passed, including contrast on the
stronger interpretation and ingredient surfaces. Ten native presentation tests
passed at each of 320 dp / 1.5x text and 414 dp / normal text (20 executions).
Native pixel checks verify the summary, interpretation, guidance and emphasized
subgroups, with unchanged type roles and retained error/safety content. Five
screenshots inspected without overlap or horizontal clipping. Layout detector
clean; updated app installed, histories unchanged and test-only package removed.
Evidence: work/preliminary_emphasis_20261021/.

## Detection-Linked Interpretation Before References

User rejected the separate What your results mean block because its comparisons
repeated the numbers. That block is removed. Basic control guidance now explains
each detected group's contribution before its ingredient references, inside the
existing weed-group section. The soft Detection summary and blue group/ingredient
highlights remain; type sizes and original safety/source information are retained.

When total and class areas pass the existing validation, the sentence gives the
group's percentage of estimated weed-covered area and its area in selected units.
The denominator is weed area, not all monitored ground. The next sentence links
the detected group to its control references and explains why an option limited
to the other group does not address it. There is no ranking, treatment threshold,
automatic application recommendation, dose or extra ingredient selection.

Missing, inconsistent, duplicated or failed-calibration class areas fall back to
an explicitly labelled share of counted weeds, not ground cover. Single-group
results can use the validated total area only when no stale class breakdown is
present. Inconsistent counts, stale categories, absent groups, unknown labels and
zero-count results do not receive a group interpretation. Very small nonzero
shares do not round to zero or make the other group appear to be exactly 100%.
Full count interpretation remains in the calculation disclosure, including
single-group/absence and zero-detection caveats. No saved record or source
database is rewritten.

Verification: debug builds/lint and 256 JVM tests passed. Five new wording tests
cover area-versus-count denominators, both unit systems, invalid/missing class
areas, failed calibration, duplicate/stale breakdowns, zero/absent groups,
single-group totals and tiny nonzero shares. Twenty-two final Samsung native
presentation executions passed (11 each at 320 dp / 1.5x and 414 dp / normal).
These check saved-result recomposition, area/count fallback, removed duplicate
panel, retained ingredients/precautions, colors and native text wrapping. Four
screenshots inspected with no overlap or horizontal clipping. Layout detector
clean. Updated app installed; video/analysis history hashes unchanged; test-only
package removed. Evidence: work/preliminary_control_20261022/.
