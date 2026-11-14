# Herbicide reference expansion, October 20, 2026

## Scope

The catalog maps all 19 active ingredients in the original matrix to 19 exact
EPA registration/label references, 20 use patterns and 73 scenario rules. This
completes ingredient-to-reference coverage of that matrix, NOT a complete
herbicide inventory, current registration review or approval of 19 products.
Some references are historical snapshots or parent/master labels; those limits
are explicit in the app. CA, OR and WA remain the initial scope, not verified
state/container approvals. No product has an Approved or Suitable status.

Four previous references are retained. Fifteen were added after downloading
public EPA PPLS listings and exact PDFs, extracting text with PyMuPDF and visually
inspecting crop tables. Source PDFs, listings, extracted text, document hashes
and rendered evidence are in `work/product_rules_20261020/`. Page positions below
are one-based PDF positions, not printed page numbers.

## Added Sources

| Ingredient | Exact reference | EPA snapshot | Grape evidence |
| --- | --- | --- | --- |
| Sethoxydim | Poast, 7969-58 | [2020-12-03](https://www3.epa.gov/pesticides/chem_search/ppls/007969-00058-20201203.pdf) | Page 24; grass/application tables pages 9-17. Ground, not aerial, for grapes. |
| Clethodim | Select Max, V-10137 master, 59639-132 | [2026-04-06](https://www3.epa.gov/pesticides/chem_search/ppls/059639-00132-20260406.pdf) | Page 74: nonbearing only, at least one fruit-free year; no rootstock production. Alternate identity checked in PPLS. |
| Carfentrazone-ethyl | Shark EW, AIM EW master, 279-3242 | [2025-09-12](https://www3.epa.gov/pesticides/chem_search/ppls/000279-03242-20250912.pdf) | Pages 40-41: directed broadleaf control, crop-contact precautions, no seedling/newly transplanted vines. Alternate identity checked in PPLS. |
| 2,4-D | Weedar 64, 71368-1 | [2021-01-26](https://www3.epa.gov/pesticides/chem_search/ppls/071368-00001-20210126.pdf) | Page 12: CA/OR/WA, established vines, narrow actual timing and drift precautions. Not substituted for Dri-Clean. |
| Glyphosate | Roundup PowerMAX 3, MON 301108 master, 524-659 | [2024-12-13](https://www3.epa.gov/pesticides/chem_search/ppls/000524-00659-20241213.pdf) | Pages 46-50, sections 10.0-10.1. PPLS records later transfers involving 105211-59 and 524-729; current container identity remains unchecked. |
| Paraquat | Gramoxone 3LB, 100-1652 | [2022-08-24](https://www3.epa.gov/pesticides/chem_search/ppls/000100-01652-20220824.pdf) | Page 61 and safety pages 10-20. Not SL 2.0. Separate CA aerial dormant use excluded. |
| Oryzalin | Surflan A.S., 70506-43 | [2014-05-21](https://www3.epa.gov/pesticides/chem_search/ppls/070506-00043-20140521.pdf) | Pages 7-12: prevention, organic matter, settled soil, activation. Older snapshot, not current container verification. |
| Pendimethalin | Prowl H2O, 241-418 | [2024-09-25](https://www3.epa.gov/pesticides/chem_search/ppls/000241-00418-20240925.pdf) | Page 21. August 2026's latest listing is an unrelated Navajo Nation onion supplement, not grape authority. |
| Isoxaben | Trellis SC, 62719-659 | [2020-05-18](https://www3.epa.gov/pesticides/chem_search/ppls/062719-00659-20200518.pdf) | Page 22, bearing small vine climbing fruit. Separate nonbearing conditions on page 19 flagged, not inferred. |
| Flumioxazin | Chateau SW, Valor master, 59639-99 | [2026-09-17](https://www3.epa.gov/pesticides/chem_search/ppls/059639-00099-20260917.pdf) | Pages 66-69: grape type/protection, young vines, soil/dust. Alternate identity checked in PPLS; not liquid Chateau EZ. |
| Diuron | MANA Karmex XP, 66222-238 | [2011-12-15](https://www3.epa.gov/pesticides/chem_search/ppls/066222-00238-20111215.pdf) | Pages 5 and 11. Historical snapshot; current container/registration unresolved. Not current Karmex DF approval. |
| Simazine | Princep 4L, 100-526 | [2022-12-22](https://www3.epa.gov/pesticides/chem_search/ppls/000100-00526-20221222.pdf) | Pages 23-24: seasonal timing, 36-month establishment precaution, soil/calendar-year limits. |
| Rimsulfuron | Matrix SG, 352-768 | [2023-01-24](https://www3.epa.gov/pesticides/chem_search/ppls/000352-00768-20230124.pdf) | Page 14 table and pages 22-24: one full completed growing season and vigor; broadcast/banded differences. Non-grape supplement excluded. Not Matrix FNV. |
| Napropamide | Devrinol 50-DF, 70506-36 | [2024-04-02](https://www3.epa.gov/pesticides/chem_search/ppls/070506-00036-20240402.pdf) | Page 21: 70-day grape PHI and one application/year. Activation pages 7-8 vary by region/season. Not the old 35-day matrix value. |
| Flazasulfuron | ISK Flazasulfuron Herbicide, 71512-18 | [2026-07-27](https://www3.epa.gov/pesticides/chem_search/ppls/071512-00018-20260727.pdf) | Pages 16-17: third planted season, sleeve, exposed-root/stony-soil restrictions. Mission distributor directions unverified. Olive bloom restrictions not copied into grapes. |

## Reconciliation

- Catalog schema 2/version `US-grape-reference-2026-10-20.1`. Explicit ingredient
  keys/coverage must agree with product identities; mismatches fail closed even
  when checksums are recomputed.
- Matrix version 19: all ingredient rows link to the same product IDs, exact
  label PDFs and reviewed notes/rules. Legacy product examples and contradictory
  ingredient flags are replaced, not retained as a second controlling source.
- Original version 18 is archived byte-for-byte at
  `docs/archive/herbicide_rules_v18.json`, SHA-256
  `d36d66cca6e25d0df1dcd46f716ba2dbecb4def4c0ddb90a316d11f0d9e1341b`.
- Preliminary category rules and threshold records are unchanged. No rates,
  tank mixes, spray triggers or carrier prescriptions added. 2,4-D is not added
  to general preliminary broadleaf candidates. Saved results are not rewritten.
- No harvest this season does not prove a fruit-free year. Broad age classes
  cannot prove transplant dates, third planted season, vigor or soil suitability.
  Clethodim fruit-development answers conflict with its nonbearing reference;
  other harvest answers require date verification, not an assumed 365-day PHI.
- Missing numeric harvest intervals remain null, never zero. Gramoxone normal
  crop maturity and worker-entry restrictions are separate. Residual-only
  references are not treatments for the weeds already detected.
- Parent/master snapshots require exact container checks; no substitution across
  brands, formulations, distributors or revisions is inferred.
- State/container registration, county requirements and unresolved conditions
  remain unverified. The internal 90-day review window is not label expiration.

## Maintenance

After exact source review, update product records and run:

```sh
node scripts/reconcile-reference-matrix.mjs --confirm-label-review
node scripts/seal-reviewed-product-catalog.mjs --confirm-label-review
node --test scripts/product-reference-catalog.test.mjs
```

Run JVM/build/lint and native scenario/layout checks before release. The checksum
is an edit-detection mechanism, not an agronomic validation or authorization.

## Remaining Work

Verification completed: debug app/test builds, lint and 223 JVM tests passed;
four Node database integrity/reconciliation tests passed; 13 native catalog tests
passed on Samsung SM-S928U1. The real bundled asset was exercised across 2,016
location/age/stage/harvest/detection combinations, without approvals or saved
answer mutation. New checks cover all 19 source mappings, product-specific
intervals, nonbearing/young-vine restrictions and invalid coverage after resealing.
Production APK was installed in place. After the user unlocked the phone, all
seven guidance/questionnaire UI tests passed: four product-reference UI tests
and three saved-answer/form tests. Normal 414 dp and small 320 dp / 1.5x text
captures were visually inspected for wrapping, overlap, expanded summaries,
label details and conflict messages. Scrolling, details show/hide, missing-data
recovery and saved-answer isolation passed. Evidence is in
`work/product_rules_20261020/native-guidance-ui-tests.txt` and `ui/cache/`.
This checks presentation and app behavior, not pesticide authorization.

Production history hashes before and after installation/catalog tests match:

```text
3108932fac1d9ea1e05ea16169df09bc1c63b3b0dac6db460c9dbc0116c5b3a6  weedscanner_analysis_history.xml
c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e  weedscanner_history.xml
```

Verify current state/container/distributor registration, replace historical
references where newer authoritative sources are available, and obtain agronomic
review. These records do not cover all products, species, resistances or field
conditions. Detection/counting/area/volume, user-owned AI and optional cloud GPU
work were not changed.
