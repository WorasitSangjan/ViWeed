# Short grower follow-up

Implemented 2026-10-19 while height/area calibration remains pending. This is the
first second-stage input/precaution workflow, not a completed product/rate engine.

## Grower flow

Analysis history -> open Analysis -> Get detailed guidance -> Vineyard conditions:

1. Vineyard location: Country and State / region, entered by the user. Leave
   blank if unsure. No current GPS lookup, country assumption or location label
   parsing is used. These fields save context; they do not implement regional
   product eligibility or change the current general precautions.
2. Vine age: First year, 2 years, 3 years, 4 years, 5 years or older, Mixed ages,
   or Not sure.
3. Current vine growth stage: Dormant / Before budbreak, Budbreak to flowering,
   Flowering to fruit set, Fruit development / Before harvest, After harvest,
   or Not sure.
4. Harvest expected this season? Yes, No, or Not sure.

No species, soil or application questionnaire is added. Each age/stage/harvest
field initially says Select; explicitly choosing Not sure is valid.
Save & view guidance activates after three selections. Back discards unsaved edits.
The form says: "Enter current vineyard conditions for today's guidance."
This refers to present-day management context even when the video is older.
Copy clarification built and installed on Samsung; three grower-form tests
passed, including the new/old wording assertions. Normal and small/enlarged
heading screenshots reviewed; production history hashes unchanged. Evidence:
build/grower_copy_20261019/. No form logic or recommendation rules changed.

Saved answers open directly through View detailed guidance, with Edit answers.
Later same-day refinement adds the app's existing clipboard/guidance icons to
the follow-up headings and entry button, preserving typography and bottom tabs.
Latest user correction removes only the Vineyard conditions heading icon;
Detailed guidance retains its icon. Native normal/small heading checks passed.
The follow-up shows full date/year timestamps for answers and the saved detection,
reuses the existing counts, and warns that an older video may not reflect current
weeds. No information is inferred from current phone GPS or recording metadata.

## Scope and safety

General vine-protection and harvest precautions depend on the three answers.
Country/state are saved and shown with answers, but not yet used to select local
products. The result explicitly says local product registrations have not been
checked. No new products, ingredients, rates, treatment approvals or treatment thresholds
are selected. Existing preliminary guidance is unchanged. In particular:

- Unknowns remain unknown; mixed ages do not become all mature vines.
- Vine age alone does not authorize a treatment.
- After harvest does not mean dormant.
- No harvest this season does not establish label-defined nonbearing eligibility.
- Three answers are insufficient for product-specific advice. Location, weed
  species/stage, current registration/label and conditional field/application
  information still need review before that future feature.
- Area/volume and counts are not recalculated, zero-filled or used as treatment
  triggers. Pending physical measurement validation is not bypassed.

The version-1 text is a conservative paraphrase of extension guidance reviewed
2026-10-19. Sources are expandable links, with a regional-authorization limitation:

- https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/
- https://ipm.ucanr.edu/agriculture/grape/herbicide-treatment-table/
- https://extension.psu.edu/field-guide-to-vineyard-herbicide-drift

These are not a new verified local product-label database or agronomic validation
of every possible field situation. Keep historical version-1 wording stable; add
a new guidance version for changed rules. Unsupported versions ask users to
review/save answers rather than silently applying current rules.

## Data and identity

GrowerContext is appended to SavedAnalysisRecord, not RowMetadata or detection
results. It stores typed age/stage/harvest values, answeredAtMillis,
guidanceVersion and optional vineyardCountry/vineyardRegion strings. These
location keys are additive in JSON schema 1; absent, null or wrongly typed keys
load as blank without losing the earlier answers. User entries are trimmed on
save/load. No new history columns are added. Analysis history appends a JSON field at index 63 (64 fields
total); all existing indexes, including location label at 62, stay unchanged.
Missing, malformed or unsupported schema data does not discard the analysis.

Saving targets the exact analysis ID, not a video path or source-video ID. Two
analyses of the same video keep independent answers. A missing/deleted analysis
cannot be recreated accidentally by saving an old form. Deleting an analysis
removes its attached context with the record. Detection result values are preserved.

