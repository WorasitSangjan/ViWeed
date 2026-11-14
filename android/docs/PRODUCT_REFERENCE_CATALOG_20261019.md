# Product-reference checks

The initial version below is retained as implementation history. The current
19-ingredient reference inventory and remaining limits are documented in
HERBICIDE_DATABASE_EXPANSION_20261020.md. The intermediate four-product version
is recorded in VINEYARD_SCENARIO_DATABASE_20261019.md.

## Scope and implementation

The user approved connecting the reference database to the saved vineyard
answers without expanding the usual questionnaire. The app now has a separate
versioned asset, `app/src/main/assets/product_references.json`, and a pure
use-pattern evaluator. The original Excel-derived reference databases remain
unchanged. This is an initial catalog, not a complete US product database or a
registration service.

Detailed guidance adds **Product label checks** after the existing vine and
harvest precautions. It reuses the analysis's saved country/state, age, growth
stage, harvest answer and detected weed groups. It shows:

- Not verified for use: unresolved checks remain, not a suitability approval.
- Use conflicts with your answers: a reviewed use pattern conflicts with known
  location or timing. This does not rule out all other uses of that product.
- Label review needed: the review window has elapsed or the device date precedes
  the catalog review. No current restriction assessment is substituted.

Each product has expandable registration/formulation, label-date, section and
source links. Normal app typography and colors are retained; no icon was added
to Vineyard conditions and no additional grower questions or bottom tabs exist.

## Reviewed evidence

Review date: October 19, 2026. Catalog: `US-grape-reference-2026-10-19.1`.

