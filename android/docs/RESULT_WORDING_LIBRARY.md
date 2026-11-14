# ViWeed Wording Library

## Purpose

2026-10-28: result, limit and explanatory wording changed; see
DETECTION_RESULTS_LAYOUT_20261028.md for the current keys, removed templates
and the italic explainer style.

Detailed Guidance also loads `guidance_summaries.json` through the shared
summary provider. Exact scenario-source matches produce short bullets;
unrecognized or changed text keeps its complete fallback. This is separate
from the result-number templates below. See DETAILED_GUIDANCE_REVIEW_20261022.md
for the existing-weed/prevention/conflict grouping and unchanged safety limits.

One offline source of plain-English wording for the current preliminary results.
It controls sentences, not herbicide selection, application rates or treatment
thresholds. It does not change measurements or model inference. The optional
personal cover target is stored separately with each analysis; the catalog
only supplies its plain-English labels and comparison sentences.

Current UI terminology: Detection Results and Your Weed Area Limit. Set/Edit/
Save/Remove Weed Limit, Above/At/Below your limit, input labels, reasoning and
return-navigation wording are consistent. The limit is still optional and
grower-owned, not an automatic threshold for spraying. Existing internal target
keys/fields remain stable; no data migration or measurement change is needed.
Limit comparison templates are short bullet sentences: Your limit, followed
by the area difference and relative percent higher/lower. The percent still
uses the limit area as its denominator, never monitored ground or percentage
points. Zero-limit comparisons do not show an undefined relative percent.
The blue Basic control guidance block is the single guidance entry point.
The duplicate above-limit next-step sentence, inline link and unused wording
template were removed. The numeric limit bullets and monitoring scope remain.
The approved 2026-10-23 above-limit wording explicitly names Estimated weed
area and describes how much it exceeds the limit. A separate shared sentence
(`target.guidance_hint`) is appended inside bullet 2 only when the blue guidance
block is present. It points to Basic control guidance without adding an action.
Zero limits have no relative percentage; other limit states keep their wording.
The compact preliminary screen now uses this library for cover, composition,
measurement notes and the detailed-guidance action. The earlier HTML mockup is
an illustrative preview, not a source of vineyard data.

The editable catalog is:

`app/src/main/resources/wording/result_wording.properties`

`ResultWording.kt` reads it once from the app package. No server, AI account or
network connection is needed. The same catalog is used by Android and JVM tests.

## Wording Cases

The following values are examples, not results from the grower's vineyard.

| Situation | What the grower sees | Required information |
| --- | --- | --- |
| Valid group area | Broadleaf weeds make up 75.0% of the estimated weed-covered area (3.00 m2). | Valid total weed area and consistent class areas |
| Counts only | Broadleaf weeds account for 30.0% of counted weeds (30 of 100). This is a count share, not ground cover. | Consistent, positive weed counts |
| Only one group counted | Grass-type weeds make up 100.0% of the estimated weed-covered area (4.00 m2). | Valid total area and no stale class breakdown; absence of other weeds is not confirmed |
| No weeds counted | No weeds were counted. Review video quality before concluding the area is weed-free. | Zero consistent counts |
| Missing weed area | Weed-covered area is unavailable. Weed counts alone do not tell us how much ground is covered. | No valid area estimate |
| Missing monitored ground | The monitored ground area is missing, so we cannot calculate the percentage covered. Check the saved row length and camera setup. | Missing monitored ground area |
| Inconsistent measurements | The saved area values do not agree. Check the video setup and run detection again. | Failed saved-area consistency checks |
| Volume based on an assumed height | Approximate weed volume, not water or chemical amount. Weed height is not confirmed by the video. | Usable saved volume; full explanation remains available |
| Grass reference list | Confirm grass species before choosing a product. | Grass-type group detected |
| Broadleaf reference list | Confirm broadleaf species before choosing a product. | Broadleaf group detected |

US/metric units and the numbers are formatted by existing measurement code. The
template library never recalculates areas, estimates height or chooses ingredients.
Tiny positive shares are displayed as less than 0.1%; near-total shares do not
hide the other group by rounding to exactly 100%.

## Reading Rules

- Give the finding first, followed by a needed check or action.
- Distinguish Estimated weed area (ft2/m2) from Weed cover (a percentage of
  ground monitored). These are different measurements, not duplicate results.
- Use grass-type and broadleaf alongside monocot and dicot labels.
- Say whether a percentage is of weed area, monitored ground or counted weeds.
- Show composition from validated weed-group areas when available; otherwise
  explicitly label it as a share of counted weeds, not ground cover.
- Keep unavailable values visible and red. Let the grower tap Unavailable to
  read the specific reason inline, without opening the measurement notes.