AnalysisState now carries selectedAnalysisId for saved/recently completed results.
Completed detection saves its history record on the main dispatcher before
publishing that ID, keeping history edits serialized with UI actions. Inference,
sampling, tracking and measurement processing are unchanged.

Data stays local. No AI account, API call, video upload or cloud runtime is added.
Ask your AI can later reuse explicitly consented answers; reviewed product/rate
matching remains outside the implemented scope.

## Minimal-question constraint

The user's latest 2026-10-19 decision supersedes the earlier proposed Refine
options branching questionnaire: collecting every potentially useful input is
not practical for growers. The subsequent clarification allows essential data
that changes the answer; three is not a rigid question limit. The agreed compact
form is:

- Vineyard country/state (implemented; not current phone GPS location).
- Vine age.
- Current vine growth stage.
- Harvest expected this season?

Reuse saved metadata/results and prefill saved answers when editing. Allow Not
sure without blocking general contextual guidance. Keep preliminary results
available without this optional follow-up. Briefly explain why each input matters.
Ask additional questions only for a conclusion that actually needs them, such as
confirmed weed species for product-specific advice or actual treatment area for
spray-liquid planning. Country/state is geographic location, not physical area,
and does not by itself establish product eligibility. Do not add an automatic extra form,
chemical/nonchemical preference menu or basic nonchemical explanations.

Adapt the answer to what is known: concise contextual guidance, relevant
precautions and clear limits. Do not imply that these context answers authorize a
product, rate or mixing instruction. Unknown species, jurisdiction, label
restrictions or application facts cannot be invented. A No harvest answer is
not label-defined nonbearing authorization. Camera-view area and assumed weed
volume are not calibrated treated area or a chemical-dose basis.

A future product-specific feature requires a separately agreed, practical flow
and verified regional label requirements; it is not the next automatic set of
questions. No Refine options button or further conditional questionnaire is
implemented. Country/state now use the existing SetupField components and
AdaptivePair layout: side by side when space permits, stacked on narrow screens
or at enlarged text sizes. Back discards unsaved location edits too. Legacy
locations remain blank. Do not infer vineyard location from current GPS or claim
regional product/rate matching is implemented merely by adding these fields.

## Verification

Latest country/state addition: debug APK and test APK build, unit tests and lint
passed. Four grower-context persistence tests and five calibration/label history
regression tests passed on Samsung SM-S928U1 using isolated test preferences.
Coverage includes missing legacy keys, malformed location values, trimmed inputs,
Unicode/separators, exact analysis ID updates and unchanged detection results.
The new unit check confirms location alone does not change the general guidance.
Production APK installed in place; both production history checksums unchanged.
After the user unlocked the phone, all three updated UI flow tests passed:
414 dp / normal text, 320 dp / 1.5 font scale, and failed-save recovery. Checks
cover location entry, saving/reopening, edit prefilling, Back discarding unsaved
changes, blank locations/Not sure answers, independent analyses of one video,
source disclosure and text clipping. Six screenshots were reviewed together;
fields are side by side at normal size and stack at narrow/enlarged size, with
no overlap or clipped labels. Evidence: build/grower_location_20261019/.
The initial run was blocked by the clock screensaver/keyguard (window focus),
not an app assertion; rerun passed once ViWeed was visible and unlocked.
Production history checksums remained unchanged after UI checks. No new regional
rule engine or chemical recommendation validation is claimed.

Earlier three-question implementation verification (before country/state):

Evidence is retained locally under build/grower_questions_20261019/.
Builds/lint and all 180 unit tests passed. All 16 final Android tests passed on
Samsung SM-S928U1. Screenshots at 414 dp / normal text and 320 dp / 1.5 font
scale were reviewed in a bounded initial/confirmation pass. Final source
expand/collapse checks passed. Production APK installed in place; video/analysis
history checksums were unchanged after tests, using isolated test preferences.
Unit and native-device checks cover rule branches, all 126 answer combinations,
history compatibility, two analyses of one video, reopening/editing, unsaved Back,
unknown answers, failed-save recovery, source expansion and small/enlarged layouts.
This checks software behavior, not chemical efficacy or field measurement accuracy.
