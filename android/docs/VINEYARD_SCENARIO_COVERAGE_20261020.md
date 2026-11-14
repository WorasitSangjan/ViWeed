# Vineyard scenario coverage review

## Answer to the user's question

The 19-ingredient catalog is not enough to answer every real field condition.
It already has 20 reviewed label-use patterns and 73 product-specific rules.
This expansion adds a separate scenario database to connect the detection and
the questions already asked. It does not add more required questions, claim
all products are covered, or convert uncertain observations into spray approval.

## Added database

`app/src/main/assets/vineyard_scenarios.json`:

- Version `US-vineyard-scenarios-2026-10-20.1`; schema 1.
- 26 conditional rules, 12 primary/extension sources, six explicit unresolved
  fact groups. Source review date October 20, 2026; maintenance due January 18,
  2027. This date is not label expiration or a guarantee that sources stay current.
- Every input choice is declared and checked against the app enums. Both
  parser and source-data checksum must pass before the bundled database loads.
- The engine selects one sourced note per age, stage, harvest, weed and
  location topic. Combined young-vine/active-growth advice replaces the general
  young-vine note, instead of duplicating it. Equal-priority ambiguity, missing
  topics, stale review, unknown schema/values and unsupported answer versions
  have explicit recovery, not arbitrary advice.
- Source links, exact source sections and remaining checks appear under
  Sources and limits. Main guidance uses short bullet groups in existing styling.

## What the existing answers support

| Input | Supported interpretation | Still cannot establish |
| --- | --- | --- |
| Monocot / dicot counts | Which weed-group references to review, preserving both groups | Species, sedges, annual/perennial status, weed size, resistance or control efficacy |
| Camera-based green area | Approximate observation when raw estimates are valid | Spray-treatment band, dose, economic threshold, measured biomass |
| Vine age | Young/established/mixed/unknown precautions and exact label-age conflicts | Transplant date, planted growing season, vigor, replacement vines or protection exceptions |
| Vine stage | Dormant vs active growth checks; bloom/fruit/after-harvest restrictions | Actual dormancy, exact bloom/shatter completion, weed growth stage |
| Harvest yes/no/unknown | Identify harvest-interval and nonbearing-status checks | Application/harvest dates or a full fruit-free year |
| Vineyard country/state | CA/OR/WA authority and source selection; missing/outside-scope recovery | Current container registration, county rules, local exceptions or permission to use |

## Sources reviewed

