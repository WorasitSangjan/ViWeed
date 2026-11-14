# Plain-language result sentences

Later on the same day, the approved layout reorganization moved full result
explanations to Preliminary Results and left a compact detection summary on
Detailed Guidance. See RESULTS_LAYOUT_20261020.md for the current hierarchy.

The user asked to keep all measurements and source data, adding simple sentence
patterns that explain what they mean. This is presentation logic only. No model,
tracking, counting, geometry, volume formula, database, treatment selection,
saved answers or history format is changed.

## Shared Patterns

Both Preliminary Results and Detailed Guidance use the selected saved analysis.
The heading is `What your results mean`.

- `Estimated weed-covered area: {area}.`
- `Ground monitored: {ground area}.`
- `Weeds covered about {percentage} of the ground monitored. This alone does
  not tell you whether to treat.`
- `Grass-type weed area: {area}. Broadleaf weed area: {area}. {comparison}`
- `Estimated weed volume: {volume}.`

Comparison uses the stored areas for each group, NOT their count shares.
If the less numerous group covers more estimated area, say so explicitly:
`Broadleaf weeds cover more estimated area, even though fewer were counted.`
Missing, negative, nonfinite, duplicated, stale or inconsistent group data does
not generate a comparison. Valid total weed area can still be shown when row
length/monitored ground is missing, without inventing a cover percentage.
Small nonzero cover is described as less than 0.1%, not zero. No severity tier,
treatment trigger, preferred ingredient, dosage or spray-volume estimate is added.

Area explanation: we estimate green area inside detected weed boxes, not the
whole box or every leaf's surface. Camera setup, non-weed green material and
tracking errors remain limitations. The calculation still needs physical scale
validation; the new wording does not improve measurement accuracy.

For stored volume marked as using assumed height, state that height was NOT
measured from the video. Volume describes approximate weed size, not water or
chemical amount, and does not choose a herbicide or rate. For historical volume
without an identifiable assumed-height method, retain the value but explain that
the height is unconfirmed. Invalid/contradictory values are not narrated as valid.

## Guidance Context

Before vineyard checks, explain that vine age, growth stage, harvest plans and
location add restrictions without changing the detection. Before herbicide
references, explain that these are options to review, not a list of chemicals
the grower needs to use. Every existing product-use condition, conflict, review
warning, precaution and source remains available. No brand or product approval
is inferred from this simpler explanation.

## Example

Assumed metric test data: 70 grass-type and 30 broadleaf weeds, areas 1 and
3 square metres respectively, monitored ground 100 square metres, stored
assumed-height volume 600,000 cubic centimetres. Wording reports 4% cover and
explains that broadleaf weeds cover more estimated area despite fewer counts.
Changing to US units changes formatting only; no measurement is rewritten.

This example is a software test, not a measured vineyard or treatment recommendation.

## Verification

- Debug app/test builds and Android lint passed; 249 JVM tests passed.
- Samsung native checks passed: 8 presentation tests at 320 dp / 1.5x text,
  plus 17 presentation, ingredient-safety and database tests at 414 dp / 1.0x.
- Both US and metric sentences were checked on both result pages. Four saved
  screenshot views were inspected; no horizontal text overflow was found.
- Existing catalog integrity tests (5) and the 4,410-combination scenario audit
  passed. The UI design detector reported no findings.
- Installed the updated app on Samsung SM-S928U1; removed the test-only package.
  Both saved video and analysis history hashes match their pre-install values.

These checks verify wording and software behavior, not physical area/volume
accuracy or permission to use any herbicide.

## Interpretation Linked To Control References

The earlier standalone comparison block is superseded. Interpretation is now
inside Basic control guidance, before each weed group's ingredient list. For the
test data above, broadleaf weeds represent 75.0% of the estimated weed-covered
area (3.00 square metres), despite being 30% of counted weeds. The UI states the
area denominator explicitly and explains why broadleaf-control references are
shown, including the limitation of grass-only options for that detected group.
If class areas cannot be validated, it uses the count share and explicitly says
that this is not ground cover. Area shares do not select a dose or decide whether
treatment is necessary. Ingredients, restrictions and source data are unchanged.