| Product | Exact reference identity | Evidence |
| --- | --- | --- |
| Fusilade DX | EPA 100-1070; fluazifop-P-butyl 24.5%, EC | [EPA label accepted September 17, 2025](https://www3.epa.gov/pesticides/chem_search/ppls/000100-01070-20250917.pdf), section 8.23 / PDF page 50 and county prohibition on PDF page 3; [EPA label index](https://ordspub.epa.gov/ords/pesticides/f?p=PPLS:102:::NO::P102_REG_NUM:100-1070), latest listed label on review date; [manufacturer](https://www.syngenta-us.com/herbicides/fusilade_dx) |
| Goal 2XL | EPA parent registration 92894-2; oxyfluorfen 22.3%, EC | [EPA label accepted February 4, 2021](https://www3.epa.gov/pesticides/chem_search/ppls/092894-00002-20210204.pdf), dormant grape section / PDF pages 67-69 and California non-dormant grape section / PDF pages 70-71; [Nufarm product information](https://nufarm.com/uscrop/product/goal-2xl/) corroborates these limitations and identifies distributor registration 92894-2-71368 |

Fusilade's grape grass-control reference carries a 50-day harvest interval and
the New York county warning. Goal's two weed-control uses are separate: dormant
grapes, and post-bloom non-dormant wine/raisin grapes in California with a 14-day
harvest interval. Young-vine exceptions and regional calendar checks are not
assumed satisfied. The Oregon/Washington sucker-control section is not treated
as permission for non-dormant weed control. Goal's record is explicitly a label
snapshot; latest label currency could not be established from the EPA index and
is not claimed. These checks are incomplete summaries, not application directions.

The Envoy Plus / clethodim record was investigated but NOT added: EPA registration
59639-132 has several alternate brand names, and a master label must not silently
be treated as the specific container label for every brand. Other ingredients
in the original matrix remain unverified references, not rejected products.

## Hard limits

- No state or county registration has been verified. `labelStates` describes
  a reviewed label use's geographic scope, NOT registration coverage. An empty
  list means no state-only limit in that reviewed pattern; it does not mean
  authorized in every state. Exact US state names/codes are normalized; unknown,
  multi-state or missing entries are not guessed. Unsupported countries receive
  no US product assessment. No GPS-derived jurisdiction is used.
- Detected monocot/dicot groups are not species identification. They select
  relevant reference groups only, never establish efficacy or a need to spray.
- Harvest Yes/No/Unknown never establishes an actual harvest interval or
  label-defined nonbearing status. Mixed ages never become mature vines;
  post-harvest never becomes dormant; before budbreak never proves no bud swell;
  flowering-to-fruit-set never proves bloom is finished.
- No product is marked Suitable/Approved. No rates, mixing recipes, chemical
  doses, spray-volume estimates or threshold-driven treatment choices are added.
  Exact container labels, current local restrictions, application history, vine
  protection, PPE, worker-entry and drift restrictions still require review.
- The 90-day review interval is an internal maintenance safeguard, NOT a label
  expiration date or legal assurance during that window. Review is due January
  17, 2027. No background updates, uploads or registration lookups occur.
- Unknown schemas/enums, missing evidence, changed supported rule parameters,
  duplicate records, implausible dates or untrusted source URLs fail closed with
  a visible recovery message. New products/use patterns require code, source and
  test review; the parser deliberately does not interpret arbitrary label prose.

## Saved history and next work

No detection results, original recommendation records, metadata or historical
files are rewritten. Displayed checks are explicitly evaluated against the
current bundled catalog using the saved answers, not represented as historical
approval. Version/review dates remain visible. An immutable treatment-decision
audit trail is not implemented because no treatment decision is authorized.

Before extending to suitable-product advice: choose target states, verify
current exact product/distributor labels plus crop-use/state/county evidence,
review remaining ingredient references, and obtain agronomic review of the
decision rules. Ask additional questions only when essential for the requested
conclusion. Physical area/height/volume validation, Ask your AI and optional
user-owned GPU/Colab remain separate pending work.

## Verification

Pure tests cover all 126 age/stage/harvest combinations, country/state aliases,
missing/unsupported locations, independent use patterns, young-vine exceptions,
harvest uncertainty, county warnings, detected groups and review dates. Native
tests cover real asset parsing, corrupt/rule-drift rejection, original asset
integrity, saved-answer reuse, collapsible sources, recovery states, and normal
and small/enlarged-text layouts. See `build/product_references_20261019/` for
device test output and screenshots.

Final verification: debug app/test builds and lint passed; all 203 JVM unit tests
passed (11 new evaluator tests). Fourteen native catalog/storage/presentation
tests passed, plus one selected-analysis integration test. Normal 414 dp / 1.0
font and small 320 dp / 1.5 font screenshots were inspected in one initial and
one confirmation batch. The initial strict `hasVisualOverflow` assertion flagged
fractional text rounding despite intact rendering; the final test uses the
existing app's 2-pixel measurement tolerance. Catalog metadata was moved into a
disclosure during that same correction batch. No production UI changes followed
the confirmation inspection. The unchanged form's keyboard flow was not rerun
because the handset remained at its clock/keyguard; direct guidance tests do not
require keyboard focus. Final production APK installed in place on Samsung
SM-S928U1. Test APK and only this task's temporary screenshot files were removed;
MainActivity reopened.

Unlocked follow-up: the user subsequently unlocked the Samsung with ViWeed
visible. All three `GrowerQuestionsFlowTest` checks then passed, including
country/state text entry, selection/save/reopen, per-analysis isolation, unsaved
Back, blank/unknown answers and failed-save recovery. Normal and small/enlarged
form/guidance screenshots were inspected without further code changes. This
closes the keyboard-flow gap above and brings the native total to 18 passing
checks. Evidence: `unlocked-form-tests.txt` and `unlocked_grower_*.png` in the
same evidence directory. Production history hashes remain unchanged.

Original asset checksums still match the baseline. Production history SHA-256:

```text
616d8619ad35464618d0703d582c1cb42109a04b646518f9c5a69a2345f08ba6  weedscanner_analysis_history.xml
c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e  weedscanner_history.xml
```