- Keep a short height-assumption qualifier beside the visible volume; the full
  calculation note remains available in Measurement notes.
- Ground monitored is visible with the main measurements. Measurement notes
  lives inside the detection-results band, not below Basic control guidance.
- Use short calculation bullets in Measurement notes. Do not repeat the counts,
  composition interpretation, next-step advice or technical frame count there.
- Preliminary interpretation replaces What this suggests. Compare valid cover
  only with an optional target explicitly saved by the grower for this analysis.
  State above/at/below, the physical area difference and the relative percentage
  of the target area. A zero target uses area-only wording. No target means
  an invitation to set one, not an assumed 10% threshold. A target is a personal
  monitoring goal, not a spray instruction. See PERSONAL_COVER_TARGET.md.
- Class-area numbers sit immediately below total weed area. Measurement notes
  follows the measured values, before cover/composition. Do not duplicate the
  class-area rows inside notes or add a total-count row.
- Ground monitored area is the first area row. Close total/class values get
  extra display decimals to avoid apparent equality from rounding. Class rows
  are smaller secondary text; this does not imply better measurement accuracy.
- Target interpretation stays numeric: target area and area/relative difference.
  Removed the extra generic monitoring, control-focus and amount paragraphs;
  guidance/safety remains in its existing separate flow. Legacy wording keys
  are retained, not displayed here. The unset-target invitation and action
  appear together; Measurement notes starts with monitored ground.
- Weed volume uses cubic feet or cubic metres; liquid quantities remain gallons
  or litres. Keep the assumed-height/non-spray qualifier beside the value.
- Weed volume does not generate a height/size interpretation while height is
  assumed or unconfirmed. Changing volume alone cannot change these takeaways.
- Use one main interpretation bullet per weed group.
- Do not repeat the group name in another explanation of why the list appears.
- Hide the redundant existing-grass/broadleaf category heading when that group's
  interpretation is present. Keep prevention, combined, unknown and recovery
  headings where they carry a distinct meaning.
- Keep species confirmation and the original weed-specific precautions.
- Keep exact-label, local-registration, assumed-height and missing-data limits.
- Do not add Low/Moderate/High severity, short/tall, patchiness or image-quality
  labels until those features have been developed and validated.
- A percentage does not set a dose, imply treatment is needed or rank products.
- The blue control-guidance invitation asks for vineyard conditions before
  showing ingredient references. A saved answer unlocks the next stage, not
  permission to apply a product. The initial wording is:
  "Add vineyard conditions to see control guidance for this detection."

## Editing The Catalog

Each line has a stable key and its sentence:

```properties
group.area_share={group} make up {share} of the estimated weed-covered area ({area}).
```

Edit the sentence to the right of `=`. Do not rename keys or `{variables}` during
copy editing. Selection conditions stay in the existing Kotlin presentation and
validation code, not in editable prose. Adding a new situation requires explicit
selection logic and tests, not only a new sentence.

The loader rejects duplicate, missing or unknown keys, unsupported versions,
empty templates and incorrect variables. It does not silently use the last
duplicate sentence. Rendering rejects missing, extra, blank or duplicate inputs;
values are inserted literally, never interpreted as another template. A failed
catalog or render shows "Explanation unavailable." instead of a crash or raw
placeholder. Packaging and rendering are tested on Android as well as the JVM.

## Other Text Sources

- `guidance_summaries.json` remains the exact-match summary library for older
  saved reference notes. Unknown or changed notes keep their original wording.
- Herbicide/source catalogs and scenario rules remain unchanged. They decide
  which references and restrictions are relevant, not how a result sentence is
  assembled.
- Original safety/source text remains available. This library is not a rewrite
  of product labels, a legal validation or proof of measurement accuracy.

## Verification (2026-10-22)

- Build, Android test APK and lint tasks pass; 263 JVM tests pass.
- All 11 native presentation tests pass at both 320 dp / 1.5 font scale and
  414 dp / normal font scale (22 executions). Inspected both guidance captures;
  text wraps without horizontal clipping. Updated app installed on Samsung.
- Video and analysis history hashes are unchanged. Test-only package removed
  after verification; normal app reopened.
- The catalog is included in the APK. Native tests assert it loads and check
  area/count fallback wording, missing data, safety text and both unit systems.
- Android's regex parser requires both literal template braces to be escaped;
  the renderer uses the pattern accepted by both Android and the desktop JVM.
- Updated only test dependencies to AndroidX JUnit 1.3.0 and Espresso 3.7.0.
  The previous Espresso version failed before UI assertions on the test phone.
  The replacement InputManager access is documented in the
  [official AndroidX Test release notes](https://developer.android.com/jetpack/androidx/releases/test#espresso-3.7.0).
  Production dependencies are unchanged.
