# Recommendation database review

Follow-up implementation: PRELIMINARY_GUIDANCE_SAFEGUARDS_20261019.md records
disabled cover treatment tiers, withheld spray estimates, reference-only display
and invalid-area handling. Regional verified-product matching remains pending.
The findings/evidence below describe the pre-fix review baseline.

Reviewed 2026-10-19: version-18 bundled JSON, selection code, saved context,
presentation summaries and targeted official extension/EPA source checks.
This is not pesticide/label/rate approval. The original workbook was located
but not independently reconciled cell by cell during this review.

## Findings, highest priority first

### 1. High: unverified cover thresholds drive treatment-oriented output

Evidence: app/src/main/assets/herbicide_rules.json:28, :30, :47, :52;
app/src/main/java/com/paperweed/weedscanner/HerbicideRecommendationStore.kt:33,
:43, :66, :247.

The asset acknowledges that the primary source for 0.5%-1.5% cover could not be
verified and the range is not vineyard-validated. Nevertheless these are active
thresholds. Tiers select "usual treatment range"/"Treatment is likely warranted"
wording, enable spray-liquid estimates and condition the mixed-treatment note.
General warnings and softer presentation summaries do not remove these links.

Next: retain cover as an observation, disable unverified treatment classification
and trigger language. Do not invent a replacement threshold. Apply a reviewed
display policy to old results too, preserving their stored history/calculations.

### 2. High readiness gap: saved answers do not gate ingredient candidates

Evidence: HerbicideRecommendationStore.kt:16, :40, :127;
ml/VideoFrameAnalyzer.kt:310; MainActivity.kt:876; GrowerContext.kt:46.

Candidates depend on monocot/dicot counts, not country/state, vine age, stage or
harvest answers. Editing answers saves context only; it does not regenerate the
saved treatment. General precautions do respond to age/stage/harvest, and the UI
correctly says regional registrations are unchecked. This blocks claiming the
next feature is location-specific/product-suitable; no such check exists yet.

The 19 ingredient rows have no structured jurisdiction permissions, product
registration IDs or label review/expiry dates. Restriction prose is not applied
as eligibility rules. Source coverage in California/Oregon/PNW does not establish
current local product eligibility. Monocot/dicot is not species identification.

Next: separate reference examples from verified eligible options. Build product/
formulation-specific evidence and constraints before suitable-product claims.
Unknown/out-of-scope location stays unverified. No harvest this season does not
prove label-defined nonbearing eligibility. Ask a missing fact only when the
requested conclusion needs it; otherwise limit the answer's specificity.

### 3. High: spray-liquid reference is generalized beyond its evidence

Evidence: herbicide_rules.json:57; HerbicideRecommendationStore.kt:112, :134.

The formula uses 0.0561 L/m2 times camera-surveyed area across eligible categories.
The conversion is approximately 60 US gal/acre; applicability, not conversion,
is the concern. The cited source discusses coverage for organic contact products,
not universal output for every conventional ingredient/category. Camera footprint
may differ from the treated strip. Calling the result an upper estimate cannot
guarantee an upper bound without established scale and application volume.

Next: keep the source as reference, not actionable spray planning. Withhold a
numeric plan until actual treated area and appropriate label/calibrated volume
are confirmed. Camera area, green area and assumed volume are not chemical doses.
Source: [UC IPM organic vineyard guidance](https://ipm.ucanr.edu/agriculture/grape/weed-management-in-organic-vineyards/).

### 4. Medium: inconsistent area can become extreme cover tiers

Evidence: PreliminaryRecommendationEngine.kt:112, :118, :123.

Inputs are checked independently for finite/nonnegative or positive values.
For example, 3 m2 canopy / 2 m2 surveyed ground returns 150% and above_threshold.
There is no consistency/union-area or final finite-result check. This should flag
measurement/aggregation inconsistency, not strengthen treatment implications.
Do not silently cap at 100% and hide calibration, overlap or tracking issues.

Next: explicit inconsistent-area handling and boundary/overflow tests; confirm
the numerator and denominator describe the same physical surveyed region.

### 5. Medium: references are not a current product-label database

Evidence: herbicide_rules.json:13, :226, :479, :545;
HerbicideRecommendationStore.kt:226.

There are six rules and 19 ingredient rows, without duplicate ingredient names.
One candidate, "tank mixes based on label", is an approach, not an ingredient,
and has no matching row. The "no vine-age input yet" scope note is now stale.
The EPA API is cited but not called by the recommendation path; no label snapshot
or product-status review is enforced. Source presence alone is not validation.

UC IPM's treatment table shows an April 2019 update with dated local/supplemental
references; the PNW landing page shows March 2026 revision. Access today does not
make every entry a verified current product label. Product/formulation-specific
restrictions cannot be flattened into active-ingredient permission.

Next: reviewed product/formulation, jurisdiction status, source version, label
identifier and review date. Do not interpret EPA company-address STATE as state
use eligibility. A lookup needs implementation and interpretation, not a citation.

Primary references checked:

- [UC IPM treatment table](https://ipm.ucanr.edu/agriculture/grape/herbicide-treatment-table/):
  distinguishes bearing, age and timing; update shown as April 2019.
- [OSU wine grape guide](https://extension.oregonstate.edu/catalog/em-8413-pest-management-guide-wine-grapes-oregon):
  illustrates formulation and establishment/harvest differences.
- [PNW vineyard guide](https://pnwhandbooks.org/weed/horticultural/orchards-vineyards/vineyard-grape):
  March 2026 revision; separate planting/timing sections.
- [EPA PPLS API](https://www.epa.gov/pesticide-labels/pesticide-product-label-system-ppls-application-program-interface-api):
  documents product status and accepted label PDFs; STATE fields identify company/
  agent addresses, not product state use permission.

## What already works

- Missing/invalid area is not automatically zero; density thresholds remain null.
- Unknown answers are allowed; no current GPS-to-country/state inference.
- General guidance explicitly says regional registrations are unchecked.
- Exact repeated safety notes are grouped; reviewed checklist aliases suppress
  only known duplicates. Distinct restrictions/unknown historical text survive.
- Combined alternatives are separate, not accidental duplicate recommendations.
- Summaries match exact source text; unknown text is retained, not guessed.
  These presentation safeguards are not factual or regulatory validation.

## Changes made

Removed only the Vineyard conditions heading icon. Detailed guidance keeps its
icon; typography, database assets and recommendation math are unchanged. UI
assertions cover both heading states. No extra questions or product/rate rules.
Findings above remain open, not silently fixed during review.

## Verification

Debug app/test builds, JVM unit tests and lint passed. All six Android tests
passed on Samsung SM-S928U1: three grower-form flows (normal, small/enlarged,
failed-save recovery) and three recommendation presentation/content regressions.
Assertions verify no Vineyard conditions heading icon and a retained Detailed
guidance icon. Normal/small heading screenshots and the detail screen were
reviewed together with no clipped heading or leftover icon gap. Evidence:
build/recommendation_review_20261019/. Installed the updated APK in place.
Production history hashes before/after were identical:

- Analysis: 616d8619ad35464618d0703d582c1cb42109a04b646518f9c5a69a2345f08ba6
- Videos: c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e

These tests cover current software behavior/presentation, not agronomic accuracy
or current product eligibility. Open findings are not resolved by passing tests.
