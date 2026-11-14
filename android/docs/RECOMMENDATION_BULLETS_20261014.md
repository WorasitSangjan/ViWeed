# Restored recommendations and concise reasoning

The user clarified that only the data-source sentence should move to reasoning,
not the actual recommendation. This supersedes the earlier observations-only
main card documented in RECOMMENDATION_PRESENTATION_20261014.md.

## Current presentation

Preliminary Results shows primary weed-type guidance: estimated cover,
treatment category, conditional wording, candidate active ingredients,
per-option carrier estimate when available and weed-specific precautions.
Mixed results retain separate primary grass/broadleaf guidance; the combined
alternative remains in the reasoning page. The shared prerequisite checklist
and research-range comparison appear only in reasoning, not on both pages.
The provenance/region paragraph is not on the main card. Prominent caveats say
this is not final product/rate advice and reference ranges are not locally
validated or automatic treatment triggers.

The existing grouped details page now uses concise bullets for nine known long
notes, covering provenance, density, vine age, mixed-weed choices, global safety,
carrier-volume basis and three reference-range explanations. Qualifiers remain
explicit: other-crop evidence is not a confirmed vineyard result, some figures
lack traceable primary evidence, mixing compatibility is not verified by the
app, and carrier water/solution volume is not chemical dose.

## Content preservation

`guidance_summaries.json` is a presentation-only companion asset. A summary is
used only when its source text matches the saved note exactly (outer whitespace
ignored). Changed, older or unknown text is shown as original sentence bullets,
using Java sentence boundaries so decimal ranges survive. The original wording
is retained in stored data, but repeated Show full saved wording disclosures
have been removed from the UI at the user's request. No recommendation rule, source database,
threshold, inference, counting, calibration or saved history was modified.

General label/registration safeguards were checked against
[EPA's registration and label guidance](https://www.epa.gov/pesticide-registration/about-pesticide-registration).
This is not independent validation of the matrix's ingredient restrictions,
reference thresholds or application estimates, and no legal protection is
promised. Current product labels and local requirements still need review.

## Verification

Build/lint and 136 unit tests passed, including four new summary/fallback tests.
Three Android checks ran at each of 414 dp/1.0 font and 320 dp/1.5: restored main
guidance, source-only-in-reasoning behavior, single/mixed cases, preserved
cautions, unique shared explanations/checks, original-text disclosure, missing
result recovery, and nine summary profiles' safety/uncertainty terms. A separate
14-surface layout regression passed at 320 dp/1.5. This is simulated native
layout testing on one Samsung, not multi-brand physical-device certification.
Screenshots were visually reviewed together. Updated main APK installed.

- Current report: recommendation_presentation_validation_20261014.json.
- Earlier report: recommendation_presentation_observations_only_20261014.json.
- Runner: tools/run_recommendation_presentation_validation.py.
- Screenshots/full-layout report: build/recommendation_presentation_20261014/.

## Later readability refinement

At the user's request, main recommendation reading text, ingredients, carrier
estimates, precautions and shared checks now use a scoped 18-sp/26-sp-line-height
style. Weed-type/category headings use the existing 21-sp title token; group
labels use 17-sp and supporting notes 14-sp. Dark primary reading text replaces
muted recommendation text. These are local presentation changes, not changes
to the app's global typography or the reasoning page's default sizes.

Each weed type has separate cover/assessment, category/guidance, ingredient,
carrier and labelled precaution groups. Dividers separate weed types and the
shared checklist. Single-type results use the detected weed-type heading rather
than a redundant generic category heading. All stored wording/cautions remain.

Build/lint, 136 unit tests and six focused UI checks passed again. The mixed-case
test verifies 18-sp reading and 21-sp category text explicitly, plus layout and
precaution labels. Normal and enlarged small-screen screenshots were reviewed.
Current report records these typography values; the earlier bullet-only report
is archived as recommendation_bullets_validation_20261014.json. APK installed.

## Later duplication cleanup

The details link and page are now named Reasoning and safety disclaimer.
The confusing External reference assessment label was removed from main results;
the comparison remains under How estimates were calculated, labelled Compared
with research cover ranges. These are not locally validated treatment thresholds.

Primary category guidance, ingredients and weed-specific precautions are no
longer repeated in reasoning; only the additional combined alternative appears
there. The shared safety checklist is shown once in reasoning. Exact reviewed
equivalents (label/site, vine age, weed growth stage, PHI/REI and drift) are merged
with the global safety bullets. Distinct restrictions such as bearing status,
application timing, nearby crops and resistance history are retained. Unknown
historical wording is not removed by keyword/fuzzy matching. The main page keeps
the preliminary-only notice and specific cautions. A shared carrier disclaimer
is shown once rather than once per primary weed type.

Build/lint and 138 unit tests passed. Six focused UI checks passed at 414 dp/1.0
font and 320 dp/1.5; screenshots of main recommendations and the combined checklist
were reviewed together. Tests cover removal of repeated sections/disclosure
buttons, preservation of distinct restrictions and unchanged result data. No
inference, source matrix, recommendations, chemical estimates or user history
were changed. Main APK installed on the Samsung.

## Separate precautions section

At the user's request, weed-specific precautions now appear in a separate
full-width pale-red section below Preliminary Results, not inside the yellow
recommendation card. Red heading/reading text and weed-type subheadings keep
the warnings prominent; reading text stays 18 sp. Identical warning text is
grouped once with all applicable weed-type labels. Blank warnings create no
empty section. The preliminary-only notice and carrier caveat remain with the
recommendation they qualify; no safety note was deleted.

The lingering Preliminary category label was in calculation scopes, not a
second recommendation. Single-type scopes now use the actual weed-type name
(or Detection review for unclassified/no-weed results). The distinct combined
alternative for mixed weeds is unchanged. No stored results/rules were edited.

Build/lint and 139 unit tests passed. Focused UI assertions check that each
warning appears once outside the preliminary card, and that the old generic
label is absent even after expanding calculation details. The shared runner
also captures the separate precautions at normal and enlarged text sizes.

### Smaller precaution reading text

At the user's next request, precaution reading text was reduced to the existing
bodyLarge token (16 sp / 24 sp line height), retaining the 21-sp heading, 17-sp
weed-type labels, pale-red background and unchanged warnings. Recommendation
reading text remains 18 sp. A focused UI assertion verifies the 16-sp warning
text. The user also asked why calculation results appear in reasoning; this
turn explains their original purpose but does not yet remove that content.
