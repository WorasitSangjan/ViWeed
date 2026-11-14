# Vineyard scenario database

Historical October 19 implementation. The October 20 expansion supersedes the
inventory counts and original-matrix preservation policy below:
[19-ingredient expansion](HERBICIDE_DATABASE_EXPANSION_20261020.md).

## Scope

The user selected California, Oregon and Washington as the initial focus.
Version `US-grape-reference-2026-10-19.2` is a bundled, offline reference catalog,
not a complete herbicide inventory, registration service or treatment approval.
It contains four exact product identities, five use patterns and 27 sourced
scenario rules. All current age, growth-stage and harvest answers are handled,
including unknown answers and mixed ages. This is coverage of the app's inputs,
not every real-world condition or every product label.

## Separation of responsibilities

- Preliminary Results retains the existing weed-group category references.
- Detailed guidance matches saved vineyard answers to reviewed product-use
  restrictions and explains conflicts and unresolved checks.
- Label-use summaries describe the reviewed purpose and method separately from
  the suitability assessment. They are partial summaries, not instructions that
  authorize application. Numeric application rates, tank mixes, doses and carrier
  volumes are not enabled.
- Preemergence residual prevention is explicitly distinguished from control of
  the emerged weeds detected in a video. A product covering both grass and
  broadleaf species does not automatically qualify it for existing weeds.

## Reviewed products and evidence

Page numbers are 1-based PDF page positions, not printed page numbers.

| Exact reference | Label snapshot | Scope used |
| --- | --- | --- |
| Fusilade DX, EPA 100-1070 | [EPA September 17, 2025](https://www3.epa.gov/pesticides/chem_search/ppls/000100-01070-20250917.pdf#page=50) | Grape grass-control pattern, section 8.23; species/stage and previous applications remain unchecked. Worker-entry section: PDF page 10. |
| Goal 2XL, parent EPA 92894-2 | [EPA February 4, 2021](https://www3.epa.gov/pesticides/chem_search/ppls/092894-00002-20210204.pdf#page=68) | Independent dormant and California non-dormant weed-control patterns; young-vine exceptions and actual bud/bloom status are not assumed. Non-dormant section: PDF page 70. |
| Liberty 280 SL, EPA 7969-448 | [EPA August 26, 2026](https://www3.epa.gov/pesticides/chem_search/ppls/007969-00448-20260826.pdf#page=24) | Exact Liberty federal snapshot, perennial grape directed-use pattern, PDF pages 24-26. California master-label options on PDF page 33 mean the actual California container must be checked. |
| Alion, ABN of Indaziflam 200SC, EPA 264-1106 | [EPA May 19, 2025](https://www3.epa.gov/pesticides/chem_search/ppls/000264-01106-20250519.pdf#page=18) | Standard established-grape residual pattern, not an emerged-weed treatment. Young reset/replant exceptions on PDF pages 24-25 are outside this assessed pattern. |

Important version distinctions:

- The reviewed 2025 Alion grape section requires three years since planting or
  transplanting, normal growth/vigor and a six-inch soil barrier above the main
  roots. The historical five-year grape supplement expired in 2015; it must not
  replace the current source. The original Excel-derived matrix remains an
  archive, not the controlling source for these detailed checks.
- Rely and Liberty are not interchangeable labels. Research found older Rely
  branding/versions and conflicting federal/state brand-status evidence. No
  current Rely record was inferred from BASF hosting, shared registration or
  common active ingredient. The new record is explicitly Liberty 280 SL,
  August 26, 2026, and never Liberty ULTRA or a generic glufosinate product.
- California active-product records were located for Alion and Rely, but those
  do not resolve container revisions, crop directions or all local conditions.
  They are not encoded as use approval. Exact OR/WA registrations were not
  verified. Every displayed assessment retains the local-registration warning.

## Data and evaluation

`app/src/main/assets/product_references.json` schema 2 keeps each product's name,
EPA identity, formulation, label date/URL and reference currency together. Each
use contains its geographic scope, purpose, establishment/harvest/worker-entry
parameters, application notes and scenario rules with PDF evidence sections.

Rules declare an age/stage/harvest/state value set (or Always), an In/NotIn
operator and either Conflict or Check. The pure evaluator has no product-specific
switch for these scenario messages. Matched rule IDs are retained in memory for
traceability; saved analysis records are not rewritten.

Unknown facts never become approval. Negative matches cannot infer a known
opposite from Not sure, an unrecognized state or mixed ages. No harvest this
season does not establish label-defined nonbearing status. Before budbreak does
not confirm no bud swell; after harvest does not confirm dormancy; flowering to
fruit set does not confirm bloom completion. Known states outside the initial
focus get an unsupported-scope message, not borrowed CA/OR/WA assessment.

All statuses remain Not verified for use, Use conflicts with your answers, or
Label review needed. A conflict applies to the named use pattern, not necessarily
every possible use of the product. No chemical treatment threshold is introduced.

## Review workflow

1. Review the exact current product/container and jurisdiction evidence. Do not
   reuse another formulation, alternate brand or superseded rate table.
2. Update only sourced rule fields and summaries; identify every evidence section.
3. Run `node scripts/seal-reviewed-product-catalog.mjs --confirm-label-review`.
4. Run unit, native catalog/scenario, saved-answer and small-screen UI checks.

Use/product/catalog fingerprints detect accidental edits to rules, metadata,
label identity and review windows. They are ordinary checksums, not signatures,
independent agronomic validation or proof of authorization. Android and the
maintenance tool normalize optional JSON slash escaping identically. A native
cross-runtime regression test protects this contract.

The internal 90-day review window remains a maintenance reminder, not a label
expiration date or a legal guarantee. Missing/invalid schemas, evidence, rule
enums or fingerprints fail closed with the existing visible recovery message.

## Remaining work

Complete exact state/container registration review; extend product/weed-species
coverage; obtain agronomic review; and ask additional product-specific questions
only when needed for a proposed conclusion. Vine age and growth stage alone
cannot establish product suitability, efficacy, a safe rate or a need to spray.
Area/height/volume validation, Ask your AI and optional GPU computing are separate.

Builds, test logs and screenshots are in `work/product_rules_20261019/`.

## Verification

Final debug app/test builds and lint passed; 223 JVM tests passed. Seventeen
native checks passed: ten catalog/integrity/scenario tests, four guidance UI
tests, and three saved-answer/form tests. The real asset was evaluated across
2,016 age/stage/harvest/location/detection combinations (CA/OR/WA and unknown
state; grass/broadleaf/mixed/none). No combination became approved or mutated
saved answers. Normal 414 dp and small 320 dp / 1.5x text screenshots were
inspected, including expanded label-use summaries and conflict messages.

The first native runs rejected the catalog because Android's optional slash
escaping differed from the maintenance tool. Canonical string handling was
normalized and a cross-runtime regression added; the final full native run
passed. A first install-overlap attempt also loaded an older APK; final installs
were completed serially before testing. Earlier failed logs are retained as
diagnostic history, not reported as passing evidence.

Installed the final production APK in place on Samsung SM-S928U1, removed the
test APK and only task-generated phone cache images, and reopened MainActivity.
No model/inference/counting/area/volume behavior changed. Original matrix and
guidance-summary assets still match their prior hashes. Both production history
hashes match this task's starting baseline:

```text
3108932fac1d9ea1e05ea16169df09bc1c63b3b0dac6db460c9dbc0116c5b3a6  weedscanner_analysis_history.xml
c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e  weedscanner_history.xml
```
