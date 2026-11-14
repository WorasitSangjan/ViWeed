# Preliminary guidance safeguards

Implemented after the recommendation database review on 2026-10-19. User asked
to fix the issues and suggested that the cover threshold should be higher.
No replacement percentage was invented or presented as a validated vineyard
cutoff. This is a conservative software safeguard, not a completed regional
product-selection engine or physical validation of estimated weed area.

## Current behavior

- New results and display copies of saved results use asReferenceGuidance().
  Reading/viewing history does not rewrite the original saved record.
- The old 0.5%-1.5% reference values remain in the original bundled source matrix
  for provenance but are no longer loaded by the recommendation code as active
  thresholds. Cover, when calculable, is Not classified at every valid value.
- Treatment-likelihood language, unverified young-vine impact figures and
  threshold-driven mixed-treatment suggestions are removed from current output.
  No unsupported higher percentage is substituted.
- Counts, physical-area estimates, model confidence, inference, sampling and
  tracking are unchanged. Cover classification is not a model confidence threshold.
- Automatic spray-liquid estimates are removed from generation and display,
  including historical saved estimates. Camera-surveyed area is not treated as
  actual spray-strip area. Stored legacy fields remain readable for compatibility.
- Ingredients are labelled Reference active ingredients, not a suitable-product
  list. A persistent notice says no product/rate is recommended and local
  registration is unverified. The approach "tank mixes based
  on label" is excluded from the ingredient examples; real ingredient reference
  rows remain in the database.
- Original ingredient/category precautions, distinct label checklists, source
  scope and safety warnings remain available. The compact precautions disclosure
  is unchanged. The age/stage/harvest follow-up still supplies general contextual
  precautions; it does not approve a product by age or harvest answer.
- Cover above 100%, nonfinite/invalid inputs and inconsistent area ratios do not
  become high cover or zero cover. Weed area exceeding surveyed ground area gives
  Check area inputs, no percentage, and a red main-results warning. Zero canopy
  over valid surveyed area remains a valid 0%. Do not silently cap bad inputs.
- Historical percentages with missing raw areas become unavailable for current
  interpretation instead of being reused as verified measurements. Historical
  bytes/values remain untouched in storage.

## Threshold evidence and remaining work

A primary [horseweed vineyard study](https://www.tandfonline.com/doi/full/10.1080/15538362.2010.510424)
examines species-specific plant density in mature, flood-irrigated vines, not a
universal percentage-cover cutoff. It does not justify simply raising this
app's percent threshold. [UC IPM vineyard guidance](https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/)
discusses vine establishment and weed-management context rather than supplying
one universally applicable cover threshold. These were checked on 2026-10-19;
this is not an exhaustive agronomic literature review.

The cited [organic contact-herbicide coverage discussion](https://ipm.ucanr.edu/agriculture/grape/weed-management-in-organic-vineyards/)
does not establish universal spray output across the app's categories. Numeric
spray planning needs actual treated area and an appropriate label/calibrated
application volume. Weed area and assumed weed volume are not chemical doses.

Still pending: reviewed current product/formulation labels, registration evidence
for supported jurisdictions, structured constraints and product-specific unknown
handling. Country/state is saved but does not establish ingredient eligibility.
This patch prevents suitability claims; it does not pretend to implement legal
filtering. Ask additional questions only for a conclusion that needs them.

## Implementation

- PreliminaryGuidancePolicy.kt: shared pure reference-only policy; repeat-safe
  normalization of new and display-only historical recommendations.
- HerbicideRecommendationStore.kt: removed the active cover-threshold loader,
  fixed carrier-volume calculation and threshold-driven mixed-note selection.
- PreliminaryRecommendationEngine.kt: rejects inconsistent area and invalid
  threshold configurations; ratio calculation checked for finite results.
- RecommendationPresentation.kt: guarded new/legacy display, reference labels,
  red inconsistent-area warning, no spray-volume rows. Historical precautions
  and separate mixed alternatives remain available without automatic mixing advice.

Database assets, history schema, grower questions, model and detection/area
algorithms are not changed by this patch. DatabaseVersion still identifies the
unchanged source matrix, not approval or the current presentation policy.

## Verification

App/test APK builds, all 192 JVM unit tests and lint passed. Added eleven JVM tests for policy
and coverage boundaries, including legacy immutability/idempotence, absent raw
areas, per-type safeguards and finite extremes. Eleven native storage/content
tests passed, including new bundled-store cases and history compatibility tests.
Final native checks passed: eleven storage/content regressions plus five results-
screen tests each at 414 dp / normal text and 320 dp / 1.5 font scale (21 total).
They cover historical display without mutation, no spray estimates, invalid-area
warnings, distinct weed-type descriptions, source/precaution retention and layout.
An initial batched pass found duplicated generic type wording; corrected it once,
shortened the main notice and confirmed both viewport variants. Final screenshots
were reviewed without clipping/overlap. These Compose results-screen checks do
not re-test the unchanged keyboard form or validate agronomic/physical accuracy.

Installed the final APK on Samsung SM-S928U1. Evidence and test logs:
build/preliminary_safety_20261019/. Both production history hashes stayed equal
before/after tests; no detections were rerun or user measurements modified:

- Analysis: 616d8619ad35464618d0703d582c1cb42109a04b646518f9c5a69a2345f08ba6
- Videos: c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e

Source assets remain unchanged:

- herbicide_rules.json: d36d66cca6e25d0df1dcd46f716ba2dbecb4def4c0ddb90a316d11f0d9e1341b
- guidance_summaries.json: fb62db02e413c24d64d2acb532a6f1d9099100301b9c180f9482d645eaa2f313