- [UC IPM: Grape integrated weed management](https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/)
- [PNW Extension: Vegetation management, revised March 2026](https://pnwhandbooks.org/weed/horticultural/orchards-vineyards/vegetation-management-orchard-vineyard-berry)
- [PNW Extension: Vineyard weed management](https://pnwhandbooks.org/weed/horticultural/orchards-vineyards/vineyard-grape/weed-vegetation-management)
- [EPA 7969-58, December 3, 2020](https://www3.epa.gov/pesticides/chem_search/ppls/007969-00058-20201203.pdf): grass tables, annual/perennial and sedge limitations.
- [EPA 92894-2, February 4, 2021](https://www3.epa.gov/pesticides/chem_search/ppls/092894-00002-20210204.pdf): separate grape dormant and California non-dormant patterns.
- [EPA 59639-132, April 6, 2026](https://www3.epa.gov/pesticides/chem_search/ppls/059639-00132-20260406.pdf): nonbearing definition. Not assumed interchangeable with other containers.
- [EPA 59639-99, September 17, 2026](https://www3.epa.gov/pesticides/chem_search/ppls/059639-00099-20260917.pdf): grape-type, young-vine and crop-contact distinctions.
- [California DPR: Product/label search](https://apps.cdpr.ca.gov/docs/label/m4.cfm)
- [California DPR: Restricted-material notices, ENF 25-04](https://www.cdpr.ca.gov/cac-letter/statewide-notification-of-agricultural-use-of-restricted-materials/)
- [Oregon ODA: Registered pesticide searches](https://www.oregon.gov/oda/pesticides/pesticide-product-information/pages/search-registered-pesticides.aspx)
- [Washington WSDA: Registration and accepted-label search](https://agr.wa.gov/departments/pesticides-and-fertilizers/pesticides/pesticide-registration)
- [EPA: Endangered Species Protection Bulletins](https://www.epa.gov/endangered-species/endangered-species-protection-bulletins), updated September 23, 2026.

Extension guidance supplies management context, not a replacement label. No
extension rate, PHI or product example was copied over the existing exact-label
records. State portal links are lookup routes, not completed registration checks.
EPA bulletin checks are conditional on the exact container label, never inferred
for all products or treated as a substitute for state/county requirements.

## Coverage audit

Seven age answers x six vine stages x three harvest answers x five detection
profiles x seven jurisdiction cases = 4,410 normalized combinations. These
include missing/unsupported location and unconfirmed detection, not just known
answers. Each resolves to exactly one note per topic. Every added rule is
reachable. This is software coverage, NOT 4,410 agronomically validated treatments.

Run:

```sh
node scripts/audit-vineyard-scenarios.mjs
node --test scripts/product-reference-catalog.test.mjs
```

Only after reviewing actual sources, manually update the JSON and run
`node scripts/audit-vineyard-scenarios.mjs --seal-reviewed-data` to refresh its
edit-detection fingerprint. Sealing is not an independent safety certification.
Native tests also exercise the real Kotlin parser and all 4,410 combinations
alongside the existing ingredient evaluator. Pure JVM tests cover combinations,
priority, jurisdiction isolation, unknowns, ambiguity and review-date guards.

## What remains necessary before final treatment advice

No grower questionnaire expansion was added. Specific product/rate guidance
would still require a confirmed exact container and current local checks,
weed species/stage and control history, actual harvest dates, grape type and
establishment/protection details, soil/water/weather and a planned treatment
area/equipment check. The app records these as unresolved; it does not guess.

Detection/counting/area/volume, histories, AI, cloud computing and the existing
19-ingredient/73-rule product catalog are unchanged. Independent vineyard
agronomic review and physical area validation remain outstanding.

## Verification

- Debug app/test builds and lint passed. All 238 JVM tests passed (five new
  pure scenario-engine tests).
- Node source/coverage audit passed for all 4,410 normalized combinations;
  all four existing product-catalog integrity tests also passed.
- All 17 native data tests passed on Samsung SM-S928U1: four new scenario-store
  tests and 13 existing label-catalog tests. The new real-asset test covers all
  4,410 combinations, rule reachability, source references, ingredient grouping,
  missing/outside jurisdictions and immutable saved answers.
- All 17 native guidance/form UI tests passed, including two new scenario
  tests at 414 dp / 1.0x and 320 dp / 1.5x text. Saved-answer changes update
  advice; general young-vine copy is not repeated beside the active-growth
  combination rule; unknowns and Canada do not acquire local ingredient checks.
- Four screenshots reviewed together: normal/enlarged scenario checks and
  expanded sources. No overflow/overlap or additional visual changes needed.
- The example exporter now uses the production scenario database and current
  catalog review dates, rather than legacy hardcoded general copy or a date
  preceding the catalog review. Its test passed and exported eight illustrative
  scenarios with matched rule IDs and database version (not real field results).
- Evidence: `work/vineyard_scenarios_20261020/` (native data/UI logs, screenshots,
  and `scenario-examples.txt`). Final production APK installed in place; test APK
  removed and ViWeed reopened. Analysis and video history hashes unchanged:

```text
3108932fac1d9ea1e05ea16169df09bc1c63b3b0dac6db460c9dbc0116c5b3a6  weedscanner_analysis_history.xml
c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e  weedscanner_history.xml
```

These checks validate parsing, rule selection and presentation, not registration,
field accuracy, agronomic efficacy or permission to apply a pesticide.
