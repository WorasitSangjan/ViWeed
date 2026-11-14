# Ingredient-first herbicide guidance

The user requested neutral guidance without herbicide brands in the main list.
The section is now named **Herbicide guidance**, with active ingredient headings,
reviewed-use purpose, status and conditions to check. **Precautions** expands the
partial use summary. **Sources** reveals the exact reviewed product identity,
concentration/formulation, EPA registration, label date, evidence sections and
original label/manufacturer links. Brand names are supporting source identities,
not endorsements or ingredient-wide approvals.

Existing label-specific restrictions, conflicts, harvest/worker-entry intervals,
uncertainty and local-registration warnings remain. The main section explicitly
says conditions come from specific labels, not every product with the same
ingredient, and requires checking the user's own product label before use.
Different source products/use patterns are not merged into ingredient-wide rules.

An exact-text presentation map provides reviewed neutral equivalents for eight
brand/formulation-specific messages. It does not perform substring replacement
or drop unknown source text. Original database records, source wording,
fingerprints and the evaluator remain unchanged. New or changed source wording
falls back to its original text until reviewed; UI tests check all bundled brands
stay absent from the closed-source view, including expanded precautions.

Typography, colors, detection, counting, measurements, saved answers and histories
are unchanged. Source links retain their original exact product identity.

## Verification

Builds/lint and 226 JVM tests passed, including three ingredient-copy regressions.
Four Node catalog/integrity checks passed with unchanged database fingerprints.
Thirteen native catalog checks and eight guidance/questionnaire UI tests passed
on Samsung. The all-ingredient UI test expands every bundled precaution and
confirms brands remain absent until Sources is opened, then confirms show/hide
retains exact label identity. Normal 414 dp and 320 dp / 1.5x text captures were
inspected; wrapping, scrolling, recovery, conflict messages and source controls
passed. No layout adjustment was needed after inspection.

The first UI run used a substring brand matcher that incorrectly recognized
"Mission" inside "permission". The assertion was corrected to match brand-name
boundaries; no safety wording was removed to satisfy it. The final eight-test run
passed. Logs/screenshots are in `work/ingredient_guidance_20261020/`; the final
run is `native-guidance-ui-tests-final.txt`.

Production history hashes before/after installation and checks are unchanged:

```text
3108932fac1d9ea1e05ea16169df09bc1c63b3b0dac6db460c9dbc0116c5b3a6  weedscanner_analysis_history.xml
c2315b4e97a21b23788599a9b0725f29c2f0b59d3aa0dd4830860c3e5552d91e  weedscanner_history.xml
```
