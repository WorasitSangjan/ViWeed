# Connected detection guidance

## User intent

Preliminary Results should interpret the detection usefully without requiring
more answers. Detailed guidance should extend that same evidence using saved
vine age, vine growth stage, harvest plans and vineyard location. It must not
be an unrelated generic ingredient list or a product/rate authorization.

## Implementation

- Shared `AnalysisResult.detectionGuidanceEvidence()` reads the selected saved
  analysis. No live setup values, other videos or latest-analysis globals.
- Preliminary Results retains categories, ingredient references and separate
  precautions. It now explains estimated class counts, class shares, which
  group has more counts, minority-group coverage, approximate green weed area
  and surveyed ground when available, and the remaining species/stage checks.
- Class shares are explicitly shares of counted weeds, NOT ground cover,
  weed pressure or the percentage needing treatment. Equal counts and zero
  detections have separate interpretations; a tiny minority is not rounded
  to zero. No detections is not a weed-free claim.
- Detailed guidance reuses the same summary and interpretation, followed by
  vineyard-specific checks. Each ingredient use explains its connection to
  the detected class counts, including a warning when it covers only one of
  two detected groups. Preemergence-only uses are explicitly prevention
  references, not control of the weeds already counted.
- Existing label-specific age/stage/location conflicts, harvest intervals,
  exact-container checks, precautions, Sources identities and local-registration
  uncertainty remain. No new rate, tank mix, pressure threshold or approval.
- Inconsistent/negative/overflowing counts or an old category that disagrees
  with the counts cannot silently produce an ingredient recommendation.
- Missing area stays missing. Nonfinite/negative areas, weed area greater than
  surveyed ground and conflicting saved area estimates are not interpreted.
- History is never rewritten on read. Counting, inference, area/volume methods,
  catalog data, source fingerprints and saved vineyard answers are unchanged.

## Interpretation examples (illustrative, not measured field results)

- 90 monocot / 10 dicot: grass-type majority by count, but both groups still
  need review. A grass-only reference explicitly does not cover the dicots.
- 10 monocot / 90 dicot: broadleaf-type majority, preserving the grass group.
- Grass only: review grass-control references, without claiming broadleaf
  weeds are absent. Reverse interpretation for broadleaf-only detections.
- No counts: review video coverage and missed detections, not a spray decision.
- Same mixed result with 2-year vines, fruit development and expected harvest:
  retain both detected groups while showing the existing young-vine, active
  growth, nonbearing-use conflicts and unresolved harvest-date checks from
  the saved answers and reviewed catalog. Do not infer weed growth stage
  from vine growth stage.

## Evidence and limits

General management context reviewed October 20, 2026:
[UC IPM: Integrated weed management in grape](https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/).
Species identification, vine establishment and pre/postemergence distinctions
inform the interpretation. Product restrictions continue to use the separately
reviewed exact label records; this page is not a source of new rates or labels.

No validated vineyard treatment cutoff is inferred from these observations.
The green-area scale still needs physical field validation; green material
inside boxes and tracking errors can affect it. Volume remains the existing
area-times-assumed-height estimate, not measured biomass or a dosage input.

## Verification

- `:app:testDebugUnitTest`, `:app:assembleDebug`,
  `:app:assembleDebugAndroidTest`, `:app:lintDebug`: passed.
- 233 JVM tests, including seven new evidence/relevance tests: passed.
- Four Node catalog/source-identity checks: passed; catalog files unchanged.
- 13 native `ProductReferenceStoreTest` checks on Samsung: passed.
  Log: `work/connected_guidance_20261020/native-catalog-tests.txt`.
- 15 native guidance/form tests passed after the user unlocked the Samsung:
  connected preliminary/detailed evidence with saved Oregon/young-vine answers,
  invalid-count/stale-category guards, existing restrictions, brand-free main
  content, source identities, per-analysis saves and error recovery. Small-screen
  tests use 320 dp / 1.5x text; ingredient tests also include 414 dp / 1.0x.
  All seven recommendation tests also passed separately at 414 dp / 1.0x.
- Six connected-guidance screenshots visually reviewed as one batch; no text
  overflow/overlap or visual adjustment needed. Screenshots and final logs:
  `work/connected_guidance_20261020/`.
- Initial run retained in `native-guidance-small.txt`: one new assertion was
  ambiguous because three grass ingredients correctly had the same relevance
  sentence; scoped the test to its intended ingredient, without changing copy.
  Two form tests lost keyboard focus to the notification shade; closing the
  unlocked phone's shade resolved this environment issue. Final rerun passed
  all 15 tests (`native-guidance-small-final.txt`).
- Production update installed without clearing app data. Analysis/video history
  hashes are unchanged from the previous verified baseline.
