# Project follow-ups

Recorded from the user's request on 2026-10-13. These are pending tasks, not
completed features or guarantees. Keep these notes with the project when
continuing development.

Detection results layout, 2026-10-28: headline, merged weed-detection group,
visible volume, limit section and italic explainers. See
DETECTION_RESULTS_LAYOUT_20261028.md. Pending: Stage 2 Detailed guidance
(ingredient-only options ordered by fit, collapsed precautions, label-rate
ranges with sources after the user approves the extracted data).

## Current agreed roadmap (2026-10-14)

Latest compact Detailed guidance, 2026-10-23: the user found the full answer too
long. Keep saved detection counts and the two weed-check bullets visible, with
one reference-only notice. Your vineyard, Vine and harvest precautions, Local
checks and the existing-weed ingredient list now start collapsed behind the
shared chevron controls. The precaution header explicitly says to review before
choosing treatment; ingredient-list preview shows the reference count. Specific
warnings/statuses remain beside each revealed reference. Prevention, conflicts,
source links and full conditions remain separate and accessible. Moved the
exact-label qualification to Before choosing a treatment; do not repeat it across
the initial view. No copy/rules/data removed, no rate selected, no history change.
Build/lint, 292 JVM tests and 20 native cases pass. Normal, narrow/large-text and
landscape screenshots inspected; closed/open/close, all restrictions/sources,
saved-answer navigation and error recovery checked. No new design suppressions.
Installed on Samsung; real histories match the fresh baseline, preserving the
user's changes since the previous task. Evidence: work/guidance_disclosures_20261023/.

Latest worked-example Detailed guidance, 2026-10-23: implemented the approved
plain-language answer pattern in the existing saved-conditions flow. All 26
scenario rules now have exact-source short bullet summaries (18 added); original
conditions, priorities, sources and restrictions are unchanged. Grouped vineyard
answers before their 13 sp update date and made the detection basis 16 sp body
text. Ingredient references still follow the saved weed groups; precautions,
prevention-only uses, conflicts and sources remain available without endorsing
a brand, selecting a rate or converting canopy area/volume into chemical amount.
Build/lint, 292 JVM tests and 17 native cases pass, including the California
worked example at normal, narrow/enlarged-text and landscape sizes, all conditions
and precautions, saved-answer navigation and error recovery. Screenshots checked;
no new design suppressions. Installed on Samsung; actual histories unchanged.
Evidence: work/guidance_example_20261023/ and DETAILED_GUIDANCE_REVIEW_20261022.md.

Latest Analysis Result / Vineyard conditions polish, 2026-10-23: aligned both
pages with shared typography and semantic colors. Page titles are bold ink;
selected-video context is muted supporting text. Preserved the approved green
Detection Results and blue Basic control guidance sections; the conditions
form keeps a plain background and no icon. Standardized compact action labels,
48 dp minimum action heights, error text and neutral valid measurement values.
GPS/filename metadata now uses the full card width below the title and badge.
No wording, calculations, guidance rules, saved answers or persistence changed.
Build/lint and 292 JVM tests pass. Nine final native cases pass across normal,
narrow/enlarged-text and landscape layouts, dropdowns, navigation, confirmations,
save/reopen/cancel and save-error recovery. Initial test-Activity interruptions
were followed by a passing dedicated form rerun; logs retained. Screenshots
confirmed without further edits or new design suppressions. Latest app installed
on Samsung; actual video/analysis histories match pre-task checksums. Evidence:
work/results_conditions_polish_20261023/. This supersedes the earlier blue
conditions title noted below; the plain/no-icon structure remains unchanged.

Latest Vineyard conditions title refinement, 2026-10-23: removed the pale-blue
heading band and its inset padding on the conditions form only. The blue title
now aligns with the form fields on the plain app surface. Blue controls and
selected-option accents remain; no full-page blue background or icon added.
Detailed Guidance retains its existing highlighted heading. No questions,
validation, saved answers or guidance logic changed. Build/lint and 292 JVM
tests pass. Verification evidence: work/conditions_plain_header_20261023/.
All three native form-flow tests pass, covering normal/narrow layouts,
save/reopen/edit/cancel, per-analysis answers and failed-save recovery. Pixel
checks confirm the plain form heading matches the parent background while
Detailed Guidance retains its blue band. A white-strip mismatch found in the
first screenshots was corrected by removing the form heading background
entirely. Final screenshots confirmed; no new design suppressions. Installed
on Samsung; real video/analysis histories and saved limits unchanged.

Latest Basic control guidance header, 2026-10-23: added the existing sprout
guidance vector, tinted blue at 24 dp, to both missing-answer and expandable
saved-answer states. Header now uses headlineMedium (24 sp), matching the
Detection Results section level; smaller subsection headings are unchanged.
Added heading accessibility semantics, retained the disclosure chevron, and
verified one icon per state. Other disclosures retain their previous defaults.
Build/lint, 292 JVM tests and six native executions pass at normal/narrow sizes.
Screenshots reviewed without clipping or new design suppressions; app installed,
saved histories/limits unchanged. Evidence: work/guidance_header_20261023/.

Latest approved excess-area wording, 2026-10-23: above-limit bullet 2 explicitly
says Estimated weed area exceeds your limit by [area] ([relative]%). Added
Review Basic control guidance below to help plan weed control in that same
bullet, only when the blue block is present. No extra Next step line or action;
zero limits omit relative percent. Other states and all arithmetic, thresholds,
history and guidance rules are unchanged. Build/lint and 292 JVM tests pass.
Installed on the Samsung. After the user unlocked it, six focused native
executions pass at normal and narrow/large-text sizes. Screenshots reviewed:
longer bullet wraps, both navigation paths work, and no duplicate action or
new design suppression. Real histories and saved limits unchanged. Current
build, native logs and screenshots: work/weed_limit_hint_20261023/.

Latest single guidance action, 2026-10-22: removed the duplicate above-limit
Next step sentence/link and kept the blue Basic control guidance block to
resolve the user's duplication concern. The blue action still opens questions
or saved guidance for the selected analysis. Numeric comparisons, optional limits, safety scope and all guidance
content remain unchanged. This supersedes the earlier above-limit link entry
below; removed its unused wording key and green-section navigation plumbing.
Build/lint, 292 JVM tests and 6 focused native executions pass. Normal/narrow
screenshots reviewed with no clipping or new design suppressions. Installed
on the Samsung; saved histories and limits match the pre-task baseline.

Latest Detailed Guidance review, 2026-10-22: existing-weed references appear
first; prevention-only uses and conflicts have separate expandable sections.
All use assessments, warnings, restrictions and sources are retained; conflicts
cannot appear as options. Connected the missing plain-language summary provider
and added eight exact-source scenario summaries. Removed repeated generic
notices, not product-specific safety requirements. No ingredient rules, rates,
thresholds, measurements or histories changed. See
DETAILED_GUIDANCE_REVIEW_20261022.md for scope, evidence and verification.
Build/lint, 292 JVM tests and 12 native tests pass. Normal/narrow screenshots
reviewed; no new design suppressions. App installed; real histories and saved
limits unchanged. Initial lock interruption resolved with a test-only activity
keep-screen-on flag, not a phone timeout-setting change.

Latest above-limit next step, 2026-10-22: added one planning line below the
numeric bullets, only for valid above-limit comparisons. Inline blue Get/View
detailed guidance reuses the existing selected-analysis callback: questions
if conditions are missing, saved guidance otherwise. No new urgency cutoff,
automatic treatment, product/dose selection or measurement/history change.
Below/at/unset/invalid comparisons remain unchanged; existing blue actions stay.
Build/lint, 288 JVM tests and 8 focused native executions pass. Touch-activated
inline-link navigation, missing/saved conditions, cancellation, other-analysis
context and hidden states verified at normal/narrow sizes. Screenshots reviewed;
no detector findings/suppressions. App installed; real histories unchanged.

Latest limit readability revision, 2026-10-22: two short shared-style bullets
for Your limit and area above/below (relative percent higher/lower). At/zero
cases preserved; missing measurements use one recovery bullet. Bracketed scope,
unset invitation/action group and editor stay intact. No math/history changes.
Build/lint, 288 JVM tests and 6 focused native executions pass. Normal/narrow
captures reviewed; no clipping/detector findings or new suppressions. App
installed with saved limits and histories unchanged.

Latest naming agreement, 2026-10-22: Preliminary Results -> Detection Results;
Preliminary interpretation -> Your Weed Area Limit. Set/Edit/Save/Remove Limit,
comparison status, input, reasoning and guidance return links updated together.
Full input prompt wraps above a short Limit (%) field on narrow screens.
The grower-defined percentage, area math, stored target fields and guidance
rules are unchanged. Limit does not mean a validated instruction to spray.
Build/lint, 288 JVM tests and 13 focused native executions pass; normal/narrow
screens inspected, no new detector findings/suppressions. Existing limits and
history unchanged; app installed. See PERSONAL_COVER_TARGET.md for evidence.

Latest wording simplification, 2026-10-22: Measurement notes now starts with
monitored ground and follows the measurement order. Grouped the optional-target
invitation directly with Set cover target. Removed generic monitoring,
control-focus and amount paragraphs after Target weed area; retained numeric
comparison, target scope and existing separate blue guidance/safety. No
calculation, history or database-rule change. This supersedes the prior
control-focus copy in the green interpretation, not the area audit below.
Build/lint, 287 JVM tests and 38 native presentation executions pass at normal
and narrow/large-text sizes. Screenshots inspected, no detector findings or
new suppressions. App installed; saved histories/targets unchanged.

Latest area/target refinement, 2026-10-22: inspected saved raw class areas and
found a two-decimal rounding collision, not a total=class assignment error.
Added distinguishing decimals, smaller muted class rows, ground monitored
first, and scope note under target status. Personal targets now compare physical
area and a percentage relative to target area (zero-safe). Added detected-group
control focus but no herbicide dose: product/formulation, application method,
treated area and label checks remain prerequisites. See AREA_TARGET_REVIEW_20261022.md.
Build/lint, 287 JVM tests and 45 native executions pass. Normal and narrow
captures reviewed; no clipping/detector findings or new suppressions. Two
complete saved mixed-area breakdowns reconcile arithmetically. User data and
saved targets unchanged; physical-scale validation remains pending.

Latest 2026-10-22 revision: grouped green results and personal cover target.
See PERSONAL_COVER_TARGET.md. Weed detection, Area (total plus monocot/dicot
areas and monitored ground), Volume and Measurement notes precede cover and
composition. Removed total count and What this suggests from production UI.
Preliminary interpretation now compares cover with an optional per-analysis
grower target, default unset. Above/at/below is monitoring support, not a
validated spray threshold or dose. Metric physical volume is m3, US ft3;
liquid units unchanged. Appends nullable target at history field index 64.
Inference, counting, area/volume formulas and chemical database are unchanged.
Independent field-scale validation remains pending. Older entries below are
development history and may describe superseded presentation.

Grouped-target verification: build/lint, 283 JVM tests and 41 final native
executions pass across normal and narrow/large-text layouts. Target editing,
removal, old records, persistence failure and analysis isolation checked.
One alignment correction confirmed; no detector findings/new suppressions.
Updated app installed; real video/analysis history hashes unchanged; test APK
removed. Evidence is in work/wording_library_20261022/.

2026-10-22 decision wording / safety grouping: user chose treatment-versus-
monitoring support. Replaced the extra density takeaway with conditional field
checks using the selected analysis's saved vine age. Added conservative
young/mixed/established and field-verified no-count cases; missing conditions
request answers, invalid results do not produce management takeaways. This is
not an automatic spray-or-wait algorithm or a validated numerical threshold.
UC IPM and PNW vineyard sources reviewed; provenance/limits are recorded in
PRELIMINARY_DECISION_RULES.md and linked from the reasoning screen. Volume does
not select treatment. Disclaimer action is amber; weed-specific precautions is
one expandable row inside blue control guidance, not a third production card.

Decision/safety verification: build/lint, 275 JVM tests and 32 final native
executions pass at normal/narrow-large-text sizes. Saved age changes update
wording without changing measurements; invalid results do not imply monitoring.
Amber disclaimer and expanded precaution text inspected. One wording-shortening
correction and confirmation; no detector findings or new suppressions. App
installed; histories unchanged. No automatic treatment cutoff or dose added.

2026-10-22 two-stage results: green Preliminary Results remains the measurement
section. A separate blue Basic control guidance section owns Get/View detailed
guidance. Production ingredient references require saved vineyard conditions for
that analysis. Questions, selection accents, save action and guidance/source
links use blue. Cancellation/failed saving must not unlock references. No
10% treatment cutoff, measured-height classification, volume-based spray dose
or fixed recheck date was added. Those examples require validated methods and
local agronomic/label support, not just new wording. UC IPM grape integrated
weed-management guidance reviewed; see PRELIMINARY_RESULTS_20261022.md.

Two-stage verification: build/lint, 273 JVM tests and 32 final native executions
pass across normal and narrow/large-text layouts. Save/cancel/failure/re-entry
and cross-record gating verified. Screenshots inspected, no detector findings
or new suppressions. App installed; video/analysis histories unchanged.

2026-10-22 compact standalone results: heading moved into its own green band,
redundant subheading removed, count labels shortened, spacing tightened while
font sizes and touch targets remain. What this suggests now combines supported
count/area mismatch interpretation and estimated count density for repeat-pass
comparison, or a relevant group-coverage check. No severity/treatment cutoff,
volume-derived height claim, chemical selection, inference or history change.

Standalone-results verification: build/lint, 273 JVM tests and 30 final native
presentation test executions pass. Normal/narrow screenshots inspected and
value/unit wrapping improved. Density is suppressed for invalid camera-scale
inputs, not only missing ground area. App installed; histories unchanged; no
detector findings or new suppressions.

2026-10-22 result terminology/notes: clarified Estimated weed area (ft2/m2)
versus Weed cover (percentage), and made Ground monitored visible. Measurement
notes moved inside the green preliminary-results band. Replaced the nested
explanation with short formula/method bullets; removed repeated counts,
interpretation, next-step advice and frames from notes. Assumed/unconfirmed
height, green-material limits and non-spray/non-rate volume limits retained.
Calculation, chemical and saved-data rules unchanged.

Terminology/notes verification: build/lint, 267 JVM tests and 28 native test
executions pass at normal and narrow/large-text sizes. Three captures inspected,
no layout findings/suppressions. Updated app installed; history hashes unchanged.

2026-10-22 four-result restoration: user wants monocot count, dicot count, area
and volume visible above the comparison. Restored all four without duplicating
them in measurement notes. Missing values are red, underlined Unavailable actions
that toggle their own inline explanation. A brief height-assumption qualifier
stays beside a usable volume. Values, validation and calculation rules unchanged.

Four-result verification: build/lint, 267 JVM tests and 26 native presentation
test executions pass across normal and narrow/large-text layouts. Missing-value
actions expand/collapse independently without clipping. App installed, histories
unchanged, no new detector findings or suppressions.

2026-10-22 compact preliminary results: implemented the proposed cover-first
summary, denominator-labelled monocot/dicot split and direct detailed-guidance
action. Basic control references and measurement notes are expandable. Area
fallback/validation and all reference limits remain; no new severity, height,
quality or distribution claims. Chemical data, detection/calculations and history
formats unchanged. See PRELIMINARY_RESULTS_20261022.md.

Compact-results verification: build/lint, 267 JVM tests and 24 final native
presentation test executions pass. Normal and narrow/large-text overviews
inspected, chart pixels/accessibility checked, updated app installed. Both
history hashes unchanged; no new design-detector findings or suppressions.

2026-10-22 wording library: preliminary result sentences and reference-scope /
species-check wording are centralized in one offline properties catalog. The
existing result screen reads it; the compact mockup is still a preview. Removed
the agreed redundant second interpretation bullet and existing-grass/broadleaf
category lines when the result already identifies the group. Prevention/unknown
headings and all safety/source details remain. Chemical databases, calculations
and history formats unchanged. See RESULT_WORDING_LIBRARY.md.

Wording verification: 263 JVM tests and 22 native presentation test executions
pass across normal and narrow/large-text layouts; build/lint pass. Android's
template-brace regex compatibility corrected. Test-only AndroidX dependencies
updated for the phone's Android version; production dependencies unchanged.
Both guidance captures inspected. App installed, history hashes unchanged.

Detection-linked control interpretation: user rejected the standalone comparison
panel. Basic control guidance now explains validated weed-area share (or an
explicit count-share fallback) and its relevance before each group's ingredient
references. No percentage-based threshold, ranking, dose or database change.
See RESULTS_LAYOUT_20261020.md and PLAIN_LANGUAGE_RESULTS_20261020.md.

2026-10-21 visual emphasis refinement: counts/area/volume are one soft Detection
summary; interpretation is a stronger green band. In Basic control guidance,
weed-type headings and reference ingredients receive stronger blue highlights.
Text sizes, data, restrictions and calculations are unchanged. See
RESULTS_LAYOUT_20261020.md for scope and verification.

2026-10-21 preliminary reading tones: detection/count/area/interpretation share a
soft-green band; Basic control guidance uses a soft-blue band. Text stays dark
and actual errors stay red. Typography, wording, calculations and guidance rules
are unchanged. See RESULTS_LAYOUT_20261020.md.

2026-10-21 preliminary report layout: aligned label/value rows replace measurement
paragraphs, with a short main interpretation and tighter ingredient-reference
groups. All measurement validation, saved values, units, ingredients and safety
details are retained. Technical explanation remains expandable. See
RESULTS_LAYOUT_20261020.md for scope and verification.

2026-10-21 disclaimer formatting: short reference-scope and volume-limitation
notes in Preliminary Results use square brackets and muted 14 sp text. Main
results, interpretation and actual errors remain unbracketed. Underlying data,
calculations and safety/source details are unchanged.

2026-10-20 Detailed Guidance reading-style continuation: matched the preliminary
type hierarchy, grouped vineyard information and consolidated routine notices.
Conflict labels stay red; label-review labels amber; all conflict/review reasons
stay visible in dark text. Paraquat certification/handling reasons remain red.
No source, assessment, calculation or saved data changes. Build/lint, 250 JVM
tests, database checks and 20 native store tests pass. After unlock, 29 native UI
test executions passed across normal and narrow/large-text layouts; four views
inspected. Both history hashes unchanged; test-only package removed.

2026-10-20 Preliminary Results reading-style correction: user disliked competing
type sizes and frequent red warnings on orange. Changed only preliminary/results
precautions to a white/neutral surface, consistent text roles and one neutral
label-scope note. Real data problems stay red; full safety wording remains
accessible. Actual area failure reasons now appear in place, without a false
missing-area warning for legacy treatment-area fallback. Detailed Guidance,
databases and calculations unchanged. See RESULTS_LAYOUT_20261020.md.

Reading-style verification: 250 JVM tests, build/lint and 18 final presentation
test executions passed across normal and narrow/large-text layouts. Neutral
surface/type roles and red-only-for-problems checked; all precautions retained.
Six screenshots inspected. Updated app installed; histories unchanged.

2026-10-20 results layout: approved separating Preliminary Results into counts,
measurements, interpretation and basic control guidance. Detailed guidance uses
a compact detection summary with a link back, followed by vineyard-specific
checks and expandable ingredient conditions. Conflicts, label-review and
paraquat warnings remain visible. Database, measurement formulas and history
formats unchanged. See RESULTS_LAYOUT_20261020.md for scope and verification.

Layout verification completed after phone unlock: 27 native UI test executions
passed across normal and narrow/large-text layouts, including return navigation,
source access and preservation of every ingredient condition and application note.
Together with 20 native store tests and 250 JVM tests, all checks passed. Seven
screenshots inspected; both history hashes unchanged; test-only package removed.

2026-10-20 plain result wording: user asked to keep existing data and add simple
sentence patterns. Shared measurementSentences now describes weed-covered area,
monitored ground, cover percentage, valid per-group area comparison (independent
of count majority) and the saved volume's assumed-height limitations on both
result pages. No treatment threshold, dose or spray-water estimate is introduced.
Vineyard and herbicide sections have short explanations of what their checks and
options mean. Original source restrictions/database/history retained. See
PLAIN_LANGUAGE_RESULTS_20261020.md; measurement accuracy still needs field validation.

Plain-wording verification: build/lint and 249 JVM tests passed; 25 Samsung
native test executions passed across normal and narrow/large-text layouts.
US/metric results checked and screenshots inspected. Installed on Samsung;
saved video and analysis histories unchanged. No measurement formulas or
chemical database records changed.

2026-10-20 CDMS comparison: user requested checking our records AND incorporating
useful information. Searched all 19 existing references; compared selected
marketed specimens individually. Liberty 280 SL and Weedar 64 marketed specimens
lack the grape sections in our federal master references. Surflan had no exact
search match; Karmex returned a different DF registration. These now require
label review, not implied permission or a claim of cancellation. California
revision checks added for glyphosate/pendimethalin. More specific EPA-corroborated
repeat-application and flazasulfuron weed-stage limits incorporated. Catalog .2,
matrix 20, 19 ingredients / 20 uses / 78 rules. Known conflicts remain visible
alongside review requirements. CDMS raw database not imported. See
CDMS_LABEL_COMPARISON_20261020.md for the 19-record audit and unresolved scope.
These are selected-source checks, NOT full label/state-registration validation.

CDMS-update verification: build/lint, 240 JVM tests, 5 integrity tests and 17
Samsung native/UI tests passed. 414 dp / normal and 320 dp / 1.5x warning
screenshots inspected. Updated app installed; both history hashes unchanged.
Test-only package removed. Remaining research priorities are the master-versus-
marketed grape-use gaps, current exact historical-product replacements and live
CA/OR/WA registration/container checks, not adding more unverified ingredients.

2026-10-20 scenario-coverage research: user asked whether the database supports
all combinations of existing questions. Added vineyard_scenarios.json with 26
sourced rules, 12 official/extension sources and six explicit unresolved fact
groups, alongside (not replacing) the 19-ingredient / 20-use / 73-rule catalog.
Detailed guidance and example exports now read this database instead of legacy
hardcoded general copy. Age/stage combination rules, harvest, weed-group and
CA/OR/WA local checks select one note per topic; unknown/out-of-scope conditions
do not become facts or approvals. No additional required questions. Sources
and limits contains provenance and still-unconfirmed inputs, including exact
dates, species, soil, grape type, treatment band/history and label-required EPA
bulletin checks. Source review expires for maintenance after 90 days; malformed,
ambiguous or uncovered data fails closed. This is NOT complete real-field,
current-registration or product/rate validation. See
VINEYARD_SCENARIO_COVERAGE_20261020.md and the reproducible audit script.

Scenario-coverage verification completed: build/lint and 238 JVM tests, source
audit across 4,410 combinations, four existing catalog integrity checks, 17
native data tests and 17 UI/form tests passed. Normal/enlarged-text screenshots
reviewed. Eight illustrative exports now use the production scenario database
and correct catalog-review dates. Samsung update installed without history
changes. This is software/source-traceability coverage, not 4,410 validated
herbicide treatments; independent agronomic/current-local-label review remains.

2026-10-20 connected guidance: Preliminary Results must provide useful
interpretation of the actual detection, not only generic categories. Detailed
guidance must extend the same saved detection with vineyard age, vine stage,
harvest and location. A shared evidence model now explains class counts/shares,
majority and minority groups, valid approximate green/surveyed areas and missing
measurements. Each detailed ingredient reference explains which detected group
it relates to, partial coverage and prevention-only limits. Count shares never
mean ground cover or pressure. Invalid counts/stale categories are guarded;
existing label-specific scenario rules and sources are retained. No inference,
counting, physical measurement, database or history changes. See
CONNECTED_DETECTION_GUIDANCE_20261020.md for examples, limits and verification.

Connected-guidance verification: build/lint and 233 JVM tests passed, plus four
catalog checks and 13 native catalog tests. After unlocking Samsung, 15 native
guidance/form checks passed, followed by seven recommendation checks at normal
size. 320 dp / 1.5x and 414 dp / 1.0x screenshots reviewed without overflow.
Initial test-selector ambiguity and notification-shade focus failures were
resolved without changing safety copy. Final APK installed; history hashes
unchanged. These are implementation/UI checks, not field/agronomic validation.

2026-10-20 ingredient-first presentation: user does not want brands in main
guidance. Herbicide guidance now uses active-ingredient headings, use purpose,
conditions/status and expandable Precautions. Exact brand/formulation/EPA/label
identity remains behind Sources, not presented as an endorsement. Restrictions
stay specific to reviewed labels, never all products with the ingredient. Eight
exact reviewed neutral-copy equivalents preserve limitations without stripping
unknown text. Database/evaluator/history unchanged. See INGREDIENT_GUIDANCE_20261020.md.

Ingredient-first verification completed on the unlocked Samsung: 226 JVM tests,
four catalog checks, 13 native catalog checks and eight guidance/questionnaire UI
tests passed. 414 dp and 320 dp / 1.5x text screenshots reviewed. All 19 ingredient
precautions tested with brands hidden; Sources retains exact identities. History
hashes unchanged; production update installed. Initial test-only substring false
positive (Mission within permission) corrected without changing safety wording.

2026-10-20 ingredient coverage expansion: 19 exact EPA label references map all
19 original ingredients, with 20 use patterns and 73 scenario rules. This is
reference coverage, not 19 currently approved products. Historical/parent-only
sources and all state/container registration gaps stay explicit. Matrix version
19 now derives ingredient notes and sources from the same detailed records;
original v18 is archived byte-for-byte in docs/archive. No preliminary candidate
rules, thresholds, rates, model logic or saved results changed. Evidence, exact
labels and remaining review work: HERBICIDE_DATABASE_EXPANSION_20261020.md.

Follow-up phone verification: user unlocked Samsung; seven guidance/questionnaire
UI checks passed, including 320 dp / 1.5x text and 414 dp layouts. Screenshots
reviewed, expanded details/recovery/navigation verified, no visual edits needed.
These add to 13 native catalog checks, 223 JVM tests and four Node consistency
checks. Production video/analysis history hashes remain unchanged.

2026-10-19 scenario database expansion: user approved making detailed guidance
depend on vineyard answers and selected California, Oregon and Washington first.
Schema 2 separates product identity/label version, use purpose, sourced scenario
conditions and partial label-use summaries. Initial expansion: four exact product
references, five use patterns, 27 rules; no new questionnaire. Existing answers,
including unknown/mixed ages, remain unverified unless conditions are actually
known. A preemergence product is not presented as control of detected emerged
weeds. Alion uses the 2025 EPA three-year standard pattern, not the expired older
five-year supplement; separate reset/replant exceptions are not assessed. Liberty
280 SL's 2026 federal snapshot is kept distinct from older Rely labels and Liberty
ULTRA. All products remain reference-only; state/container registration and other
essential conditions are not fully verified. No rates, mixing, spray volumes or
automatic treatment thresholds. Original Excel-derived assets/history preserved.
See VINEYARD_SCENARIO_DATABASE_20261019.md for evidence, maintenance and limits.
Final builds/lint, 223 JVM tests and 17 native checks passed, including 2,016
real-catalog input combinations, saved-answer isolation and normal/small-large-
text layouts. Installed on Samsung. Original source assets and both production
histories unchanged from this task's baseline; test APK/cache images removed.

2026-10-19 Record Video follow-up: reproduced an invisible GPS wait after tapping
Update GPS and Open Camera. The request used short-circuit any(), so only the
first enabled provider was registered; cached/low-accuracy single updates could
leave preflight waiting indefinitely. Record Video now always opens preflight;
the final command handles required permissions with visible denial/settings
recovery. GPS and network both request updates, accept only a new post-tap fix
with known accuracy <=20 m, and stop after success, backgrounding or a 30-second
timeout. Progress, a concise red error and retry replace the silent wait.
Late callbacks cannot launch the camera after leaving or after another request.
Camera-launch failure also gives visible feedback. Existing external-camera,
metadata and fresh-GPS requirements retained; no detection or estimation changes.
Verified builds/lint, 212 JVM tests and five native flow tests at both normal and
320 dp / 1.5x text settings. On Samsung, observed both location providers register,
visible progress and the actual camera launch after a new fix. Returned without
recording; original video history unchanged. Evidence:
build/record_video_fix_20261019/. The analysis-history file was independently
modified at 22:04, before these code edits; do not overwrite user history or claim
its earlier checksum is unchanged.

2026-10-19 app-wide visual polish: user requested consistent font styles, text
sizes and color theme. Preserved the existing native font, green identity,
layout, copy and workflows. Centralized all screen hex colors, completed the
Material light palette/selection/default ink roles, improved contrast, and
standardized page/section/card/prose/helper/metadata/command/badge roles. Metadata
is 13 sp; main prose 16 sp; emphasized recommendation text retains 18 sp.
Read-only metadata and pending values no longer look like green success; safety
precautions retain all wording with a quieter 14 sp body. No calculation,
model, recommendation-rule, GPS or storage behavior changes. Standards and
verification details: APP_VISUAL_STANDARDS_20261019.md. Builds/lint and 208 unit
tests pass; 33 native test/configuration cases cover the 14 main surfaces at
normal, small/enlarged and landscape sizes, forms, dropdowns, status colors and
real video playback. Original history checksums unchanged. Evidence:
build/visual_polish_20261019/. Existing fixed light mode retained; dark theme
activation and other physical phone models are not claimed.

2026-10-19 product-reference implementation: approved connecting saved answers
to structured product/use restrictions without a longer questionnaire. Added
an initial separate two-product catalog (Fusilade DX and Goal 2XL; three reviewed
grape weed-control patterns), dated label sources and a conservative evaluator.
Detailed guidance now explains condition conflicts and unresolved checks, with
expandable label details. Countries outside US, missing locations, uncertain
conditions and expired review windows cannot produce product approval. Local
registration is explicitly unverified; no Suitable status, rates or new treatment
thresholds. Original source assets and stored results remain unchanged. This
implements initial reference checking, not complete regional product matching.
See PRODUCT_REFERENCE_CATALOG_20261019.md for evidence, scope and remaining work.
Builds/lint and 203 unit tests passed; 15 native checks passed, including saved
analysis integration and normal/small-enlarged layouts. Installed on Samsung;
original asset and production history hashes unchanged. No new questionnaire,
detection/counting/area/volume change, AI or cloud connection. Keyboard-form
regression not rerun while the handset was at its clock/keyguard.
Unlocked follow-up: all three form flow tests subsequently passed on the
unlocked Samsung, closing that gap (18 native checks total). Normal/small
enlarged form/guidance screenshots reviewed; no further code changes. Test APK
removed, MainActivity reopened, production history hashes unchanged.

2026-10-19 preliminary safeguards (latest): user asked to fix the review findings
and suggested a higher threshold. No arbitrary replacement cutoff was chosen.
Cover is observational/unclassified; fixed camera-area spray-liquid calculations
and threshold-triggered mixing notes are disabled. A shared reference-only
policy guards new results and display copies of historical results, preserving
saved bytes and safety precautions. Ingredients are explicitly references, not
verified suitable choices. Inconsistent area gives a red warning and unavailable
cover rather than a high tier/zero/clamped value. Source matrix retained as-is;
regional product-label eligibility remains pending. No extra questions or model/
counting/area changes. See PRELIMINARY_GUIDANCE_SAFEGUARDS_20261019.md.
Final builds/lint, 192 unit tests and 21 native storage/results-screen checks
passed; normal/small-enlarged screenshots reviewed in initial/confirmation passes.
Installed on Samsung; production history checksums unchanged. Existing analyses
use the display safeguards without rerunning detection. Verified local product
matching and physical area/height validation remain separate pending work.

2026-10-19 recommendation review: see RECOMMENDATION_DATABASE_REVIEW_20261019.md.
Six rules / 19 ingredient rows are a reference matrix, not a verified regional
product catalog. Baseline findings: unverified cover thresholds drive treatment
wording/volume eligibility; saved answers do not filter candidates; organic-contact
spray coverage is generalized across categories; inconsistent area can exceed
100% cover; current label/jurisdiction evidence is not structured or enforced.
Database/rules unchanged during the review; subsequent safeguards above disable
those treatment implications. Verified product/label matching remains pending before suitable-product
claims without expanding the normal questionnaire. User requested no icon beside
Vineyard conditions: removed that heading icon only, retained Detailed guidance
icon and existing typography.
Debug builds, unit tests, lint and six Android UI/content tests passed; heading
screenshots reviewed at normal and small/enlarged sizes. Installed on Samsung;
both production history hashes unchanged. Recommendation math/assets unchanged.

2026-10-19 minimal-question decision (latest clarification): ask only for data
that changes the answer, not a rigid three-question maximum. User agreed to add
vineyard country/state alongside vine age, current growth stage and harvest
expected this season. Vineyard location is not current phone GPS or physical
treatment area. Country/state fields are now implemented as optional text inputs,
using the existing responsive field layout, saved per analysis and shown on
Detailed guidance. Missing legacy locations stay blank; no GPS lookup or regional
product matching is added. Reuse saved
metadata/results and answers; allow Not sure. Preliminary results remain usable
without completing the optional follow-up. The earlier proposed Refine options
branching questionnaire is superseded, not the active next task. Do not add an
automatic extra form, method-choice menu or basic nonchemical explanations.
Limit guidance specificity when facts are missing rather than burdening growers
or inventing safety information. Additional questions are conditional on the
requested conclusion, such as confirmed weed species for product-specific advice
or actual treatment area for spray-liquid planning. Briefly explain why an input
matters; do not collect everything up front. Context answers do not authorize product/rate
advice. Any future product-specific flow requires separately agreed practical
scope and verified requirements. Detection/counting/area calculations are unchanged.
Country/state update builds, unit tests, lint and nine native storage/regression
tests passed. Installed in place on Samsung; production video/analysis history
checksums unchanged. After unlocking the phone, all three UI flow tests passed,
including location save/reopen, unsaved Back, blank/unknown answers and failed-save
recovery. Normal and small/enlarged-text screenshots reviewed, no clipping or
overlap found. Initial keyboard-focus failures were caused by clock screensaver/
keyguard; rerun passed once unlocked. Evidence: build/grower_location_20261019/.
Details: SECOND_STAGE_QUESTIONS_20261019.md.

2026-10-19 follow-up presentation: Weed-specific precautions is now a compact
red disclosure, collapsed by default with a visible review reminder. Show/Hide
retains the complete original, deduplicated warnings; these vary by rule/type
and are not all identical boilerplate. Existing overall preliminary limitations
stay visible. Reused clipboard/guidance vector icons on follow-up page headings
and the Get/View detailed guidance button; no new bottom tab. Warning headers use
the compact title token; expanded warning reading text stays 16 sp.
Clarified Per-option carrier estimate as Reference spray liquid estimate, with
one shared note that alternative estimates must not be added and are not chemical
doses. The original 0.0561 L/m2 reference multiplied by surveyed area is unchanged;
it is not measured sprayer output or a calibrated mixing recommendation. Existing
camera-view/actual-spray-strip uncertainty remains. The previously proposed extra
questions were never shipped and are superseded by the minimal-question decision
above; see SECOND_STAGE_QUESTIONS_20261019.md.
Builds/lint and 180 unit tests passed; nine final Android UI checks passed at
normal and small/enlarged-text sizes. Screenshots reviewed; multiline disclosure
padding corrected in the confirmation pass. Installed on Samsung; both user
history files unchanged. Evidence: build/guidance_compact_20261019/.

2026-10-19 short second-stage form: user preferred only vine age, current vine
growth stage and harvest expected this season, with Not sure allowed. Implemented
the analysis-linked form, local saving/edit/reopen, timestamps and conservative
vine-protection/harvest precautions. Source links and limitations are grouped.
No product/rate selection, new treatment rules in the chemical database, AI or
cloud connection is implemented. See the latest minimal-question constraint above.
See SECOND_STAGE_QUESTIONS_20261019.md. Context is appended at history column 63;
exact analysis IDs keep multiple analyses of a video separate. Detection/counting/
area/volume outputs are unchanged. Physical validation still remains pending.
Builds/lint, 180 unit tests and 16 Android tests passed; normal/small enlarged
layouts reviewed. Installed in place on Samsung; user-history files unchanged
after isolated tests. Local evidence: build/grower_questions_20261019/.

2026-10-19 detection terminology: user approved Detection mode with Quick check
(3 fps), Standard check (5 fps; recommended), and Thorough check (8 fps). The
selector uses plain-language descriptions and smaller frame-rate labels. Progress
and analysis badges use the same names, including legacy saved results. Stable
stored labels Fast/Standard/High, intervals, frame limits, confidence, model and
counting/area behavior are unchanged. Unknown saved mode strings remain visible,
not guessed. Analysis headers use the existing responsive layout pattern so
longer badges do not squeeze titles on small screens or at enlarged font sizes.
Builds/lint and 174 unit tests passed. Five final Android checks passed: mode
selection/start callbacks at normal and small/enlarged-text sizes, existing rate
selection, and full main-surface layout audits at 414 dp/1.0 and 320 dp/1.5.
Screenshots reviewed; user-history checksums unchanged. Installed on Samsung.
Evidence: build/detection_mode_20261019/ (including retained initial test output;
the initial start-callback assertion was a fixture wiring error, corrected with
named arguments; the crowded small-screen badge was fixed before final checks).

2026-10-19 flexible grower identification: implemented Location / label (optional)
in Mounting setup and Edit video setup. Block/Row remain optional behind Add/Hide;
new setup no longer defaults to Block A / Row 4. Saved videos/analyses prefer the
label, then legacy Block/Row, then a date/time name based on the source video's
save/import ID. Filenames/IDs and existing histories are preserved. Label columns
are appended with JSON escaping; legacy record indexes remain unchanged. Builds,
lint, 172 unit tests and 15 focused Android checks passed; normal/small enlarged
text screenshots reviewed. Installed in place on Samsung. Both user-history files
had unchanged checksums after testing. Read OPTIONAL_LOCATION_LABEL_20261019.md.
No counting, area, volume or recommendation logic changed.

2026-10-19 calibration-reference memo: user will look up the irrigation pipe's
height; no measured value has been supplied. See
AREA_CALIBRATION_REFERENCE_PLAN_20261019.md for the preserved plan and video
identity. Encoded media confirms phone import_20260831_231130.mp4 matches
Weed_VDO_5/20250801_083355.mp4; container metadata differs, so do not infer
calibration from that identity. A measured ground rectangle supports area
validation; a vertical ruler supports height validation; a known pipe height is
an additional check, not automatically sufficient calibration. No reference
workflow or pipe-height correction is implemented. The planned edge-rejected
box/pixel-ownership fix also remains pending, not an installed v4 change.

2026-10-17 Depth Anything experiment: user approved using the linked project.
Prepared a separate local runner with pinned official V2 Small outdoor metric
code/weights, raw depth arrays, fixed-scale previews and versioned reports. It
ran on three original vineyard frames using this Mac's MPS backend, plus a CPU
smoke test; seven offline wrapper tests passed and a frame matched upstream
inference exactly. Predicted scene medians around 5-6 m remain unvalidated and
conflict with working close-ground mounting assumptions. No automatic weed
height/volume, segmentation or Android integration was activated. No field data
was uploaded or saved app results changed. Read DEPTH_ANYTHING_EXPERIMENT_20261017.md
and the retained raw reports. Next: controlled ruler/depth/ground-plane validation,
not feeding these unvalidated predictions into area or recommendations.

2026-10-17 area selection update: user approved preferring complete observations
over late partial views. Production area v3 now takes the median of up to five
highest-confidence edge-safe observations per existing track, preserving better
samples from clipped replacements. It does not change counting v19, green-mask
thresholds, projection geometry, FOV or source metadata. Edge-only tracks give
an explicit red incomplete-view reason instead of a misleading full total.
See AREA_SAMPLE_SELECTION_20261017.md and its raw replay/pipeline evidence.
Frozen-ID replay reproduced old 0.6328374157 m2 exactly; 17/97 IDs lack edge-safe
views. For the same 80 eligible IDs, old/new subtotals are 0.4637191944 /
0.4773545445 m2. These are not full totals or physical validation, and this does
not resolve the user's expected 3-4 m2. Continue camera-scale and weed-mask
validation before volume. Saved analyses are unchanged; new detections use v3.
Installed in place on Samsung SM-S928U1. All 168 unit tests, builds/lint and
seven Android tests passed, including six calibration cases and all seven
existing reviewed counting relationships. No whole-row field accuracy claim.

Other user clarifications from 2026-10-15: actual monitored strip is visually
estimated around 1-1.5 m; ATV speed working estimate is 3.5 mph. Continuous
travel over roughly 83 seconds would be about 130 m, not saved 55 m, but stops
and original recording details are unconfirmed. Neither estimate was written
into metadata. Row length affects monitored area/cover percentage, not projected
green area of each tracked weed. A 30-degree Back-app reading converts to 60
optical degrees in the current input; do not silently reinterpret old metadata.

Read DEVELOPMENT_ROADMAP_20261014.md for the preserved AI, second-stage inputs,
height/volume and user-owned Colab decisions. The user now prioritizes height/
volume first and asked to prepare experimental code before ruler measurements.
HEIGHT_VOLUME_PROTOTYPE_20261014.md describes the isolated geometry prototype,
assumptions, validation manifest and runner. This is not active on-phone height
measurement; AI/Colab account connections are also not implemented. Prioritize
user-owned AI access with answers inside ViWeed; do not promise generic consumer
AI login is sufficient or replace it with a shared developer-paid account.

Height prototype checkpoint: isolated calibrated top/base and assumed-box-edge
estimators, source/failure labels, per-track representative heights and guarded
canopy-volume helper are prepared. A JSON annotation/ruler validation harness
runs the same Kotlin code on Android; no duplicate Python geometry algorithm.
Build/lint, 153 unit tests (14 new) and two synthetic Android checks passed.
Raw evidence: height_geometry_synthetic_validation_20261014.json. No field
accuracy is established, and no production height/volume calculation was changed.

97-weed area concern: user questioned 0.63 m2. A read-only audit found exact
saved area 0.6328374157 m2 with imported video, height 0.82 m, optical tilt 72
degrees and FOV auto-checked from the current phone. Original calibration needs
confirmation. Sampled boxes had 8-31% assigned green pixels; this measures green
cover, not whole boxes. Latest-five area sampling can admit partial observations;
dominant error cause remains unproven. See AREA_RESULT_AUDIT_20261014.md and raw
report. Do not adjust metadata/multiply totals to match expectations. Area needs
physical validation before volume work relies on it; production logic unchanged.

User follow-up: Samsung recording phone is now confirmed; exact original model,
mount/0.82-m/72-degree geometry and effective stabilized FOV remain unconfirmed.
User visually expects more than 3-4 m2, not a physical ground-truth measurement.
Read-only comparison across all 97 existing IDs yielded 2.5622014079 m2 of
representative full-box projections versus saved 0.6328374157 m2 green cover.
Boxes include soil/gaps/non-weed material: this is NOT corrected weed area,
a physical upper bound, calibration validation or a multiplier to apply.
Raw evidence: area_box_comparison_1792045015240_20261014.json. Audit/lint passed;
production settings/results unchanged. Validate masks against weed-only labels
and geometry against physical references before relying on area for volume.

2026-10-15: user continues to dispute area accuracy. Optional diagnostic mask
exports now expose exactly measured pixels (white masks / magenta overlays,
cyan recorded boxes). Five source samples passed sampler/count equality checks;
22 focused unit tests, one Android audit and lint passed. This is not weed-only
ground truth or physical validation. See AREA_RESULT_AUDIT_20261014.md and
area_mask_audit_1792045015240_20261015.json; images are local under
build/area_audit_20261015/. No production behavior or stored result was changed.
User's 30-degree angle-app reading is not confirmed original-video calibration;
current Back-angle input converts 30 to 60 optical degrees. Continue mask and
geometry validation separately; partial track observations remain a concern.

## Processing history for research outputs

The user asked to retain the full processing-improvement history for manuscripts
and presentations. Use PROCESSING_IMPROVEMENT_HISTORY.md as the master record,
with linked raw reports and processing_improvement_metrics_20261013.json for
tables. It includes unsuccessful experiments, chronological changes, benchmark
scope, output-preservation checks, limitations and draft research wording.
Regenerate metrics with tools/summarize_processing_history.py. Append future
experiments; do not overwrite historical evidence or equate regression parity
with ground-truth counting/area accuracy. This is persistent project-folder
memory, not a promise of cross-chat automatic memory.

## Phone compatibility instructions

Prepare simple user instructions for ViWeed on different Android phone models:

- Explain that Google LiteRT is the software runtime, not a cloud GPU or a
  subscription. Detection uses the phone's own compatible GPU, with CPU fallback
  after reported GPU initialization/execution failures.
- Explain slower processing, heating and memory-pressure risks on budget phones;
  fallback cannot recover every native driver crash or OS process termination.
- Record tested model, Android version, actual execution backend, video length,
  detection quality, elapsed time and output correctness. Do not claim universal
  compatibility or quote the Samsung speed as a promise for other phones.
- Test at least a lower-spec phone and a different GPU/brand before publishing
  minimum/recommended hardware guidance. RAM recommendations need measurement.
- Keep automatic backend selection; users should not need GPU settings.

Current benchmark device: Samsung SM-S928U1. GPU integration and reusable input
preparation have regression validation; other phones still need device tests.
See GPU_RUNTIME_INTEGRATION.md and INPUT_PREPARATION_OPTIMIZATION.md.

## Future iPhone/iPad app

Finish Android first, as the user requested previously. iOS requires a separate
application integration; the Android APK/Java runtime cannot simply be installed
on an iPhone. LiteRT has an iOS Metal GPU delegate, using Apple's built-in GPU,
not NVIDIA/CUDA hardware. Evaluate that path with the existing model on the user's
iPad, then validate iPhone behavior, speed, memory and numerical results. Do not
promise model/operator support or Android-equivalent speed before testing.

Reference: https://developers.google.com/edge/litert/ios/gpu

## Counting accuracy

2026-10-14 checkpoint: the user says the current counting is "ok for now."
Retain v19 without further counting changes unless new errors are reported or
changes are explicitly requested. This is provisional user acceptance, not
quantitative whole-row ground-truth validation. Area/calibration validation is
the next focus and was implemented after the user's approval. See the area
checkpoint below. Counting v19 remains unchanged.

Targeted v19 progress: user-reviewed false merges and a split identity in
scan_20261013_223046.mp4 have replay regressions. See
COUNTING_USER_REVIEW_20261013.md and its raw reports. This does not complete
whole-row counting validation; retain the broader plan below.

Acceleration preserves existing counting; it does not establish ground-truth
accuracy. The current method uses intermediate feature-motion observations
between detector samples, not green appearance alone, to connect stationary
weeds viewed by a moving camera. Reviewed short regression fixtures do not prove
the count over a complete row.

Next validation should label physical identities in short clips where the user
observes duplicates or misses. Compare those labels with timestamps, boxes and
track IDs in the detected video's tracking JSONL at all current qualities
(3/5/8 fps; historical reviewed fixtures use their original 2/3/5-fps schedules).
Separate detector misses/false boxes from association errors: split identities,
false merges, box-size changes, occlusion and broken motion chains. Add reviewed
replay regression tests before tuning matching/reconnection or replacing the
tracker. Preserve retirement of out-of-frame tracks and avoid reusing old IDs
based only on similar appearance. Benchmark any change so counting improvements
do not undo the recent speed gains.

See COUNTING_VALIDATION.md. No counting algorithm change was requested or made
while recording this follow-up.

## Area and volume remain in the pipeline

The installed faster build still calculates green pixels inside accepted weed
boxes, projects them using saved height/tilt/effective FOV and frame dimensions,
and combines representative observations per track in square metres. Overlap
ownership and per-track accumulation avoid intentionally adding every frame's
area repeatedly. Tracking errors can nevertheless duplicate or lose area.

This is approximate ground-projected green cover, not true leaf surface area.
Green fallen grapes/vine leaves can contaminate it. Missing or unreliable saved
camera/mounting geometry may make complete area unavailable. Volume still uses
assumed plant height; it is not measured 3D volume.

Deferred segmentation work remains planned: the user will supply targeted videos
containing weeds and fallen grapes; prepare detected-box crops for the user's
Roboflow annotations, then evaluate a lightweight weed-specific segmentation
model. Do not treat the current green rule as equivalent to that future model.
See AREA_ESTIMATION.md.

### Area checkpoint: 2026-10-14

Area geometry v2 and calibration-source guards are implemented and installed on
Samsung SM-S928U1. Exact ideal-ground pixel-row integration agrees with an
independent corner-projection reference; missing height/tilt/FOV, negative tilt
and unconfirmed FOV are rejected rather than replaced with guesses. Import
camera data no longer gets overwritten by the current phone when changing
stabilization. See AREA_CALIBRATION_VALIDATION_20261014.md and the linked report.

Verification: 114 unit tests, build/lint and 10 Android tests passed. All seven
accepted v19 counting review relationships still pass. The short phone fixture
has identical detections/counts with valid and invalid calibration. No model,
GPU backend, sampling rate, counting algorithm or historical user records were
changed by this work.

Next: compare estimated area against a known physical ground patch using the
actual recording height, downward camera tilt, zoom and effective video FOV.
Do not substitute today's mounting data for an older imported video's unknown
setup. Validate stabilized crop and cross-track surveyed-strip geometry before
using area/row-length for weed pressure or treatment decisions. True volume,
weed-specific segmentation and multi-phone calibration remain unfinished.

### Setup/units/rate follow-up: 2026-10-14

The user requested FOV editing for an existing video, denser sampling, and US
units for US growers. They explicitly selected High at 8 fps and US as default.
Saved-video Edit setup now includes horizontal and vertical FOV. Manually edited
values remain effective video FOV, without another stabilization crop. The old
reimport workaround is no longer needed for this correction.

Measurement units are selectable and persisted independently of canonical
metric metadata. Height/row length use feet/metres, results use ft2/ft3 or
metric equivalents, liquid volume uses US gallons/litres, and GPS accuracy uses
feet/metres. Changing the preference alone does not modify measurements or
saved analyses. Published source guidance retains original units.

New Fast/Standard/High schedules are approximately 3/5/8 fps, with limits of
900/1500/2400 frames across the whole video. Model confidence remains 0.10,
GPU/input preparation and counting v19 are unchanged. More samples can change
results and increase processing time. Preserve previous reports with their
original rates. See SETUP_UNITS_QUALITY_20261014.md for validation evidence.

### Themed controls and camera editing: later 2026-10-14

Units are now compact/inline with explicit green theme styling. Phone/camera
dropdown selections use the same palette. Edit video setup reuses camera/phone
selection: confirmed Auto check for the recording phone, presets for another
phone, manual FOV only when needed. Camera queries update the supplied video
metadata, not the unrelated capture setup. Auto/preset FOV remains approximate
for stabilized recordings. See CAMERA_EDIT_THEME_20261014.md and its raw checks.

Lower-spec guidance: start Fast, try Standard on a short recording if latency
is acceptable. High adds observations. All modes retain the same model and
confidence, so lower fps is not proof of low-RAM compatibility or accuracy.
Do not classify phones by a preset name alone; benchmark actual runtime,
thermal/memory behavior and counting outcomes before minimum-spec claims.

### Small-phone layout follow-up: later 2026-10-14

Preserved standard typography and green identity while adapting crowded fields,
long buttons, Video actions, Analysis statistics/actions and bottom navigation.
At very narrow widths with enlarged fonts, the four navigation destinations use
two rows. System navigation/keyboard inset handling was added. No detection,
counting, area, sampling or persistence behavior was changed.

Nine native simulated width/font configurations passed on Samsung SM-S928U1,
plus a real-decoder/completion-action test and nine camera/units/edit regression
checks. Build/lint and all 123 unit tests passed. See
RESPONSIVE_LAYOUT_VALIDATION_20261014.md and its raw reports. This does not
certify all brands, nonlinear accessibility font scaling, landscape, tablets,
foldables or keyboard behavior. Those remain physical-device follow-ups.

### Readable model details: later 2026-10-14

Analysis results' existing Show/Hide technical section now groups bullet points
under Detection settings, Measurement methods, and Model image and data. Its
small standard text and placement below video actions are unchanged. Input
describes the resized color-frame dimensions, supporting both CPU/GPU channel
layouts. Output explains the known 18,900 raw-candidate or 300 selected-candidate
formats and explicitly says these are not weed counts. Missing/unknown historical
formats are not guessed. Area/volume descriptions retain non-weed greenery and
assumed-height caveats; stored technical strings and all inference remain unchanged.

Build/lint and 128 unit tests passed (five new description tests). Two isolated
production-section UI checks passed at 414 dp/1.0 and 320 dp/1.5 font scale:
Show/Hide, wrapping, scroll reachability, and immutable result data. Screenshots
were visually reviewed in one batch. Evidence: model_details_validation_20261014.json;
local screenshots: build/model_details_20261014/. Updated APK installed on Samsung.

### Recommendation presentation: later 2026-10-14

The user moved recommendation content behind the existing full-reasoning/safety
link. Preliminary Results now shows cover observations only. Details uses
expandable sections for weed-type guidance/combined alternative, calculation
reasoning, reference limits, sources, and safety/checks. Exact duplicate checks
and shared explanation text are grouped without dropping distinct cautions.
Single-type details now contains the guidance formerly available only on the
main page. Stored database text, rules, history and all model/measurement logic
remain unchanged; this was not independent source/legal/agronomic validation.
See RECOMMENDATION_PRESENTATION_20261014.md and its linked evidence.

Phone-model helper copy: Camera settings (also reused by Edit video setup) now
explains before Auto check/Manual that phone/camera details help estimate the
field of view for weed-area calculations. Existing small helper-text styling
is retained. Build/lint, 132 unit tests, and a focused 320-dp/1.5-font UI check
passed; screenshot reviewed at build/phone_model_help_20261014/. Camera lookup,
FOV math and metadata behavior are unchanged. The reusable camera/theme runner
includes this additional purpose/wrapping check for future runs.

### User clarification: recommendations remain on main results

The user clarified that only the provenance sentence belongs in reasoning.
The earlier observations-only Preliminary Results layout is superseded: primary
category guidance, candidate ingredients, carrier estimates, safety cautions
and checks are restored. Grouped reasoning now uses concise bullet summaries
matched to exact saved text, with complete originals available. Unknown or
changed notes are displayed as original sentence bullets, never given a stale
summary. Unvalidated thresholds and uncertain evidence remain explicitly
qualified. No chemical database/rule or measurement/model behavior changed.
See RECOMMENDATION_BULLETS_20261014.md. Build/lint, 136 unit tests, six focused
Android checks and a 14-surface layout regression passed on Samsung. This work
improves presentation, not agronomic validation or legal protection.

Main preliminary recommendation readability was then refined: local 18-sp dark
reading text, 21-sp weed-type/category headings, stronger labelled subgroups and
dividers between weed types/checklist. Supporting notes are 14-sp. Global app
typography, reasoning copy, warnings and rules are unchanged. Build/lint, 136
unit tests and six UI checks passed, including explicit font-size assertions
and enlarged-text wrapping. See RECOMMENDATION_BULLETS_20261014.md.

Recommendation duplication cleanup: primary recommendations and weed-specific
precautions stay on Preliminary Results, without repetition in reasoning.
The shared safety checklist is now only in Reasoning and safety disclaimer;
exact reviewed overlaps with the global safety note are merged while distinct
restrictions and unknown historical wording remain. The confusing external
reference label is only a plain-language research-range comparison in reasoning.
Removed repeated full-saved-wording UI buttons; original text remains stored.
One shared carrier disclaimer replaces repeated copies. Build/lint, 138 unit
tests and six focused UI checks passed; normal/enlarged screenshots reviewed.
APK installed. This remains presentation work, not source/chemical validation.

Precautions separation: weed-specific warnings now have a separate pale-red
full-width section below the Preliminary Results card. All original cautions
remain, grouped by weed type, with exact duplicate note text grouped once.
The leftover Preliminary category label in calculation scopes is replaced by
the actual weed-type name (or Detection review); combined alternatives remain
distinct additional guidance. Build/lint and 139 unit tests passed; focused
normal/enlarged UI checks cover outside-card placement, preservation and labels.

Precaution text then reduced to the standard 16-sp bodyLarge token (24-sp line
height); heading/subheadings, warning text and result logic unchanged. User
asked why reasoning repeats weed type/cover/comparison results. Explained that
these were calculation context, not required disclaimer content; removing that
context is a proposed next change, not silently included with typography.

2026-10-29 Detailed guidance Part A (layout only, approved mock-up). Options for
weeds already growing are ordered by how many counted weeds the ingredient's
weed group covers (ties keep catalog order) and carry a "Best fit" or "Partial
fit" label. The "Why shown:" prefix and the "Purpose:" line for plain emerged-weed
uses were removed. Above "Conditions and precautions" only real warnings stay
(conflicts, label-review warnings, paraquat restricted use); every other reason
moves inside the fold, so nothing is dropped (`warningCount`,
`prominentReasonCount`). Brand names stay behind Sources. No rate, amount, PHI
card row or treated-area switch yet: those are Part B and need approval of the
extracted label table first. JVM tests pass; instrumentation tests updated and
compile but are not run. Checked on the phone at normal text size only.

2026-11-08 Detailed guidance Part B (label rates), code complete, not yet seen on
the phone (USB debugging showed "unauthorized", so the install failed). The user
approved the rate table ("do it") with these decisions: 17 rows (10 existing-weed
ingredients, 7 prevention), diuron deleted from the catalog and matrix (database
version 21, 18 products, 19 use patterns, 75 scenario rules), 2,4-D held out (no
rate block), no brand names on cards or in Sources, US-only wording, an
"older label" note after 3 years. Each of the 18 approved uses carries a
`labelRates` block in `product_references.json` (label rate text, active-ingredient
amount per acre as decimal strings, label or calculated, limits, days before
harvest, re-entry interval, PDF pages, whether weed-patch amounts are allowed).
Cards show Label rate, active ingredient for the chosen area, Days before harvest,
Re-entry interval and an "EPA Reg. No., label accepted, PDF page" line; limits sit
in the Conditions fold. "Whole strip / Weed patches only" switch: whole strip uses
the ground monitored, patches use the estimated weed area; indaziflam shows no
patch amount because its label disallows spot spraying. The amount is the
ingredient only, at the label rate per acre of ground treated (not a product or
tank-mix amount). A "Sources and limits" fold lists the EPA labels and the Oregon
State and UC IPM cross-check guides. Missing figures read "Not stated on the
reviewed label". Checks: JVM unit tests (new LabelAmountsTest), JS catalog tests
(new label-rate test), androidTest sources updated and compiled, not run.
Still to do from the approved plan: the soil, sleeve (third-year vines), optional
grape-type and optional weed-height questions with their scenario rules, and
reading the vine-stage wording for bearing versus not-yet-bearing. The catalog
`reviewedOn` date stays 2026-10-20; the rate rows were cross-checked 2026-10-31.

2026-11-08 (later) Vineyard conditions questions added, code complete, not yet seen
on the phone (USB debugging still "unauthorized"). New optional answers on the
Vineyard conditions screen, stored in `GrowerContext` with defaults of Unknown so
older saved records still load: soil (sandy, stony or gravelly, loam or clay),
protective sleeve (shown only for 3-year vines), grape type, tallest weeds. Like the
existing vine age, stage and harvest answers they are saved per analysis record,
not per vineyard. Ten new catalog rules (85 in total): simazine and sandy soil
(conflict); indaziflam stony soil (conflict) and sand (check only, because the
label excludes sand but "Sandy" here also covers loamy sand and sandy loam);
flazasulfuron stony soil, no sleeve on 3-year vines and weeds that may exceed 4 in;
oxyfluorfen California non-dormant use for table and juice grapes (conflict);
flumioxazin table versus wine, raisin and juice timing; glufosinate weeds over 6 in
(the rate table starts at 64 fl oz). Scenario guidance (`vineyard_scenarios.json`)
is untouched. Weed height is entered by the user for now; a future measured
height will fill the same answer. Checks: JVM unit tests (new QuestionRulesTest),
JS catalog tests, lint, androidTest compile. Instrumentation tests not run.

2026-11-08 (phone check) Part B and the new questions installed and checked on the
Samsung at normal text size, using Block A Row 7 (441 weeds, 362.70 ft2 ground,
51.00 ft2 weed area) with test answers (US, California, 3 years, dormant, harvest
expected, loam or clay, no sleeve, wine). The history was backed up first and
restored afterwards (md5 0cdb2e6621f84dd8aa95a9e4833ba8d3, last changed 2026-11-03).
Fixes from the check: amounts use the validated areas from Detection results;
two significant figures, with grams for small US amounts; "active ingredient
(acid equivalent / cation)" labels; conflicting uses show no rate rows; prevention
amounts always use the whole strip; "To prevent new weeds" heading; 2,4-D card says
rates are not included; the label sources fold is "Herbicide label sources" (the
scenario fold keeps "Sources and limits"); clethodim's harvest-expected rule is now a
conflict. PNW Weed Management Handbook added as a cross-check source; each rate row
lists its cross-checks or says "Single source". Phone tests: ProductReferenceStoreTest,
ProductReferenceUiTest and GrowerQuestionsFlowTest pass (30). RecommendationPresentationUiTest
has 6 failures, all in the Detection results block from the 2026-10-28 redesign
(volume method text, row labels, 13 vs 14 sp explainer size, Monocot label, edit-cover-target
tag); those tests were never run on the phone after that redesign. Not yet checked at 1.3x text.
Tests are run with `adb shell am instrument`, not connectedAndroidTest, because the
Gradle task uninstalls the app and would erase the saved history.

2026-11-08 (tests) The 6 RecommendationPresentationUiTest failures were outdated
expectations from the 2026-10-28 Detection results redesign, not app bugs: volume
method now lives once inside "How these were estimated"; with no area at all the
"not calculated" message replaces the area rows and volume group; the volume caveat
uses the 13 sp explainer role; the count row label is "Monocot (grass-type) weeds";
guidance_summaries.json has 35 entries; the limit button needs onSaveCoverTarget.
All 20 now pass on the phone. Full suite (adb am instrument, preferences backed up
and verified unchanged afterwards): 138 tests, 18 failures. 16 are ml benchmark and
validation harnesses that need instrumentation arguments or baseline files on the
phone (run through tools/*.py). Two are UI tests outside this work and still open:
AreaStatusDisplayTest.zeroAreaIsGreenNotUnavailable (expects "0 m²" in green) and
PhoneBackAngleFieldTest.doesNotConvertSavedCameraTiltTwice (expects "78" shown).
Keep the screen awake for UI tests (`adb shell svc power stayon usb`); a locked
screen makes every Compose test fail with "Activity did not launch".

2026-11-08 (results section clean-up, decided by Claude at the user's request: keep
duplicate information only where it helps the grower). Basic control guidance:
clethodim shows "(non-bearing vines only)"; with both weed groups a line points to
Detailed guidance for single-product options. Detailed guidance: the "Weed checks"
section is removed (each card states the groups it covers and the species check);
"Not verified for use" is hidden on ordinary cards (shown only for label review and
conflicts); prevention cards drop the repeated "prevention only" lines (the heading
says it); the per-card basis line is shortened to "Printed on the label" or
"Calculated from the label's formulation strength"; "not a product or tank-mix
amount" is said once under the area switch; EPA registration, PDF pages and
cross-checks moved into each card's Sources fold. The four label-review warnings use
one-line plain wording through IngredientReferenceCopy (catalog text unchanged).
Vineyard questions: a new analysis carries location, vine age, soil, sleeve and grape
type from the most recent saved answers, with a note; growth stage, harvest and weed
height are asked fresh. Catalog review date set to 2026-11-08 (recheck by 2027-02-06,
version US-grape-reference-2026-11-08.1). AreaStatusDisplayTest now checks that a
measured zero is not red (results use normal ink). Phone: 55 results-section tests
pass (ProductReferenceStore, ProductReferenceUi, GrowerQuestionsFlow,
RecommendationPresentationUi, AreaStatusDisplay). Detection results checked on screen
at 1.3x text in metric units; Detailed guidance at 1.3x covered by the large-text
layout tests only, not seen on screen. Phone settings and history restored afterwards.
Still open outside the results section: PhoneBackAngleFieldTest (camera tilt "78").

2026-11-08 (Vineyard conditions review) Questions checked against the catalog (19 use patterns):
Country (US-only check, all), State (8 ingredients and Local checks), Vine age (9), Vine growth stage (4 and
vine precautions), Harvest expected (14 harvest intervals and clethodim), Soil (3), Sleeve for 3-year vines
(flazasulfuron), Grape type optional (oxyfluorfen, flumioxazin). The "Tallest weeds" question was removed: the
planned depth model will supply height; the WeedHeight field and its two rules (glufosinate, flazasulfuron) stay
and simply do not fire while unknown, and a saved value is kept. Trunk protection, spray history and county stay
as card reminders. The page and Basic control guidance titles are black (icons stay blue); the carried-answers
note reads "Copied from your previous analysis. Change anything that is different for this row." Built and
installed; tests not run (run at the end on request).

2026-11-08 (location) Country and State / region text boxes replaced by one required dropdown, "Vineyard
location": California, Oregon, Washington, Another US state, Outside the US (`VineyardLocation`). Stored as the
same country/region text as before, so older typed answers map to a choice ("us / wa" opens as Washington).
"Another US state" gets the existing "Detailed checks currently cover CA, OR and WA" message and the scenario
region OutsideScope. EPA label figures are federal; the state-limited uses, California notes, Local checks and the
UC IPM, Oregon State and PNW cross-checks were reviewed for CA, OR and WA only, so adding a state means reviewing
its rules and sources first. Built and installed; tests updated, not run.

2026-11-08 (Idaho) Idaho added to the Vineyard location dropdown and to the catalog's covered states (CA, ID, OR, WA).
Each reference product's EPA registration number was searched in the Idaho State Department of Agriculture's public
registry (pestreg.isda.idaho.gov, 18 single searches on 2026-11-08): 17 of 18 found under the same number; flazasulfuron
(71512-18) is not registered there. A product may now carry `unregisteredStates`; it is not offered in those states, and
the existing-weeds note says so ("Not shown for ID (not found in the state's product registry): flazasulfuron."). Other
differences stay as they are: 2,4-D's label is CA/OR/WA only so it is a conflict in Idaho, and oxyfluorfen in-season use is
CA only. Scenario guidance gained a location-id rule and an id-registration source (27 rules, 13 sources; audit script
extended). The registry shows registration only, no Idaho special-local-needs labels or county rules, and renews yearly.
Built and installed; tests updated, not run.

2026-11-08 (state registration, option B) Registry check of the 18 reference products in CA, ID, OR and WA is in
docs/STATE_REGISTRATION_CHECK_20261108.md. Decisions: a product with no other trace in the state is hidden (Idaho:
flazasulfuron). A product that is missing or inactive in a state while its ingredient is still sold there stays on
screen with a "Label review needed" warning (three new State rules, 88 in total): carfentrazone in OR and WA,
oryzalin in OR and WA, paraquat in CA (inactive since 2026-04-01). Paraquat's restricted-use notice stays visible next to
any warning (`prominentReasonCount`). Built and installed; tests updated, not run. The on-screen check of the three
warnings was started but not finished because the phone went to its clock screensaver and then appeared to be in use;
the saved history was verified unchanged (md5 9cef8da87bf78f8dbb1768eeafce9f2d, same as before this step).

2026-11-08 (New York and Pennsylvania) Added to the dropdown and catalog (CA, ID, NY, OR, PA, WA). Registry results are in
docs/STATE_REGISTRATION_CHECK_20261108.md. Hidden where no sibling product is registered: oryzalin in NY, OR and PA,
isoxaben in NY (flazasulfuron in ID as before). Warning only where other products of the ingredient exist: carfentrazone in
NY, OR, PA and WA, oryzalin in WA, paraquat in CA. New York rules from NYSDEC's data (Long Island, restricted use,
flazasulfuron conditions): catalog now 96 rules; scenario guidance 29 rules, 15 sources. Cornell's grape guide was not
reachable beyond its preview. Built and installed; tests updated, not run.

## 2026-11-09: State coverage stops at six states

Decision (user): keep CA, WA, NY, OR, PA, ID. Together these grow most US grapes. No more states will be added for now
(the Midwest, Southeast and Texas groups are dropped). Growers in any other state can still pick "Another US state";
they get detection results and a note that state-specific checks are not covered. Michigan, the next largest grape state, is the first one to add if users
there ask for it.

## 2026-11-09: Michigan added (seventh state)

User asked to add Michigan after the stop-at-six decision. Product catalog `US-grape-reference-2026-11-09.1` (reviewed
2026-11-09, recheck by 2027-02-07), targetStates CA/ID/MI/NY/OR/PA/WA. Carfentrazone state-registration warning now includes
MI; nothing hidden in Michigan. Scenario database: location-mi rule and mi-registration source (30 rules, 16 sources);
guidance summary scenarioMichigan (39 entries). Location dropdown has Michigan. Built and installed; tests not run (updated
counts: VineyardScenarioStoreTest 30/16, RecommendationPresentationUiTest 39, ProductReferenceStoreTest state lists, audit
script). No further states planned.

## 2026-11-09: California special-local-needs check

DPR's SLN database (apps.cdpr.ca.gov/sln) lists five grape herbicide SLNs; none changes a reference product. Four old
oxyfluorfen SLNs are inactive, and the one active SLN is triclopyr (Garlon 3A, CA-260002), which is not in the catalog.
No app change. Open question: read the triclopyr SLN and decide whether to add it.

## 2026-11-09: Basic control guidance dropdown removed

The dropdown under Basic control guidance (reference-only note, per-group share line, ingredient lists, weed-specific
precautions) is gone. It repeated Detection results and Detailed guidance, and its unfiltered ingredient list could
show an ingredient that Detailed guidance then ruled out. Basic control guidance is now the heading, a detection-problem
message when needed, and the "Add vineyard conditions" / "View detailed guidance" button. Removed from
RecommendationPresentation.kt: the treatment-only PreliminaryResultsCard overload, WeedPrecautionsSection, basicControlHeading,
basicIngredientLabel. Tests updated (RecommendationPresentationUiTest: four tests rewritten against the details screen, one deleted;
unit test for basicControlHeading deleted); built and installed, tests not run.
Leftover that is now unused by the UI but still unit-tested: controlInterpretation, the group.area_share / group.count_share
wording and reference.scope wording, deduplicateGuidanceNotes (still used by the details screen). Clean up in a later pass.

## 2026-11-09: Clear answers

Detailed guidance, under "Your vineyard", now has "Clear answers" next to "Edit answers". It asks for confirmation, then removes only
that analysis's saved vineyard answers (AnalysisHistoryStore.saveGrowerContext accepts null) and returns to the results page,
where Basic control guidance asks for the vineyard conditions again. Detection results are untouched. The questions form still
(superseded below: the form no longer copies answers)
Test added: RecommendationPresentationUiTest.clearingAnswersAsksFirstAndReportsAFailedClear (not run).

## 2026-11-09: Vineyard conditions form always starts blank

User decision: no answers are carried over from a previous analysis (simpler for growers and for the code). Removed the
previousAnswers parameter from GrowerQuestionsScreen and its lookup in WeedScannerApp. A new or cleared analysis shows every
field as "Select"; "Edit answers" still shows that analysis's own saved answers. GrowerQuestionsFlowTest updated (not run).

## 2026-11-09: Carry-over restored, without a note

User reversed the previous entry: the vineyard conditions form again starts from the most recent other analysis's location,
vine age, soil, sleeve and grape type (stage and harvest are always asked fresh), and says nothing about where they came from.
"Clear answers" still resets one analysis; if another analysis has answers, the form fills from that one.

## 2026-11-09: Reasoning and safety disclaimer page removed

The amber "Reasoning and safety disclaimer" button and its page (RecommendationDetailsScreen, AppTab.RecommendationDetails) are gone.
Its useful content moved to where it applies:
- Chemical and spray reminders: a short note under the button in Basic control guidance (wording key guidance.spray_note,
  test tag spray-safety-note): reference only, check label, state registration, vine age, days before harvest, re-entry
  interval, protective equipment and drift limits.
- Detection reminders: inside "How these were estimated": "These are estimates ... not direct measurements" (method.estimates_note)
  and, when no weeds are counted, "No weeds detected does not mean the row is weed-free" (method.no_weeds_note).
Dropped without replacement: the combined (mixed weeds) ingredient alternative, the old ground-cover and vine-age threshold notes,
and the page's own sources list (Detailed guidance has "Herbicide label sources").
Tests: four disclaimer-page tests replaced by sprayChecksSitInBasicGuidanceAndEstimateNotesStayWithTheDetection; unit tests for
recommendationChecks and deduplicateGuidanceNotes deleted; ResponsiveAppLayoutTest and ResultConditionsPolishTest call signatures
updated. Built and installed; tests not run.
Leftover unused in the UI but still unit-tested: safetyReviewChecks and the global safety note data, ResultText.ReferenceScope,
controlInterpretation and the group.area_share / group.count_share wording, recommendationOptions (used by GuidanceScenarioExportTest).

## 2026-11-09: Detailed guidance reorganized like Detection results

- Blue page, black "Detailed guidance" heading. One compact "Your vineyard" card (answers on one line, Edit/Clear pill buttons, detected monocot/dicot counts).
- Numbered white cards (shared `NumberedResultCard`): 1 Herbicide options for these weeds (area-to-treat switch inside), 2 To prevent new weeds (if any), 3 Checks for your vineyard (age, stage, harvest, state; moved after the options), 4 Not shown: conflicts (if any).
- One "Sources and notes" fold replaces "Before choosing a treatment", "Herbicide label sources", "Catalog details" and "Sources and limits". Every source link is kept there.
- Each ingredient has one "Details and sources" fold instead of separate "Conditions and precautions" and "Sources".
- Phone tests to update before the next run (old labels): GrowerQuestionsFlowTest, ProductReferenceUiTest, RecommendationPresentationUiTest, ResultConditionsPolishTest.
- Same day: Clear answers removed (it did almost the same as Edit, because stable answers refill from earlier analyses). Only Edit remains; saveGrowerContext no longer accepts null. Test clearingAnswersAsksFirstAndReportsAFailedClear replaced by savedAnswersAreChangedWithEditOnly.
- Same day: "Your vineyard" shows label/value pairs in two columns. Card 1 shows only the closest-fit ingredients (all ties shown, catalog order, with a note); the rest sit under "Other options (N)". Each ingredient card shows: name + fit chip, a missed-group line for partial fits, status and warnings, label rate, amount for your area, days before harvest, re-entry interval, older-label note. Moved into "Details and sources" (still shown, not deleted): use title, purpose, the full detection-match sentence, rate note, amount basis, limits, conditions (incl. the harvest-interval and snapshot checks that repeat the rows), precautions, reviewed label and cross-checks.
- Same day: card 1 explanations trimmed. "Options to review…" and "active ingredient only, not product or tank-mix" moved to Sources and notes > Before choosing a treatment; area-switch, tie, prevention, not-stated and older-label notes shortened. Label figures sit in a light-blue box with muted labels and bold values. ProductReferenceUiTest line ~362 expects the removed detailed-reference-note tag.
- Same day: card 1 explanations trimmed. "Options to review…" and "active ingredient only, not product or tank-mix" moved to Sources and notes > Before choosing a treatment; area-switch, tie, prevention, not-stated and older-label notes shortened. Label figures sit in a light-blue box with muted labels and bold values. ProductReferenceUiTest line ~362 expects the removed detailed-reference-note tag.
- Same day: card 2 renamed "Prevention options" (no "To …" headings); each ingredient is a tappable row that opens its full card. Card 3 "Checks for your vineyard" shows one action line per topic (Vine age, Growth stage, Harvest, State) from the reviewed summaries; the remaining bullets moved to Sources and notes > "Vineyard checks: more detail". Card 4 renamed "Not shown for your vineyard" and lists each ingredient with its conflict reasons directly (no dropdown). Tests referring to "To prevent new weeds", "Show reasons" or "Not shown: conflicts" need updating.
- Same day: card 2 back to "To prevent new weeds"; card 4 "Show reasons" dropdown restored (compact ingredient + reason list inside). Sources and notes reorganized into: Before you spray, Not checked by this app, More on the vineyard checks, Sources (guide links + vineyard-check sources), Review dates (herbicide + vineyard catalogs together). Duplicates removed: per-product EPA links from the notes (still in each ingredient's Details and sources), "Confirm container/registration/species/history" bullet (covered by state check and Not checked list), "Source identity only" line, Purpose line except dual-purpose uses, the detection-match sentence, and harvest-interval checks when the Days before harvest row is shown.
- Same day: card 3 "Checks for your vineyard" moved into Sources and notes as its first section (topic label + both reviewed bullets); "More on the vineyard checks" removed. Numbered cards are now 1 Herbicide options, 2 To prevent new weeds (if any), 3 Not shown for your vineyard (if any). "Not checked by this app" omits the harvest-dates fact when a Harvest check is shown (it repeats it). Source links are compact underlined text rows (min 32dp) instead of TextButtons. Tests on tag "vineyard-checks" need updating.

## 2026-11-10: Whole-app restyle (release prep step 1-2)

- App name is ViWeed everywhere (launcher, notification, permission text).
- Shared style in ui/AppStyle.kt: spacing scale (4/8/12/16/24), text roles (screen title, block title, item/card title 17pt bold, body 14, label 13, explainer italic), AppScreen, AppScreenTitle (small overline), AppCard, AppTintedBox, AppFieldGroup (helper 4dp under its field), AppValuePairs, AppPrimaryButton, AppBackButton, AppPillButton (secondary actions), AppToggleLink (compact Show/Hide), AppSourceLink, AppNumberBadge.
- Colour rule: text black/grey/red only; links and text buttons follow the page (green pages, blue guidance pages via LocalAppLinkColor); green fills only on main buttons, selected tiles and badges.
- Screens restyled: Phone setup (Step 1/Step 2 on title line), Mounting setup (Step 1 of 2), Camera settings (Step 2 of 2), Capture (compact details; Option 1/2 select-then-continue tiles), Record Video (Option 1; tinted guide box; camera settings line above the button), Videos, Detection setup, Analysis list, Analysis result, Detection results, Basic and Detailed guidance, Vineyard conditions.
- Label changes (tests updated): "Capture options", "Continue to Record Video / Import Video", "Update GPS and open camera", "Detection setup", "Start detection", "Analysis result", "View video".
- Tests still to update before the full run: the guidance-page tests listed in the 2026-11-09 entries (old headings, "vineyard-checks" tag, "detailed-reference-note" tag, "Sources and limits", "Conditions and precautions").

## 2026-11-10: Code cleanup (release prep step 3)

- WeedScannerApp.kt (2,883 lines) split into WeedScannerApp.kt (navigation, tabs, permissions), SetupScreens.kt, CaptureScreens.kt, VideoScreens.kt and AnalysisScreens.kt. Verified line-for-line: all 2,595 code lines present exactly once; only private->internal where another file uses them.
- Removed code no screen uses: preliminaryTakeaways, controlInterpretation, safetyReviewChecks, fieldGuidance + FieldGuidance, trackingBitmap, GuidanceNarrative, ResultsHeading, SectionTitleRow, AppBlock, ModeActionButton, RecordVideoActionCard, 40 unused wording entries (code + result_wording.properties), 52 unused imports. Their unit tests were removed (13 in GuidanceSentencePatternsTest, 2 in GuidanceCopyTest, GrowerContextTest.kt) and stale "does not exist" UI guards for deleted wording were dropped.
- Kept on purpose: ExperimentalWeedHeightEstimator (depth-model groundwork), recommendationOptions (scenario export test), yuv420Pixels.
- Incident: the first removal script cut past function ends in 7 files. All were restored the same night: from this session's text (AppStyle, MountingSetupBlock, GuidanceDisclosure, GrowerContext storage), from an earlier transcript read (GuidanceSentencePatterns helpers) and from the decompiled last good build (DetectionVideoWriter). Decompiled comparison confirmed no other change. Backups: scratchpad/backups.
- Release compile has zero warnings.

## 2026-11-10: Area plan and automatic tilt (area step 1)

- Area plan agreed with the user: (1) automatic tilt from the phone sensor; (2) a flat reference of known size (Letter paper or board) dropped on the ground at the start of a row, 4-corner taps in Detection setup to measure camera height/tilt per video; (3) field test; (4) later auto-detect the paper. Stakes, the hanging drip tube and coins were rejected as references (tube height unknown and varies; stakes not in every vineyard; coin too small, about 24 px). In-box weed segmentation is deferred until we measure how much grapes/leaves add.
- New PhoneTilt.kt: PhoneTiltRecorder reads TYPE_GRAVITY (fallback TYPE_ACCELEROMETER) during ViWeed recording, pauses with the recording, and saves the median tilt as the video's tiltDegrees. tilt = asin(z/|g|) for the rear camera (0 = level, 90 = straight down). Needs >= 20 readings and >= 80% in 0-90 degrees, else the typed tilt is kept.
- RowMetadata.tiltSource stores "sensor|median|p10|p90|count|sensor|typed" (video store index 20, analysis store index 65). The setup line shows "(phone sensor)" only while the tilt still equals the measured value. All readings are saved next to the video as <video>.tilt.csv (deleted with the video) for later per-frame tilt.
- Mounting setup shows a live "Phone tilt now" reading. The Angle Meter field stays for imported videos and as fallback.
- Area still uses one tilt per video (the median). Per-frame tilt is not yet used.
- Built and installed (Samsung SM-S928U1 has a gravity sensor); no crash on launch. Not yet checked on screen (phone locked). Backup: scratchpad/backups/before_auto_tilt_20261110_1623.tgz.
- Same day (user request): Angle Meter flow removed. "Back angle" field, the "Measure camera tilt" guide, the Angle Meter link and the 90-minus conversion are gone (CameraTilt.kt, CameraTiltTest, PhoneBackAngleFieldTest, TiltMeasurementHelpTest deleted). Mounting setup now has "Camera tilt (deg)" filled live from the phone sensor (whole degrees) while tiltSource = "phone-live"; typing a value stops following the sensor and shows "Use phone reading (N°)". Checked on the Samsung: phone flat on the desk read 89°. Backup: scratchpad/backups/before_tilt_field_20261110_2010.tgz.
- Same day (user preference): the tilt box is no longer auto-filled. "Camera tilt (deg)" stays empty for the user to type; a bold live line "Phone tilt now: N°" (whole degrees, moves with the phone) sits below it, with "Mount the phone, then enter the Phone tilt now number. Recorded videos also save the measured tilt automatically." Checked on the Samsung (flat on desk: 89°).

## 2026-11-10: Paper reference screen (area step 2)

- GroundReference.kt: solveGroundReference() takes 4 tapped corners (any order), the frame size, the video FOV (same pinhole model and frameFovDegrees as WeedSizeEstimator) and the paper size. With a sensor tilt it uses that tilt and fits only the camera height (least squares over 4 sides + 2 diagonals of the corners projected to the ground); without one it solves height and tilt from the plane homography. Reason: synthetic test showed 2 px tap error moves paper-only tilt by about 2.6 deg on a Letter sheet, while height stays within 5%; with sensor tilt the height stays within 2%. Paper tilt is kept as a cross-check (warning if > 5 deg from sensor); shape mismatch > 10% warns, > 35% rejects.
- Sizes: Letter 8.5 x 11 in, A4 210 x 297 mm (source links shown), or a custom board (cm or in by units).
- RowMetadata.referenceCalibration (video store index 21, analysis store index 66) records size, frame time, corners, frame size, measured height/tilt, tilt source and the previous height/tilt/tiltSource. Applying sets the video's height and tilt (area code unchanged); "Remove paper reference" restores the previous values. Setup line shows "(paper reference)" while the values are unchanged.
- sensorTiltNear(): median of the saved sensor readings within +-0.5 s of the chosen frame; falls back to the recording median.
- UI: Detection setup has a "Paper reference (optional)" card -> new PaperReference screen: 1 frame strip (first 15 s, every 0.5 s), 2 tap/drag corners with a 3x magnifier, 3 paper size, 4 result (height, tilt, tilt source, setup before, warnings), "Use for this video".
- GroundReferenceTest (9 JVM tests) passes: several heights/tilts, straight down, tap order, paper rotation, A4, 2 px noise, 1 deg sensor error, invalid taps, save/undo. Built and installed; not yet seen on screen (phone locked).

## 2026-11-11: Tilt per frame in the area estimate (area step 3)

- PhoneTilt.kt: TiltTimeline loads <video>.tilt.csv once per detection; tiltAt(ms) = median of readings within +-250 ms (null if < 3). frameTiltProvider(metadata, timeline) gives each frame's tilt = setup tilt + (sensor at frame - anchor). Anchor: the setup tilt itself when it is still the sensor-measured value; the sensor reading at the paper frame when a paper reference with sensor tilt is used; the whole-recording median when the tilt was typed. Paper-only tilt (no sensor) and videos without readings keep one tilt. Frames with no nearby readings or a change > 15 deg use the setup tilt.
- WeedSizeEstimator.estimate(frameTiltDegrees = null) uses the frame tilt when given; behaviour without it is unchanged. VideoFrameAnalyzer passes it per frame, logs "tiltDeg" in the diagnostics JSONL, and appends "; tilt per frame from the phone sensor" to the area method (Model details adds "Uses the phone's tilt at each frame.").
- Known limit: readings are timed from when the sensor started, just before CameraX's recording Start event, so frame and reading times can differ by a fraction of a second; the +-250 ms median absorbs most of it.
- Tests: new FrameTiltTest (6) and GroundReferenceTest (9) pass; existing WeedSizeEstimator, GroundAreaGeometry, TrackAreaMeasurements, VegetationCoverage and ModelDetailDescriptions tests (39) still pass. Built and installed; launches without a crash. Backup: scratchpad/backups/before_frame_tilt_20261111_2315.tgz.
- 2026-11-11 (user request): Detection setup's Selected video card now matches the Analysis result video card: film-reel icon + title, duration on the right, Mount/GPS/File lines, "Edit setup" as a pill button. Checked on the Samsung, and the Paper reference screen opens with upright frames and a frame strip (no crash).
- 2026-11-11 (user request): Paper reference on Detection setup is now a light-green tinted block (AppTintedBox, WeedSelectedContainer) like Detection mode, with "Mark paper in video" / "Change paper reference" as a pill button. Green chosen over blue/yellow/orange: green is this page's colour; blue is for guidance pages; yellow/orange reads as a warning. Edit setup kept as is (user confirmed).
- 2026-11-11: Results show whether the camera height was checked. VideoFrameAnalyzer appends "; camera height from paper reference" to the area method when the video's setup still uses its paper reference at detection time. The Area card (Detection results, card 2) shows "Camera height measured from paper on the ground in this video." or "Camera height was not checked with paper on the ground; a wrong height changes the area." (wording keys area.height_from_paper / area.height_not_checked). Model details add "Camera height measured from paper in the video." Older analyses show the "not checked" line (true: they had no paper reference).

## 2026-11-11: Automatic paper finding (area step 4)

- ml/PaperFinder.kt (OpenCV): at 540 px wide, mask pixels with HSV saturation < 28 and value >= 140 (paper sat ~8 vs straw ~66; an earlier percentile brightness cut excluded half the sheet), open 3x3 / close 5x5, keep the best solid 4-sided contour (solidity >= 0.88, area/quad 0.88-1.12), fit a Huber line along the middle 70% of each side, intersect neighbours, scale to full frame. Prototype in scratchpad/paperfind (proto.py, find2.py): 39/46 synthetic vineyard cases within 4 px (median ~1.3 px), 4 missed, 3 off; 0 finds on 5 frames without paper.
- Paper reference screen: while the strip loads, every frame (first 15 s, every 0.5 s) is searched; a find is kept only if solveGroundReference fits it with <= 10% shape mismatch for the video's FOV and the sensor tilt at that frame. The best fit is pre-selected with its corners ("Found automatically. Check each corner; drag any that are off."); frames with a find are labelled "paper"; tapping one loads its corners. Status line: Looking for the paper / Paper found in N frames / Paper not found automatically.
- Device test PaperFinderDeviceTest (androidTest, assets paper_finder/paper_0-2.jpg: real frames with a Letter sheet drawn in at known height/tilt): run with am instrument on the Samsung, 2/2 pass. Worst corner 1.0 / 1.8 / 2.7 px; height 0.819 / 0.699 / 0.997 m vs 0.82 / 0.70 / 1.00; 8-12 ms per frame. No find on the same frame with the sheet covered.
- Detection setup results: wording keys area.height_from_paper / area.height_not_checked (see above). ScanSetupScreen's new onOpenPaperReference parameter moved last so ResponsiveAppLayoutTest's positional call still compiles.
- Not yet tried on a real recorded sheet of paper (needs the user's test video).

## 2026-11-12: Duplicate check on the saved 97-weed run (read-only)

- Data: scan_20261014_231522_tracking.jsonl and scan_20261014_231522.mp4 copied from the phone (nothing on the phone changed). 416 frames every 200 ms; ground moves about 146 px/frame sideways; 48 of 97 IDs seen in one frame only.
- Method (docs/duplicate_check_20261112/pairs.py): for each new ID, the nearest older same-video ID last seen within 5 frames, at the tracker's predicted position (or extrapolated with the median frame shift); flagged when the distance is under 0.8 of the new box's short side. 10 candidate pairs, all same class. Picture sheets: duplicate_pairs_1-5.jpg, duplicate_pairs_6-10.jpg.
- Claude's visual reading (awaiting the user's confirmation): likely the same weed in pairs 1, 2, 4, 5, 6, 8; possible 3, 7 (7 = edge view then full view); not the same 9 (both IDs visible at once); unclear 10.
- Area (saved v2 per-track areas): later IDs of the likely pairs carry 0.047 m2 = 7.4% of 0.633 m2; with the possible pairs 0.072 m2 = 11.4%. Upper bound for all 10 pairs: 0.126 m2 (20%). Counts would drop by about 6-8 of 97.
- Conclusion so far: duplicates make the area somewhat too high, but the user's expected 3-4 m2 is far above 0.63 m2, so undercounting (colour rule, edge-only weeds, setup geometry) remains the larger problem.
- User review (2026-11-12): same weed = 24/25, 75/77, 67/68, 83/84, 35/37 (not flagged by the check), 78/79, 39/43, 10/11/12, 13/14; different = 59/60, 34/38. Saved as docs/duplicate_check_20261112/user_confirmed_groups.json ("10" read as pair 10 plus IDs 10-12; awaiting confirmation).
- Result: 9 groups, 10 extra IDs -> count 97 -> 87; extra area 0.040 m2 (6.3%) -> 0.593 m2 (kept the largest area per group).
- Two kinds: (a) weed lost then found again under a new ID one frame later (7 groups); (b) one plant split into two boxes in the same frame and both counted (10/11 in frame 68, 13/14 in frame 75).
- Cause seen for 35/37 and the false flag 34/38: in frame 185 the tracker's predicted positions for IDs 34 and 35 did not move from frame 184 although the ground moved about 270 px, so 35 was lost and 38 landed near 34's stale prediction.

## 2026-11-12: Tracker fix from the duplicate review (counting v19 + bridged matching)

- Correction: the October review (COUNTING_USER_REVIEW_20261013.md) used the SAME source video, row_videos/import_20260831_231130.mp4. An earlier run of its replay against import_20260831_222625.mp4 was the wrong video and is not evidence.
- Diagnosis on the phone (DuplicateReviewReplayTest, saved boxes, motion re-measured): 24/25, 67/68, 75/77, 83/84 were lost while the track was in a provisional (unsure) motion bridge although the new box overlapped the bridged prediction by IoU 0.46-0.65; 10/12, 35/37, 78/79 lost because motion failed on the next step and the prediction stayed at the old place (all tracks froze in 184->185 while the ground moved ~270 px; ground speed in these stretches was a steady 270-300 px/frame).
- Change (WeedTrackCounter.bridgedMatchScore): when the normal score is 0, a same-class box may continue (a) a provisional track within 2 frames, or (b) a track whose motion failed on the very next frame, shifted by the median ground shift of weeds matched in consecutive frames (last 3 frames). Requires IoU >= 0.30 with the prediction and size ratio >= 0.35; score 0.4 + IoU (below confident matches). Constructor flag bridgedMatching (default true) exists only for comparison tests. This relaxes October rule 4 ("provisional predictions cannot match") for strongly overlapping same-class boxes; unit test provisionalMotionNeedsFreshConfirmationBeforeMatching replaced by provisionalMotionMatchesOnlyAStronglyOverlappingSameClassBox (+ low-overlap, other-class, much-larger-box cases stay new) and weedLostOnTheNextFrameFollowsTheRecentGroundShift.
- Results on the phone: duplicate review 5 of 8 "lost then found" fixed (24/25, 35/37, 67/68, 75/77, 83/84); still split 10/12, 39/43, 78/79; same-frame splits 10/11, 13/14 unchanged (not trackable); different pairs 34/38, 59/60 still separate. October review (correct video, enforceReview=true) 7/7 pass. Whole-run replay: 97 without the change (matches the saved run), 91 with it; joined [24,25] [35,37] [67,68] [71,72] [75,77] [83,84]; 71/72 was not in the review -> picture duplicate_pair_11.jpg sent to the user.
- JVM suite: 298 tests, 296 pass. The 2 failures (IngredientReferenceCopyTest labelReviewWarnings..., VineyardScenarioGuidanceTest countryAndRegion...) are in files unchanged since before this session (stale after the state/catalog updates) -> fix with the other stale tests before the full test run.
- Fixtures: androidTest assets counting_review_20261112.json (82 frames, 12 relations) and tracking_run_20261014.json (all 416 frames). Backup: scratchpad/backups/before_tracker_fix_*.tgz.
- User confirmed 71/72 is the same weed (duplicate_pair_11.jpg): all 6 joins of the whole-run replay are correct (97 -> 91). Added to counting_review_20261112.json (13 relations). The three still-split pairs 10/12, 39/43, 78/79 are marked notYetFixed; with enforceReview=true the replay enforces all other non-same-frame relations and passes on the phone.

## 2026-11-12: Stale tests updated; full test run green

- Final results: JVM 298/298; phone app/UI 106/106 (all top-level androidTest classes + PaperFinderDeviceTest + VegetationAreaTest); replays DuplicateReviewReplayTest#replayUserReviewedDuplicates and UserCountingReviewTest#replayReviewedIdentities (source import_20260831_231130.mp4, enforceReview=true) 2/2. Saved app data (analysis history, video history, units) byte-identical to the backup taken before testing (scratchpad/backups/prefs_20261112). Video/ML benchmark tests that need extra arguments were not run.
- Tests updated for intended changes only: catalog review date 2026-11-09; NY now covered (TX used as an uncovered state); oryzalin hidden in OR/NY/PA (state registry); state-registry warnings excluded from the label-review copy test; 2026-11-09 Detailed guidance layout (Your vineyard card, numbered cards, Other options, Show reasons, Details and sources, Sources and notes, Back instead of View detection results); 2026-11-10 restyle sizes and colours (titles 24/21, body 14, labels 13 grey, black card titles, pill buttons, rounded boxes); "Measurement units" label without colon; required Vineyard location; scenario test now covers all 7 covered states (6930 combinations). AreaStatusDisplayTest failures in the first run were timing (screen asleep) and passed on rerun.
- App fixes found by the tests: (1) Details and sources "Reviewed label" line showed catalog formulation text with brand names (Valor, Chateau, AIM, Gramoxone, Matrix FNV, Mission); it now uses brand-free wording via ingredientReferenceText (catalog unchanged). (2) Analysis result View video / Share / Delete buttons clipped "Delete" at 320 dp with 1.5x text; the row is now a FlowRow that wraps.

## 2026-11-12: Plan change and area lower limit

- User decision: no launch yet. Order: (1) edge-only weeds as a lower limit; (2) in-box weed segmentation setup; (3) depth-based volume (Depth Anything, scale-corrected on the soil around each weed using the measured camera height/tilt; needs segmentation; validate with ruler-measured weed heights); (4) model accuracy; then full testing and release prep. Saved in memory (accuracy-before-launch).
- Area lower limit: WeedCounts.measuredAreaM2 / unmeasuredWeeds; AnalysisResult.areaLowerBoundM2 / unmeasuredWeedCount (analysis store indices 67-68), set by VideoFrameAnalyzer only when the total is unavailable because of IncompleteView/NoMeasurement causes alone, the camera setup is valid, and some (not all) weeds are measured. Results show "At least X" as the weed area with the note "N weeds were seen only at the image edge or had no usable view... lower limit; weed cover and amounts need every weed measured." Cover %, class areas and herbicide amounts stay unavailable. Older analyses need detection again to get the lower limit. New JVM test AreaLowerBoundTest (compiled, not run yet, per test-at-the-end).
- Found for the volume work: GuidanceSentencePatterns per-type volume calls volumeCm3ForArea(grassArea, 0), but class 0 is dicot in WeedTrackCounter (16 cm dicot, 13 cm monocot); the per-type split therefore swaps the assumed heights. To be replaced by measured (depth) volume; fix then.

## 2026-11-12: Weed outline (segmentation) setup

- Class order fixed in mobile/model/labels.txt and MODEL_CONTRACT.md (0 = dicot, 1 = monocot, as in weed_model_manifest.json and the counter); contract has a new "Weed Outline (Segmentation) Model" section. Originals backed up in scratchpad/backups. Weed_VDO_2/3/4 "_ng" folders are "not good" (user) and excluded.
- tools/export_weed_crops.py: runs the YOLO26 .pt on sampled frames (upright via CAP_PROP_ORIENTATION_AUTO), keeps boxes clear of the 1% edge margin, saves crop (box + 15%), draft outline from the app's exact green rule, manifest.csv, LABELLING.md. Export done: mobile/segmentation_data/crops_20261112, 377 crops from 27 videos (Weed_VDO_1 + Weed_VDO_5; 310 dicot, 67 monocot), every 2 s, max 15 per video. Drafts visibly include green grapes.
- App slot: inference-runtime MaskModel (LiteRT Interpreter, CPU 2 threads; assets/models/weed_seg.tflite, absent -> null) and ml/WeedSegmenter.kt (crop = box + 15%, resize to S, threshold 0.5). greenVegetationSamples takes optional per-box masks; without a bundled model nothing changes. Area method gets "; weed outline from the segmentation model" when used; Model details say so.
- tools/train_weed_segmentation.py: LR-ASPP MobileNetV3-Large, NHWC 0..1 in / probability out, split by video, BCE+Dice, reports IoU and weed-area error inside the box for the model and the green rule, exports with litert_torch and checks LiteRT vs PyTorch.
- Smoke run (draft outlines as labels, 1 epoch, no pretrained weights; NOT a usable model): export [1,256,256,3] -> [1,256,256,1], max difference vs PyTorch 1.2e-7, 13.0 MB. On the Samsung via MaskModelDeviceTest: loads and runs, 54.9 ms per crop on CPU; no outline model bundled in the app (2/2 pass). At ~2 boxes per frame this would add roughly 45 s to an 83 s Standard detection; consider running it only on the views kept for area, GPU or int8 later.
- Tests added (compiled; JVM ones not yet run): AreaLowerBoundTest, WeedMaskTest; device MaskModelDeviceTest (ran). Test asset androidTest/assets/segmentation/untrained_test_model.tflite is the untrained smoke model, for the test only.
- Next: user labels crops into crops_20261112/labels/; then train for real and compare against the green rule before bundling.

## 2026-11-12: Weed height research (for volume)

- Depth Anything V2 Small metric, soil-scaled (tools/depth_height_research.py, on the saved 2026-10-17 depth maps; weights no longer cached): the per-weed scale factor was consistent (0.13-0.16, i.e. the model puts this ground ~7x too far), but soil pixels' own heights spread -7..+21 cm and weed heights came out 1.6-4.9 cm or negative (-3 cm) for weeds that are visibly taller. Too noisy at this range. docs/depth_soil_scaled_heights_20261112.json.
- Motion parallax (tools/parallax_height_research.py): DIS optical flow between two frames 0.05/0.1 s apart, RANSAC ground-plane homography on non-green pixels around the weed (only inliers count as soil), h = H(1 - 1/r) with r = weed flow / plane flow. On import_20260831_231130 (H 0.82 m, unverified): soil inliers -0.8..+1.1 cm (10-90%) for every weed; top heights (p95) #59 23.8/15.4 cm, #83 16.9/13.6, #79 8.9/7.2, #68 2.5/2.3, #12 4.6/11.1, #25 (against a trunk) -4.1/8.5; #1 skipped (ATV stopped, 0.6 px). docs/parallax_height_trial_20261112.json. Plausible for large weeds, about 10x less soil noise than the depth model, but the two gaps disagree on some weeds and weeds against trunks fail. No ruler data yet: not validated.
- Needed before the app: forward-backward flow consistency and several frame pairs per weed (agreement check), handling of weeds next to trunks/posts, wind check, and ruler-measured heights from the field day. Android has OpenCV DIS (video module) already in the app.

## 2026-11-12: Motion height and measured volume in the app (experimental)

- Quarter-size check on the computer (tools/parallax_height_research.py at scale 1/0.5/0.25): large weeds within ~1-3 cm of full size; small weeds 1-3 cm lower. The app uses the existing 480-px grey tracking frames.
- ml/MotionHeight.kt (port of the research tool): DIS flow forward/back on small grey frames, forward-backward check 1 px, RANSAC ground homography (1 px) on non-weed pixels in a ring (box + 40%), inliers >= 20%, ground shift >= 5 px (ATV moving), h = H(1 - 1/r); pairs at +33/50/67/83 ms; a height needs >= 3 pairs within max(1.5 cm, 12.5%) of their median (one stray pair dropped).
- VideoFrameAnalyzer: a second TrackingFrameReader for the height frames (does not disturb the motion decoder); after each frame, counted weeds still without a height, clear of the 1% edge, get up to 3 attempts; weed pixels come from the outline model when bundled, else the green rule; the tracking JSONL gets "heights" (topCm/medianCm/pairs or notMeasured reason) and timingMs.height.
- WeedTrackCounter: per-weed height; volume = area x median weed-pixel height (cm3); WeedCounts.measuredVolumeCm3/weedsWithVolume; full volume only when every weed has area and height. The built-in 16/13 cm assumed heights are no longer used for new analyses (volumeCm3ForArea still exists for old records and tests).
- AnalysisResult.volumeLowerBoundCm3 / weedsWithVolume (analysis store 69-70); volume method "Weed area times weed height measured from ATV motion (experimental; not yet checked against ruler heights)". Results: "At least X" volume with "Experimental: height measured for N of M weeds..."; per-type volume split hidden for measured volume; method note method.volume_motion.
- Phone run (MotionHeightRunTest, import_20260831_231130.mp4, saved setup H 0.82 m / 72 deg / FOV 60.47x47.22 "Auto checked from this phone", Standard): 91 weeds; area at least 0.473 m2; heights tried 88, measured 61; not measured: 16 pairs disagree, 6 ATV nearly stopped, 2 negative, 2 too few pixels, 1 no ground fit; volume at least 19,806 cm3 from 61 weeds; height time 30.5 s of 119.6 s (84.3 s without heights). Log: docs/motion_height_run_20261112_tracking.jsonl. No history written.
- Next: measure at each weed's best view (largest, most central) instead of the first clear view (#59 8.3 vs 13.6 cm and #83 5.3 vs 16.2 cm on hand-picked views); reduce time (fewer pairs, faster DIS preset) after accuracy is known; ruler validation on the field day. Tests needing update at the final pass: WeedTrackCounterTest volume assertions (assumed heights), GuidanceSentencePatternsTest group volumes, MotionHeightRunTest added (needs sourceVideoPath).
- Same day, views and speed: measuring up to 3 clear views per weed (height = median of measured views) gave 121 attempts / 90 measured views but the same 61 weeds, +42.0 s; 23 weeds had 2+ measured views and their heights agreed closely (view-to-view top difference median 0.4 cm, max 4.5 cm; median-height difference median 0.4, max 2.8 cm) - repeatable, accuracy still unknown. Weed tops p10 1.1, median 3.8, p90 10.6, max 12.7 cm. DIS PRESET_FAST: 54 weeds measured instead of 61, 25 disagreeing pairs, 28.7 s; kept PRESET_MEDIUM. Final setting: MEDIUM, up to 2 views per weed.
- Final configuration run (MEDIUM, 2 views): 91 weeds, area at least 0.473 m2, 61 weeds with height (111 attempts, 83 measured views), volume at least 19,409 cm3, height time 34.2 s of 129.4 s.

## 2026-11-12: Detector accuracy (step 4) - hard frames and retraining tools

- Baseline (training run weed_yolo26s_960, CANVAS2026/assets 21-22): mAP50 0.698 (dicot 0.708, monocot 0.687); dicot/monocot mix-up ~2%; ~28-29% of labelled weeds missed (predicted background); many background false alarms. Accuracy gains must come from misses and false alarms, not the class split. The validation split is probably frames from the same videos as training (optimistic).
- The original training set is NOT on this Mac: weed_yolo26s_960_args.yaml points to C:\Users\worasit.sangjan\Desktop\images\data.yaml (Windows PC). Classes un_Dcot (0), un_Mcot (1). Weed_Image/ has 2,310 images but no label files.
- tools/find_hard_frames.py: runs the .pt on every 3rd frame at the app's minimum score 0.10 with the app's own box filter (nonMaxSuppression in WeedModel.kt), then flags frames: flicker (weed seen in the frames before and after, after phase-correlation ground shift, but not here = likely miss), split (two kept boxes overlapping >= 30% of the smaller), class flip, borderline (0.10-0.30), plus 2 random frames per video. Keeps up to 8 hard + 2 random frames per video, >= 1.5 s apart; writes images/, draft YOLO labels/ (score >= 0.25), review/ pictures with coloured hints, classes.txt, manifest.csv, LABELLING.md. Trial on 20250801_083355: 45 s per video; clear misses visible (large weed missing in one frame, small far weeds without boxes).
- tools/retrain_detector.py: merges the original data.yaml with corrected hard-frame folders; frames from ~20% of videos are held out as a field check ("test" split, never trained on); trains from the current weights with the original main settings; scores current vs new at score 0.10 on the field check and the original val; report.json. Dry run (--prepare-only + evaluation) passed on a made-up dataset.
- Full scan done: mobile/detector_data/hard_frames_20261112, 270 frames from 27 videos (Weed_VDO_1 + Weed_VDO_5; 216 hard + 54 random; 469 MB). In kept frames: 46 likely misses (flicker) in 44 frames, split pairs in 168 frames, class flips in 12, borderline boxes in 199. Over all scanned frames: flicker 324, split hints 4,352, class flip 269, borderline 37,852. Weed_VDO_1 frames show strong ATV shadows and long continuous grass strips along the drip line boxed as several tall overlapping boxes: the "one plant = one box" rule is unclear for continuous grass; the box rule should match the original training labels.
- Retrain smoke test (1 epoch on a made-up 6-image set): trains, saves best.pt, scores current vs new on field check and val; report.json written. Pipeline works; real run needs the original dataset from the Windows PC plus corrected hard frames.

## 2026-11-12: Height from bigger views, and filled-in heights for unmeasured weeds

- Checked the "first view is lower" worry: in the phone run each weed appears in only 1-3 sampled frames (#59 once), and the hand-picked research boxes were much larger (#59 ~5x the app's box; #83's touched the image edge, which the app skips). The low app heights come mostly from smaller boxes (less of the plant), not from a bad view choice.
- WeedTrackCounter: one extra height attempt (3 max) when a weed later shows a box >= 1.3x its biggest measured view; the weed's height = median of views with box >= 70% of the biggest measured view. recordHeight/needsHeight take the box area.
- No grower height input (user, 2026-11-12: growers cannot enter weed heights). Instead fillVolume(): when >= 10 weeds have a measured height, each weed with an area but no height uses the median height of the 7 measured weeds of the same type closest in log-area (all types if that type has < 7 measured). VideoFrameAnalyzer applies it at the end: full volume when every weed has an area, else "At least". AnalysisResult.weedsWithEstimatedHeight (analysis store index 71); volume method "...with similar-weed heights for unmeasured weeds..."; results text volume.motion_filled / motion_filled_partial says how many weeds were measured and how many were filled in and how; method.volume_motion_filled in Measurements and notes; Model details description added (user asked that the calculation be shown).
- Built (assembleDebug + test compile); phone not connected, not installed. FillVolumeTest added (compiled, not run, per test-at-the-end).
- Phone run after both changes (MotionHeightRunTest, import_20260831_231130, saved setup): 91 weeds; area at least 0.473 m2 (15 weeds without area, edge-only); 61 weeds with measured height, 15 filled in from similar weeds; volume at least 25,265 cm3 (was 19,409 measured-only); height attempts 112 (111 before: the bigger-view rule added 1 attempt, no new weed measured), measured views 84; height time 39.4 s of 139.7 s. Not measured: 17 pairs disagree, 4 ATV nearly stopped, 3 too few pixels, 3 negative, 1 no ground fit. Shared prefs unchanged (md5), screen stay-on reset.

## 2026-11-13: Local database (SQLite) and the plan to narrow herbicide references

- User idea (2026-11-13): use the organised data plus measurements (count, type, area, volume, height) and grower answers to narrow the herbicide references instead of listing every matching product. Agreed order: (1) database with per-weed records; (2) narrowing; (3) review product data for missing label height/stage limits (only Liberty 280 SL and ISK flazasulfuron have WeedHeight rules today). Safety rules stay: label facts only, no "use this", no rates beyond verified label rows, non-fitting products shown collapsed with the reason, height-based checks marked experimental until the ruler field day.
- Step 1 done: WeedDatabase.kt (Android's built-in SQLite, no new library), file weedscanner.db, version 1. Tables: drives (id, video, block_name, row_name, analysed_at_ms, video_s, row_length_m, weeds/monocots/dicots, area_m2, area_lower_m2, volume_cm3, volume_lower_cm3, cover_percent, surveyed_m2, scan_quality, record_text = the old field format, so nothing is lost), index on block/row/date; weeds (drive_id, track_id, class_index, first_seen_s, last_seen_s = place along the row in video time, area_m2, height_cm, height_source Measured/Filled, volume_cm3); meta.
- AnalysisHistoryStore keeps the same functions (load/save/saveGrowerContext/saveCoverTarget) on top of the database, plus loadWeeds(driveId). Old shared-preference records are copied in once (meta "copied_from_shared_preferences"); the old copy is left untouched. Loaded records do not carry weeds, so saving them never wipes the weeds table.
- AnalysisResult.weeds (List<WeedRecord>) is filled at the end of analysis from the tracker (CountedWeedSize now has trackId, first/last seen ms; FilledVolume.filledHeightsCm per weed).
- Phone (R5CX2176EJY): installed; 2 old records copied (WSU row 4: 97 weeds; Block A row 7: 441 weeds); shared prefs md5 unchanged (11ba1f1a...). Weeds table empty until a new analysis is run - per-weed saving not yet checked on the phone.
- Video list (VideoHistoryStore) still in shared preferences; move later if needed.
- Final test pass: phone tests that edit the raw shared-preference text (AreaCalibrationPersistenceTest, AreaStatusDisplayTest, CoverTargetPersistenceTest, GrowerContextPersistenceTest, GrowerQuestionsFlowTest, RecordingLabelsPersistenceTest) must switch to decodeLegacyRecords() for old-format checks and pass a test database name to AnalysisHistoryStore(context, "test_...db") so they never write the real weedscanner.db. Add a store test for weeds save/load and the one-time copy.
- Step 2 started (same day), measured height for label height limits: much of the narrowing already existed (ProductReferenceSections: existing weeds / prevention / not shown with reasons; best fit by covered count; weed height not asked). New: per-weed plant height (top = median of kept views' 95th-percentile pixel height) kept as CountedWeedSize.measuredTopCm -> WeedRecord.topCm -> weeds.top_cm (database version 2, ALTER TABLE on upgrade; checked on the phone: column added, 2 drives intact). MeasuredWeedHeights (ProductReferenceAssessment.kt): from measured weeds only (filled-in heights excluded), >= 10 measured; groups under 3 in / 3-6 in / over 6 in; height class = tallest group holding >= 10% of measured weeds. When the grower has no height answer, WeedHeight rules use that class and the reason adds "Measured from the video (experimental, not yet checked against ruler heights): of N weeds measured, a under 3 in, b 3 to 6 in, c over 6 in; tallest X in (Y cm)." Only Check-effect rules use height today (Liberty 280 SL over 6 in rate table; flazasulfuron targets under 4 in - wording changed to "some weeds here may be taller", no longer "Your answer says"). ProductReferencesSection loads the drive's weeds (driveId = record.id). MeasuredWeedHeightsTest added (compiled, not run). Not yet seen on screen: needs one new analysis (older drives have no per-weed rows).
- Still to do in step 2: show heights as a visible line, not only inside each product's fold; main weed type by area share instead of count; weedy length along the row for spot treatment; then step 3 (review label height/stage limits for the other 16 products).
- Phone check with the user's new analysis (import_20261113_142207, 99 s, WA, 3-year vines, budbreak-flowering, harvest yes; no block/row labels): drives row saved; weeds table 203 rows (51 dicot, 152 monocot = drive totals), 46 with area (157 without: IncompleteView, so area "at least 0.84 m2", cover unavailable), 32 measured heights, 14 filled, summed volume 61,870 cm3 = drive volume lower bound; seen 0.0-98.8 s along the video. Plant tops: 28 under 3 in, 2 at 3-6 in, 2 over 6 in (tallest 34.2 cm and 22.6 cm, both grass - worth a visual check), so height class 3-6 in. Flazasulfuron and Liberty were not options for these answers (flazasulfuron: stony soil; Liberty not listed for WA), so the measured-height line had nowhere to show - correct behaviour.
- Bug found and fixed: changing the flazasulfuron rule wording in product_references.json broke the review fingerprint (reviewedProductSha256 / reviewedUseFingerprint), so the whole catalog refused to load ("Product references could not be loaded"). Reverted the JSON; reviewed rule text must never be edited without re-review. Instead, in code, when the measured height is used, a sentence starting "Your answer" is left out of the rule text and the measured summary is added.
- Fixed: the Analysis list card showed "Weed area: Unavailable" / "Weed volume: Unavailable" while the result showed "At least ..."; the list now shows the same "At least" values (checked on the phone: At least 0.84 m2, At least 0.062 m3).

## 2026-11-13: Under-vine zone (count only between two lines)

- User request: count weeds under the vines only, not in the driving lane. In portrait rear-ATV video the row runs left to right; the drip line sits ~10% down the picture, the bare under-vine strip ends ~62-69% down, below is the lane grass and the ATV tyre.
- UnderVineZone (top/bottom as shares of the upright picture height, encoded "v1;top;bottom"; min 10% apart; default 10%/65%); UnderVineZoneStore (prefs viweed_under_vine_zone) keeps the mount's lines between app starts; copied into RowMetadata.underVineZone (video store index 22, analysis store index 72) for every new recording/import.
- Setting lines: recording screen button "Set under-vine lines (now: whole picture)" / "Under-vine lines: x% to y% · Adjust" -> panels hide, drag lines over the live preview, Done / Use whole picture; while recording the lines and shading stay on screen. Camera preview now requested at 16:9 (was CameraX default 4:3) so the screen matches the recorded video. Saved/imported videos: Edit video setup shows the first frame (1 s) with the same draggable lines ("Set lines" / "Use whole picture").
- Analysis: a detection counts only if its box bottom (root point) lies between the lines (tracking, area, heights all use the kept detections); tracking log "outsideZone" per frame; annotated video shades outside the lines and draws them; AnalysisResult.underVineZone; Detection results says "Counted between the under-vine lines only (...)" or "Counted in the whole picture, including any driving lane in view."
- Surveyed ground area fixed: it used the picture WIDTH (along-row direction) as the across-row swath; now it is the flat-ground distance between the two lines along the picture HEIGHT (groundWidthBetweenM), times row length. 0.82 m / 72 deg: whole picture 1.10 m across (old formula 0.75 m), 10-65% band 0.65 m. Older saved results keep their stored numbers.
- Phone comparison (MotionHeightRunTest, user's import_20261113_142207, 65 m row, test setup 0.82 m / 72 deg): whole picture 203 weeds (152 grass, 51 broadleaf), ground 71.2 m2; lines 10%/66%: 82 weeds (57 grass, 25 broadleaf), ground 42.7 m2. Annotated frames show the removed boxes were lane grass. Saved data unchanged (md5 of prefs and weedscanner.db). The strip still shows small green seedlings without boxes: detector misses, covered by the hard-frame retraining.
- Final test pass: tests on estimateSurveyedGroundAreaM2 / cover need new expected values (axis fix); add UnderVineZone parse/containsRoot tests and a groundWidthBetweenM test.
- Correction (same day): Record Video always opens the phone's own camera app; the in-app CameraWorkspaceScreen (where the line button was first added) is never shown, so the user could not find the lines. The lines now live on Detection setup (every recorded and imported video passes through it): Video tab -> Detect -> step 1. Recorded and imported videos both take rowMetadata.value, so both start with the saved lines.
- Detection setup reorganised into numbered steps like Analysis results: (1) Prepare this video = under-vine lines + paper reference (optional); (2) Detection mode; then Start detection.
- Line drift check (user's 203-weed video, drip pipe found in 59 of 99 one-second frames): pipe at 6-17% of picture height (p10-p90), median 10%, max 26%. With fixed 10%/66% lines the strip is well framed from 16 s to 81 s; the start (post, 3 s) and end (headland grass, 95 s) are the bad frames (docs/under_vine_zone_drift_20261113.jpg). So the editor no longer uses the first frame: a time slider (starts mid-video) picks the frame to draw on, and a strip of 6 frames across the video shows the same lines as a check. Line drag consumes the gesture so the page does not scroll. Possible later step: lines that follow the drip pipe per frame (hidden in ~40% of frames, needs care).
- Detection setup is now two pages (user request; no separate intro page, since it runs for every row): Video -> Detect -> "Detection setup · Step 1 of 2: Prepare this video" (video card, (1) Under-vine lines, (2) Paper reference (optional), Next: Detection mode) -> "Step 2 of 2: Detection mode" (summary of what is counted and whether paper is used, the quality options, Start detection). Back on step 2 returns to step 1. Checked on the phone.
- Incident while restructuring: a scripted edit of VideoScreens.kt replaced everything from ScanSetupScreen to the end, deleting ScanningVideoScreen and DetectionVideoPlayer (no git in this project). Recovered from Claude Code file history (WeedScannerApp.kt backup of 2026-11-10 before the code split) using the original split boundaries; checked against the last good APK (15:43): the compiled Compose group sizes of both functions match exactly (ScanningVideoScreen L53/L2959; DetectionVideoPlayer L2/L956/L930/L1972), and no user-visible text was lost. Lesson: put this project under git before more large edits.

## 2026-11-13: Folder cleanup and reorganisation before git

- Deleted (rebuildable or obsolete; checked for references first): build outputs (app, root, inference-runtime, runtime-benchmark), .gradle, .gradle-sandbox, .kotlin, .uv-cache, work/ (October design previews + node_modules), runs/ (empty), WEEDSCANNER_ANDROID_NOTES.md (outdated), the web prototype (app.js, index.html, styles.css, server.py, .runtime: its uploaded video was a byte-identical copy of data/videos/Weed_VDO_5/20250801_083355.mp4), top-level icon package (identical to android/branding), AGENT.md (pointer to AGENTS.md), Code/1_extract_frame.py (early script, replaced by tools/), __pycache__, .DS_Store. About 5 GB freed (141 -> 136 GB).
- New layout (see README.md): android/ (was mobile/android_app), ios/ (README plan), shared/model (contract, labels, weed_yolo26s_960.pt + args.yaml, moved out of the app's assets: the app runs the .tflite, so the APK no longer carries the .pt), shared/reference-data (the four reference JSON files; app/build.gradle.kts adds it as an assets source dir), shared/reference-sources (herbicide matrix .xlsx, rescued from the prototype outputs), shared/decision-support, docs/ (START_HERE, SKILL), data/ (videos/, images/, detector_data, segmentation_data, training_runs = old prototype/detect_models), research/ (Literature, Meeting, CANVAS2026, Munuscript, docx, app_image, prototype_assets).
- Updated paths: scripts/*.mjs -> ../../shared/reference-data; IngredientReferenceCopyTest -> ../../shared/reference-data; tools model defaults -> ../shared/model/weed_yolo26s_960.pt; tool examples -> ../data/...; AGENTS.md, docs/START_HERE.md, docs/SKILL.md. tools/requirements.txt (84 packages, uv pip freeze) so the Python environment can be rebuilt.
- Checked: assembleDebug + unit/phone test compile from android/; packaged reference JSON and both .tflite byte-identical to the last good APK; scripts' paths resolve; Python env still imports ultralytics/cv2 after the move; installed on the phone, no crash.
- Root .gitignore keeps data/, research/, builds, caches, venvs, keys and personal settings out of git. Preview: 424 files, ~171 MB, largest 36.6 MB (.tflite). No secrets; the Windows user name appears in 3 training-path notes.
- Under-vine lines on their own page (user request, 2026-11-13): Prepare this video now shows short summaries that fit on one screen (video card; (1) Under-vine lines: status + Set lines / Adjust lines; (2) Paper reference: status + Mark paper in video; Next: Detection mode). Set/Adjust lines opens "Under-vine lines" (AppTab.UnderVineLines, UnderVineLinesScreen): lines shown at once (saved ones or the 10%/65% start), frame slider (starts mid-video), check strip, Save lines / Use whole picture -> saves (this video + default for new videos) and returns; Back returns without saving. Checked on the phone (no lines saved during the check).
- Prepare this video wording (user request): each card now says what the step is in plain (non-italic) text, then "Now: <setting>" with its button on the same row (Set lines / Adjust lines; Mark paper / Change); page fits on one screen on the S24 Ultra (checked). Lines page sentence reworded: saved lines are used for this video and new recorded/imported videos start with them (mount usually unchanged); adjustable per video.
- Open question for the user: lines that follow the drip pipe per frame (pipe at 6-17% of picture height p10-p90, max 26%, hidden in ~40% of frames in the 203-weed video), holding the last position when hidden, falling back to fixed lines without a pipe; test against fixed lines on the user's videos before use.
- Wording (user): lines mark the "under-vine zone" (labels Zone top / Zone bottom, no drip-line wording); paper reference described as a known-size reference for more accurate area and volume (no camera height); explanation under Save lines removed.
- Zone-following research (tools/under_vine_zone_follow_research.py, docs/under_vine_zone_follow_20261113.jpg): per-row profiles (greenness, brightness, dark share, vertical edges) of each frame aligned to the frame where the lines were drawn (shift +-25%, scale 0.88-1.12). User's 203-weed video, lines 10%/66% drawn at 52 s, checked in the 62 one-second frames where the drip pipe is visible: fixed lines off by median 3.5%, p90 8.9%, max 17% of picture height; followed lines off by median 1.9%, p90 2.8%, max 3.5% (includes pipe-finder noise). At 76-86 s the zone slid down up to 12%; fixed bottom line cut the zone, followed lines stayed on it. Row start (1 s, post) and end (96 s, headland) give large shifts: need a confidence floor / hold-last rule. Not yet in the app.
- Zone following built into the app (2026-11-13): ml/ZoneFollower.kt (port of the research tool: 135x240 per-row profile of greenness, brightness, dark share, |Sobel y|; 9-tap vertical blur; standardised; shift +-25% x scale 0.88-1.12 search). Saved lines (UnderVineZone v2) carry the profile of the frame they were drawn on (Base64 int8). Analysis: 15 frames at 5-95% are matched first; the lines follow only if the median match >= 0.7, else fixed lines as before. Per frame: accept a match >= max(0.6, video median - 0.1); each line moves <= 8% of picture height per second and stays within 20% of where it was drawn; otherwise hold. Annotated video shades/draws the moving lines; tracking log has zoneTop/zoneBottom/zoneMatch; AnalysisResult.underVineZoneFollowed / underVineZoneMatch (store indexes 73-74); results text says whether the lines followed the zone. Lines page check strip shows followed positions and says follow / stay fixed.
- Other footage check (Python): older July-Aug 2025 videos (camera pointing down, no lane, uniform dry grass) match poorly (median 0.20-0.61) and following there was no better or worse than fixed lines, so they fall back to fixed lines. Both November mount videos pass (0.83, 0.72).
- Phone runs (MotionHeightRunTest, -e zoneReferenceSeconds): 203-weed video, lines 10%/66% drawn at 52 s: fixed 82 weeds (57 grass, 25 broadleaf) vs following 59 (33 grass, 26 broadleaf); the difference builds 60-90 s when the zone slid down and the fixed top line took in grass beyond the row (red box at 88 s, docs check). Lines held at 8%/68% through the end-of-row headland after the relative score rule (before it they were squeezed to 0-48%). Second video, 12%/68% drawn at 65 s: fixed 76 (42 grass, 34 broadleaf) vs following 72 (36, 36); top line ranged 3-18%, bottom 62-78%. App lines match the Python tool within ~1% of picture height. Saved data unchanged (md5).
- Noticed: in the last ~10 s of the 203-weed video (headland after the row end) grass counts rise (19 -> 33 grass between 86 and 96 s) with fixed or following lines. Possible follow-up: frames that do not look like the row at all (very low zone match) could be left out of counting.
- Headland / outside-the-row frames (checked, NOT built): the zone match is low at both ends of both November videos (start 0.32-0.55, end 0.43-0.52, in-row mostly 0.6-0.9), and those edge stretches held 8 of 59 and 6 of 72 counted weeds. But by eye the low-scoring starts are the row start at the end post / anchor wire with real under-vine weeds, and the second video's low end (92-94 s) is still in the row; only the first video's last ~3 s (96-98 s) are headland grass. A score-based trim would drop real weeds, so it was not added. Advice: stop recording when the ATV leaves the row; optional manual "row ends at" trim only if that is not workable (user prefers no per-drive input).
- Paper reference page (user requests): "Pick a frame" text now says the strip is the first 15 seconds, one frame every half second; "Paper not found automatically" line removed (and no "found in 0 frames"); Letter/A4 sizes shown in the Setup units (21.6 x 27.9 cm / 8.5 x 11.0 in; 21.0 x 29.7 cm / 8.3 x 11.7 in) without source links (user exception to cite-every-fact); Result shows the field of view used (e.g. 60 x 47 deg, Auto checked) with Change, and a missing field of view gets a "Set field of view" button; both open Edit setup and return to the paper page (videoSetupReturnTab). Corner taps are not kept across that trip (re-tap after changing the field of view).

## Code and algorithm review (2026-11-14)

Reviewed counting (WeedTrackCounter), area (WeedSizeEstimator, TrackAreaMeasurements, AreaFill), volume (MotionHeight,
fillVolume), the analyzer and the database.

Changed (no change to counts, area or volume of new runs):
- weeds table: new `area_source` column (Measured / Filled), database version 3; filled-in areas are now saved per weed.
- Saved pre-November volumes: the grass/broadleaf split used the two assumed heights the wrong way round; fixed.
- WeedSizeEstimator no longer returns an assumed-height volume; volume only comes from measured heights.
- Removed ExperimentalWeedHeightEstimator (replaced by MotionHeight) and its two tests.
- WeedTrackCounter: merged two identical gap constants, removed an unused return value and two aliases.

Checked, left as is:
- Counting a weed the first time it is seen: 23 of 78 weeds in the 2026-11-13 Thorough run were seen in one frame only
  (median confidence 0.25 against 0.72+ for weeds seen 3+ times). Looked at all 23 in the detected video: about 18 are
  real small weeds, so a "seen twice" rule would drop real weeds. Not changed.

Open findings (need a decision or field data):
1. Fallen grape clusters are detected as broadleaf weeds (#15, #20 in that run). Add them as "not a weed" examples
   when correcting the hard frames.
2. Weeds on the under-vine line: 8 of the 23 single-view weeds sat on the lower line and were inside the zone for one
   frame. A weed counts if it is ever inside. Option: decide by where the weed's root is in most of its views.
3. Area of tall weeds is too large: pixels are projected onto the ground, but a canopy at height h is closer to the
   camera, so its true area is ground area x (1 - h/H)^2 (about 0.8 for an 10 cm canopy under a 0.95 m camera).
   The per-weed measured height could correct this; check on the field day with a sheet raised to a known height.
4. In-app camera (CameraWorkspaceScreen, CameraPreview, CameraX) can no longer be reached: Record opens the phone's
   camera app. Removing it would drop about 600 lines, the CameraX libraries and maybe the CAMERA permission.
5. The drive record is one text of 77 position-numbered fields (record_text). It works and old saves depend on it;
   moving the fields to named columns or JSON is a larger change, best after version 1.
6. Explanations are italic on about 50 places (ExplainerText) and plain on the newer pages; pick one style.

## Herbicide narrowing, remaining step 2 items (2026-11-14)

- DriveWeedSummary (new): from the drive's per-weed rows, the grass/broadleaf split of weed area (only when every weed
  has an area) and how much of the row had weeds (1 m stretches; a weed's place = its middle video time x row length,
  assuming a steady driving speed).
- "Herbicide options for these weeds" card now starts with "From this video": weed type by area (mixed stands only),
  measured weed height, and "Along the row: weeds in about X of Y (Z%)".
- Fit ranking uses each type's share of weed area when available, otherwise counts (as before).
- Area to treat has a third choice, "Weedy parts": label rate x ground monitored x share of weedy stretches. Same label
  rule as "Weeds only" (shown only when the label allows treating part of the strip).
- Checked on the phone with the 78-weed run: 32 m of 55 m (58%); glufosinate 4.5-7.7 g whole strip, 2.6-4.5 g weedy parts.
- Not done: step 3 (review the other 16 labels for height/stage limits; needs the user's sign-off). Tests not written.

## Under-vine line rule, plain explanations, tilt finding (2026-11-14)

- Weeds on an under-vine line: a weed now counts while its root was inside the lines in at least half of its views
  (before: if it was ever inside). Weeds rooted up to 8% of the picture height outside a line are followed but not
  counted (VideoFrameAnalyzer zoneMarginShare; WeedTrackCounter zoneHits, uncountTrack). Same video, Standard, lines
  17.8-80.8%: old rule 76 weeds / 0.464 m2, new rule 75 weeds / 0.462 m2 (4 followed but never counted, 1 counted then
  dropped, 1 counted later). Small effect: weeds seen once on the line still count.
- Explanations (ExplainerText / explainerStyle) are plain, no longer italic.
- Finding: the phone's tilt during recording is only saved by the unreachable in-app recorder (PhoneTiltRecorder in
  MainActivity.toggleRecording). Videos recorded with the phone's camera app have no tilt readings, so the typed setup
  tilt (or the paper reference tilt) is used for the whole video. Removed the setup sentence that said recorded videos
  save the measured tilt. Decision pending: remove the in-app camera (recommended for version 1) or record tilt in the
  background while the camera app is open.

## In-app camera removed (2026-11-14)

- User decision: record only with the phone's camera app (Super Steady); typed tilt plus the paper reference for
  version 1. Field day: compare area of a known-size sheet on smooth and bumpy ground; if bumpy is clearly worse,
  build background tilt recording while the camera app is open.
- Removed: camera/CameraPreview.kt, CameraWorkspaceScreen and its panels, PermissionScreen, MainActivity recording
  (toggleRecording, pause, checkCameraCapabilities, detectStabilizationSupport, createVideoFile), the CameraX
  libraries and the CAMERA permission. CaptureScreens.kt 858 -> 304 lines, MainActivity.kt 948 -> 759. APK about 2.4 MB smaller.
- Kept for a later background tilt recorder: PhoneTiltRecorder, writeTiltSamples, withSensorTilt (PhoneTilt.kt, now
  unused). TiltTimeline is still read for older videos that have readings.
- Phone tests GrowerQuestionsFlowTest, RecordVideoFlowTest, RowLengthSetupTest updated to the new WeedScannerApp
  parameters (compiled, not run).
- Checked on the phone: Capture > Record Video > Update GPS and open camera opens the Samsung camera (Super Steady on) without the CAMERA permission. Recording and returning with a new video not tried.

## Six weed-size rules added (2026-11-14, user sign-off "if it is useful, do it")

- product_references.json: WeedHeight Check rules for fluazifop, sethoxydim, clethodim, carfentrazone, paraquat and
  rimsulfuron (label words and PDF pages in docs/LABEL_WEED_SIZE_REVIEW_20261114.md); version
  US-grape-reference-2026-11-14.1; resealed with scripts/seal-reviewed-product-catalog.mjs. Rule count 96 -> 102
  (ProductReferenceStoreTest and product-reference-catalog.test.mjs updated; the node catalog test passes).
- MeasuredWeedHeights.from(weeds, classIndex): grass-only products use grass heights, broadleaf-only products
  broadleaf heights, both-type products all weeds. Fewer than 10 measured weeds of a type = no height check.
- ProductUseAssessment.sizeWarnings: matched weed-size checks show on the card under "Weed size" (not only inside
  Details and sources).
- Not yet seen on the phone (locked). Expected on the 78-weed run: carfentrazone shows the warning (19 of 54 measured
  broadleaf weeds are 3 in or taller); paraquat does not (1 of 54 over 6 in).
- No product names in shown text: cards are headed by the active ingredient (user confirmed 2026-11-14).

## Detailed guidance shortened (2026-11-14)

- User: the herbicide cards were too long and "From this video" repeated other pages.
- "Herbicide options for these weeds": every ingredient is one closed row (name, Best fit / Partial fit, Show), with
  a short flag line when it has a status or a weed-size warning ("Label review needed · Weed size warning"). Tapping
  opens the full card unchanged. The prevention list shows the same flag line.
- Removed the "From this video" block (WeedFactsLines): height is in each weed-size warning, the weedy length is
  under Area to treat when "Weedy parts" is chosen, the type split by area is on the results page.
- Checked on the phone (78-weed run): six rows fit on one screen; Carfentrazone-ethyl opens to its full card.
- Later the same day (user): the flag line under closed rows was removed; warnings show when a row is opened. The card has two groups: "Area to treat" (buttons + one line) and "N ingredients fit equally" (one line + rows).

## Design standard for the whole app (2026-11-16, /impeccable polish colorize typeset layout)

Written standard: DESIGN.md at the repo root. Source of truth in code: ui/AppStyle.kt and ui/theme/. Refinement only:
same look, copy and behaviour; the drift between screens was removed.

- Text: every Text takes an AppText role. Removed all 80 direct MaterialTheme.typography uses and all weight overrides
  outside AppStyle. New roles: subheading (14 bold), bodyStrong (14 semibold), control, primaryButton. Scale is six
  sizes: 24, 21, 17, 16, 14, 13 (the 15sp heading size is no longer used).
- Spacing and corners: AppSpace gained Xxs (2), CardInset (14), InnerRadius (8), Icon (24). Off-scale gaps (5, 6, 7, 9,
  10, 18) and radii (6, 14) were moved onto the scale. Card geometry is unchanged (14 x 12).
- Colour: grey text is AppMuted, which is blue-grey on guidance pages (LocalAppMutedColor) and green-grey elsewhere.
  Selected states use the page colour (AppLink); filled actions use WeedSecondary. Zone line and shade are theme
  tokens. Removed 8 unused colour tokens. Color.kt is grouped by role.
- Shared components replacing one-off code: AppCardActionButton (Detect, Analysis), AppChoiceTile (capture method,
  detection mode; unselected tiles now have an outline), AppChoiceButton (Auto check / Manual), AppSegmentedChoice
  (units, area to treat), AppConfirmDialog (3 delete dialogs, recording-phone dialog), AppOverlayButton (Back and
  Analysis over video), AppPagerDots, appFieldColors (all text fields and drop-downs).
- Guidance pages now use AppScreen (16dp gutter, was 18) with the step line inside the blue block above the title.
- Paper reference cards use the numbered badge (NumberedResultCard) instead of "1." typed in the title.
- Ingredient rows are 48dp high (were 40). Under-vine line labels sit on a dark plate (yellow on straw was unreadable).
- VisualStandardsTest: contrast pairs updated to the current tokens, plus a new test that fails when a screen file
  uses a direct Material text style, a weight override, an off-scale gap or a raw corner radius. 6 of 6 pass.
- Checked on the phone the same day (Setup, Mounting, Camera settings, Capture, Record Video, Videos, Prepare this
  video, Under-vine lines, Paper reference, Detection mode, Analysis list, Analysis result, Detailed guidance with an
  ingredient opened): Prepare this video still fits one screen, no clipped buttons. Found and fixed during the check:
  the phone's Back gesture left the app from sub-pages (AppBackButton now handles system Back too); no tab was
  highlighted on Detection setup pages (now Video); Paper reference had no step line (now "Prepare this video");
  camera recommendations were red (now amber: a recommendation, not an error). Phone tests not run
  (CameraEditThemeTest inspects the Auto check button and may need updating).
- Left as is, to decide: the "ViWeed" line above the four tab titles; the text-only bottom tabs (Material would use a
  navigation bar with icons); the unused dark colour scheme.

## Open-decision answers (2026-11-16)

- Bottom tabs stay text only (no icons). The "ViWeed" line above the tabs stays.
- Dark colour scheme deleted: WeedScannerTheme takes no darkTheme/dynamicColor arguments and always uses the light
  scheme; WeedDark* tokens removed (WeedInversePrimary keeps Material's inversePrimary). No night resources existed.
- Old tilt recording code deleted: PhoneTiltRecorder, writeTiltSamples and withSensorTilt are gone from the app.
  Reading the tilt files saved with older videos (TiltTimeline, sensorTiltNear, recordedSensorTilt) and the live
  "Phone tilt now" reading (rearCameraDownwardTiltDegrees) stay. FrameTiltTest writes that file format with its own
  helpers. FrameTiltTest 6/6 and VisualStandardsTest 6/6 pass; installed on the phone.
- Tall-weed area correction (open finding 3): approved; build after the field day measures a sheet at a known height.
- Zone-following lines: user likes the idea and asked how it works without a drip pipe (it matches the whole strip's
  look, not the pipe; the pipe was only used to grade it). Not built; needs a confidence floor + fixed-line fallback
  and a test on a video without a visible pipe.
- Label weed-size review: already done on 2026-11-14 (all 18 products covered: 2 earlier rules, 6 new rules, 3 with
  no height limit, 7 pre-emergence). The "16 labels not reviewed" note above is out of date.

## Saved drives and videos use named fields (2026-11-16, user request)

- Was open finding 5 (one record_text of 77 position-numbered fields). New SavedRecordJson.kt writes drives
  (drives.record_text) and the saved-video list (prefs saved_videos) as JSON with a name for every value
  ("format": 2). Unknown names are ignored and missing ones take the default, so adding a field cannot shift others.
  Non-finite numbers are left out instead of written as text.
- Old saves still load: decodeRecord / VideoHistoryStore pick the format by the first character. The old writers
  remain only as encodeLegacyRecordText / encodeLegacyVideos for tests that build old saves.
- One-time conversion on start: a drive row is rewritten only if the JSON reads back equal to the old record; the
  old text is kept in table record_text_before_names (meta key record_text_named_fields). The video list converts
  only if every entry reads and round-trips; the old text stays in prefs key saved_videos_before_named_fields.
- On the user's phone: 5 of 5 drives converted (0 left), 4 of 4 videos, every video field identical to the backup.
  Backups before/after: scratchpad/backups/before_named_fields_20261116 and after_named_fields_20261116.
- New phone test SavedRecordFormatTest 6/6 (throwaway database; does not touch the user's saves).
- Warning for the final test pass: RecordingLabelsPersistenceTest and AreaCalibrationPersistenceTest use the real
  stores and clear() the real video list; run only after a backup (or move them to isolated stores). They also
  still edit the analysis prefs, which the app no longer reads since the database (2026-11-13), so their analysis
  checks need rewriting. Their video halves now build old saves with encodeLegacyVideos.
- Desktop tests at this point: 297 run, 11 fail in AreaEstimationStatusTest, AreaLowerBoundTest,
  GuidanceSentencePatternsTest, ModelDetailDescriptionsTest, GroundAreaGeometryTest, WeedMaskTest,
  WeedSizeEstimatorTest, WeedTrackCounterTest (stale after the accuracy work; none touch storage). Fix at the final pass.

## One Room database for all saves (2026-11-16, user request: organised, standard, faster, easy to fix)

- Replaces the same-day named-JSON step above. All saves are in databases/viweed.db (Room 2.8.4, KSP 2.3.10),
  code in app/.../data/: StorageTables.kt (tables), StorageQueries.kt (SQL), ViWeedDatabase.kt, ViWeedStorage.kt
  (the only entry point the app uses), LegacyImport.kt, LegacyFormats.kt + SavedRecordJson.kt (old formats, read only).
  Table layout exported to app/schemas/ (version 1).
- Tables: videos (one column per setup value), drives (setup_* columns + counts, area, volume, methods, detection
  mode, counted zone; grower answers and herbicide references as JSON columns), weeds (per weed, linked to its drive),
  info. Units in column names (_m, _m2, _cm3, _s, _deg, _pct).
- Faster: each save writes only its own row (before: the whole video list, and every drive, on every change); all
  database work is off the screen thread, through one strict queue (reads see every earlier save). Found by the
  tests: a plain single-thread dispatcher let a later save run while an earlier Room transaction was suspended.
- Removed: VideoHistoryStore, AnalysisHistoryStore, WeedDatabase. MainActivity updates the screen at once and hands
  the save to ViWeedStorage; ProductReferencesSection loads weeds with produceState.
- Cover target: an invalid value is ignored (keeps the saved one), as before.
- First start imports the old saves once (prefs saved_videos; old weedscanner.db drives + weeds, or pre-2026-11-13
  prefs), reads everything back and records the outcome in info.imported_old_saves. Old files are only read.
- On the user's phone: "videos 4 (differences 0), drives 5 (differences 0, unreadable 0), weeds 221 (drives with
  differences 0)". weedscanner.db and weedscanner_history.xml byte-identical to the backup before the switch
  (scratchpad/backups/before_room_20261116). The old files can be deleted in a later version.
- Phone tests moved to in-memory storage (StorageTestSupport.kt): storage tests 20/20 pass (SavedRecordFormatTest,
  RecordingLabels-, CoverTarget-, GrowerContext-, AreaCalibrationPersistenceTest, AreaStatusDisplayTest storage case).
  UI tests that were edited (GrowerQuestionsFlowTest, RowLengthSetupTest, SetupUnitsTest) compile but were not run.
- Correction to the warning above: those older persistence tests used the test package's own preferences, not the
  user's; they now use in-memory storage anyway.

## Backend tidy-up: reference loader, settings, code folders, tools (2026-11-16, user request)

- Reference files: one loader, reference/ReferenceData.kt, reads each of the four files once per app start and keeps
  it in memory (before: four loaders in four styles; the 100 KB product catalog was re-read and re-fingerprinted
  every time a guidance screen opened). ProductReferenceStore / VineyardScenarioStore classes removed (parse
  functions kept); HerbicideRecommendationStore renamed HerbicideMatrix (the app shows references, not
  recommendations); loadGuidanceSummaries -> parseGuidanceSummaries. No reference file was changed.
- Settings: data/AppSettings.kt, one file viweed_settings (measurement_units, under_vine_zone). The two old files
  are copied in once (settings_version) and left unchanged. On the phone: Metric and the 1297-character zone
  copied exactly. MeasurementUnitStore and UnderVineZoneStore removed.
- Code folders (packages): reference/, guidance/, measure/, capture/, data/, ml/, ui/; top level keeps MainActivity
  and AppModels.kt (was CameraModels.kt). Map and rules in app/README.md. Files moved by script; contents
  unchanged apart from package and import lines.
- tools/ sorted into model/, validation/, research/ (tools/README.md). Paths fixed (parents[2]; research scripts
  find export_weed_crops in model/). All scripts compile; find_hard_frames and parallax_height_research --help run;
  test_depth_research 7/7. README.md, INFERENCE_BENCHMARK.md and DEPTH_ANYTHING_EXPERIMENT_20261017.md updated;
  older log entries above keep the old tools/ paths.
- Checks: desktop tests 297 run, the same 11 known failures as before (none new). Phone: 43/43 (storage, settings,
  ProductReferenceStoreTest, VineyardScenarioStoreTest, PreliminaryGuidanceStoreTest). Saves on the phone intact
  (4 videos, 5 drives, 221 weeds). Code backup: scratchpad/backups/code_before_reorg_20261116.tgz.
- Still to do (Claude, step 5): herbicide_rules.json and guidance_summaries.json have no review header. Claude
  checks each item against its sources, then adds schemaVersion / reviewedOn / reviewAfter / fingerprint, stating
  "checked by Claude against the cited sources", not a person's review (user decision 2026-11-16).

## Reference files checked and sealed (2026-11-16)

- Claude checked herbicide_rules.json and guidance_summaries.json against their sources (18/18 ingredient rows match
  the EPA labels; CDMS findings for Liberty, Weedar 64 and Roundup rechecked; 39/39 summaries faithful). Five general
  notes lacked sources; the app no longer shows them (PreliminaryGuidancePolicy), but they were corrected with sources
  and plain wording (version 22). Both files now carry the same review header and fingerprint as the other two.
  Details: docs/REFERENCE_REVIEW_20261116.md. Old backups: scratchpad/backups/reference_before_v22.
- Pre-launch list (user, 2026-11-16): redo the full CDMS pass for all products right before release (marketed
  specimens can change); same again at the 2027-02-14 re-check date of the reference files.

## Tidy-up: leftovers, guides, code style (2026-11-16, user request items 4-6)

- Removed result fields that were saved but never read: pressure, weedDensityPerM2, pressureBasis, spray-volume
  fields (TreatmentRecommendation and TypeRecommendation), detectionSummary, globalSafetyNote,
  densityAssessmentNote, regionScopeNote, vineAgeCaveat, multiTypeTreatmentNote, databaseVersion. Older saves still
  load (extra keys ignored); the old numbered-slot writer keeps empty slots so slot positions are unchanged.
  Also removed: CameraStatus.rearCamera + CheckState, LensProfile.displayLine, RecordingState.isRecording/isPaused,
  RowMetadata.gpsSetupStatusLine, SensorTiltInfo.typedDegrees, HerbicideMatrix.detectionSummary().
- Version catalog: OpenCV, LiteRT (litert, litert-gpu) and ktlint moved into gradle/libs.versions.toml; unused
  tensorflow-lite entry removed. No dependency is pinned in a build file any more.
- AGENTS.md and docs/START_HERE.md updated (LiteRT not ONNX, phone camera app not CameraX, Room storage, code map,
  reference sealing, simple user text). START_HERE keeps the original roadmap under a status note.
- Code style: android/.editorconfig + ktlint 1.8.0 (android_studio style) as root Gradle tasks ktlintCheck /
  ktlintFormat. Layout rules that would rewrite the project's compact style are off; indentation, import order,
  spacing and blank lines are enforced. ktlintFormat reformatted 152 files (indentation/imports/spacing only);
  ktlintCheck now passes. Line length: 140 is the editor guide, but the check is off until 231 older long lines are
  wrapped (do it as files are edited).
- Checks after all of this: desktop 297 run, same 11 known failures; node catalog 6/6; phone 46/46 (storage,
  settings, reference files); app opens with the user's saves, no errors.
- Still used only by tests (decide later whether to delete with their tests): formatPercent, recommendationOptions,
  describeVolumeMethod, recommendationBody, differencePercentagePoints, groupComparison, detectionRelevance,
  yuv420Pixels, matchedRuleIds.

## Standardisation still to do (agreed with the user 2026-11-16)

| # | Step | When |
|---|---|---|
| 1 | All user text in res/values/strings.xml (ResultWording, guidance, ingredient and model-detail copy, ~79 hard-coded screen texts), rewritten simple and short | Before the screen-by-screen look check |
| 2 | App state into a ViewModel (out of MainActivity) | Before the look check |
| 3 | One all-checks command + GitHub Actions on every push; fix the 11 stale tests | Final test pass |
| 7 | Split SetupScreens, VideoFrameAnalyzer, WeedTrackCounter, AppModels | After launch |
| 8 | Navigation Compose instead of custom tab/back handling | After launch |

## Phone-only build (2026-11-16)

- app/build.gradle.kts: ndk abiFilters arm64-v8a + armeabi-v7a. Debug APK 300 MB -> 192 MB (x86/x86_64 OpenCV and
  LiteRT libraries, about 107 MB, no longer packaged). Checked on the Samsung with import_20261113_142207.mp4:
  RuntimePipelineTest#captureOriginalPipeline (CPU) and #validateGpuAgainstOriginalPipeline (GPU matches CPU) pass,
  PaperFinderDeviceTest (OpenCV) passes. Their report files were removed afterwards.
- Storage clean-up done 2026-11-16 (user approved both groups): deleted Claude's test leftovers in internal files/
  and cache/ (~590 MB) and the detected videos no saved drive referenced (Aug 30-31 set, scan_20261011_170721,
  scan_20261013_233319; ~360 MB). Checked against viweed.db first; kept row_videos, the 5 referenced detected
  videos and their tracking files.
- Phone tests clean up after themselves (2026-11-17): runner ViWeedTestRunner (androidTest) adds TestOutputCleanup.
  Tests write screenshots/reports/clips through testOutput(name) into cache/test_outputs; after each run that folder,
  new scan_videos files made by the run and "*_test_*" settings files are deleted. `-e keepTestOutputs true` keeps
  them for review. Run with: am instrument -w -e class <classes>
  com.paperweed.weedscanner.test/com.paperweed.weedscanner.ViWeedTestRunner. Checked on the phone: SetupUnitsTest
  6/6, nothing left behind, saves unchanged.
- Background detection + ViewModel (2026-11-17; performance item A, standardisation item 2):
  AppViewModel holds screen state and all data changes (survives rotation/background); MainActivity keeps camera
  app, GPS and open/share. AnalysisRunner runs one detection at a time outside any screen; AnalysisService
  (foreground service, dataSync below Android 15, mediaProcessing from 15; partial wake lock) shows "Detecting
  weeds N%" with Stop, and a "Detection finished" notice when the app is not on screen. VideoFrameAnalyzer got
  onProgress/isStopped; a stopped or failed run removes its half-written video. Running screen shows percent, a
  short "you can lock the phone" line and Stop. Checked: build, ktlint, Android lint; desktop 297 tests / same 11
  known failures; phone BackgroundAnalysisTest (stop path only, nothing saved) passes; CameraCheckIsolationTest
  moved to the ViewModel. Release note: Play Console needs the foreground-service declaration (data sync / media
  processing, with a short video of the progress notification).
- Phone UI tests out of date (found 2026-11-17, fix at the test pass): 21 of 114 app tests fail on old layouts and
  the 2026-11-16 reference wording (ProductReferenceUiTest 9, RecommendationPresentationUiTest 5,
  ResultConditionsPolishTest 3, DetectionModeCopyTest 2, RowLengthSetupTest 2). Not caused by the ViewModel move:
  these tests draw screens directly. RecommendationPresentationUiTest wording checks updated for the new notes.
- Screen text in strings.xml (2026-11-17; standardisation item 1, agreed scope): 301 fixed texts from ui/*.kt
  (titles, buttons, labels, short notes) moved to res/values/strings.xml and read with stringResource. Every value
  checked to read back exactly as before; phone screen tests give the same 114 run / same 21 known failures. Left in
  code on purpose: sentences built from results (ResultWording, guidance copy, model-detail descriptions), text in
  click handlers/helpers outside screens, and IngredientReferenceCopy (reference wording). Keys are named
  <screen>_<first words>; new screen text goes in strings.xml.
- Training scripts checked end to end (2026-11-17), ready for the user's data:
  train_weed_segmentation.py ran 2 epochs on the colour-rule drafts (pipeline, colour-rule comparison and .tflite
  export all work; export matches PyTorch to 6e-6; same [1,256,256,3] -> [1,256,256,1] format as the app's
  MaskModel test model, MaskModelDeviceTest 2/2 on the phone). retrain_detector.py ran 1 epoch on a 10-frame
  stand-in for the original set; fixed: YOLO scoring files now go to <out>/scoring instead of android/runs/.
  When the labels arrive: run each script with the commands in its header, then compare report.json.
- All tests up to date + one check command (2026-11-17; standardisation item 3):
  Desktop 297/297 and phone app tests 114/114 pass. Tests were updated, not the app, after checking each against
  intended changes: volume now needs a measured height (no 16/13 cm assumed heights in new results), plain-wording
  changes ("picture edge"), two-page Detection setup, notes grouped under headings, ingredient rows that open on tap,
  blue-grey text on guidance pages (DESIGN.md). Two tests had wrong arithmetic/heights and were corrected (crop
  border 15% = 115 px; old split heights dicot 16 / monocot 13 cm). New: android/scripts/check-all.sh (style, lint,
  desktop tests, reference-file tests, build; --phone adds the phone app tests) and .github/workflows/checks.yml
  (same desktop checks on every push; first real run after the next push). ml/ phone tests (need videos) stay manual.
- Release paperwork drafted (2026-11-17), in android/docs/release/: PRIVACY_POLICY.md (needs a public URL and the
  contact email), STORE_LISTING.md (name, short/full description, graphics list), PLAY_CONSOLE_FORMS.md (Data safety:
  no data collected, as the app has no INTERNET permission; foreground-service declaration text + video steps;
  permissions; content rating; target audience 18+; 12-tester closed test). Facts checked against the merged manifest.
  Note: android:allowBackup=true with the template backup rules, so Android backup may copy viweed.db (with GPS) to
  the user's Google account; the policy says so. Decide before release whether to exclude the database.
- Test-only code cleaned up (2026-11-17, user approved): old-save writers (encodeLegacyRecordText,
  encodeLegacyVideos, encodeRecordJson, encodeVideosJson, NamedRecordFormat) moved to androidTest/data/OldSaveWriters.kt;
  deleted from the app with their tests: formatPercent, detectionRelevance, describeVolumeMethod,
  recommendationOptions (GuidanceScenarioExportTest keeps a private copy), Typography.recommendationBody. Kept and
  labelled: yuv420Pixels, the reference the colour tests compare decoding against. Checks: desktop 293/293 (4 tests
  of deleted code removed), phone app tests 114/114 via scripts/check-all.sh --phone.
- Bug from the strings.xml move found and fixed (2026-11-17): in ProductReferencesSection.isHarvestIntervalCheck the
  script took the code `) || startsWith(` between two template strings as text (resource product_references_startswith),
  so the harvest-interval check compared against a wrong string. Restored from the pre-move backup and the resource
  removed. Full re-check: every stringResource put back into the screen code reproduces the pre-move files exactly
  (only \u escapes and the approved deletions differ). check-all --phone: all pass.
- Junk removed (2026-11-17, user approved): unused template colours (colors.xml now gone), 7 unused drawables
  (fov_ground_row, ic_brain_thinking, ic_field_view, ic_flow_down, ic_phone_model, ic_row_details,
  notification_action_background) and notification_icon_background; the full logo moved out of the app to
  docs/release/graphics/viweed_logo_full.png (for the Play icon/feature graphic). "WS" badge (old Weed Scanner
  initials) in the Return-to-ViWeed notification replaced by the ViWeed icon (NotificationLayoutTest checks both
  layouts load). Also: 3 "..." -> "…", 2 needless Android-version checks removed. Lint now reports no unused
  resources; what remains are library-version and style hints (UseKtx, GradleDependency, IconLocation) and two
  intentional modifier designs. All in git history if needed.
- File splits + page memory (2026-11-17, standardisation items 7 and 8, done before launch at the user's request):
  SetupScreens.kt split into SetupScreens (pages), CameraCheck, TiltFields, SetupFields, SetupGuide; AppModels.kt into
  AppModels (RowMetadata, saved video/analysis), AnalysisModels, CameraModels, Formatting. Code moved only (every
  line checked). VideoFrameAnalyzer and WeedTrackCounter are split after the field-day changes, still before launch.
  Navigation Compose dropped (user agreed): its history-based Back would change today's parent-page Back and
  need rewiring of every page. Instead: page, selections and opened result are saveable (rememberSaveable + ids),
  so ViWeed reopens on the same page after Android closes it; tapping "Detection finished" opens that result
  (ResultNavigationRequest, MainActivity.ExtraOpenAnalysisId). PageRestoreTest 3/3; all checks: desktop 293,
  phone app 118 pass. The real notification tap still to be seen on the phone.
- Labelling help (2026-11-17): tools/model/draft_outlines_sam.py wrote SAM 2.1 (box-guided) starting outlines for all
  377 crops to crops_20261112/drafts_sam/ (6 empty) with review_drafts_sam.jpg; weights in data/models/sam2.1_b.pt.
  Much closer than the colour rule (whole grass blades and pale leaves); known faults: fills soil gaps inside dense
  clumps, can include the drip pipe where it crosses a plant, and a few include neighbouring leaves. drafts/ and
  labels/ untouched. Field sheet: android/docs/field/FIELD_SHEET.html (paper test, tilt check, field day with
  numbered sticks), printable.
- Older-Android check (2026-11-18): emulators viweed_api26 (Android 8.0, the minimum), viweed_api29 (10) and
  viweed_api34 (14), Google APIs arm64, in ~/.android/avd. Phone app tests per version: 8 = 117/118, 10 = 116/118,
  14 = 115/116; the camera check fails on every emulator (fake camera, no lens size: "Auto check unavailable").
  Fixed from what they found:
  1. Crash: the 6 setup/guide pictures were in drawable/ (read as low-density art) and up to 4000 px, so Android
     enlarged them about 7.5x in memory (363 MB for fov_wide_row) and refused to draw them on Android 8. Moved to
     drawable-nodpi/ and shrunk to at most 1800 px (originals in git, first commit). Pictures 43 MB -> 19 MB.
  2. Out of memory: the 38 MB CPU model was copied into app memory (peak about 76 MB; Android 8 allowed 48 MB).
     InferenceBackend now memory-maps it from the APK (stored uncompressed), so no copy. Same bytes, same results.
  3. Live "Phone tilt now" redrew the page on every sensor event (about 60 a second); now only when the shown whole
     degree changes. This kept the screen permanently busy on Android 8 (two tests timed out) and wasted battery.
  4. Marked-video encoder failure showed "Analysis failed: unknown error"; DetectionVideoWriter now reports "this
     phone could not make the marked video" and the runner logs the error. Seen only with Android 10's software
     encoder on the emulator (rejects the drawn frames); real phones use their hardware encoder.
  Emulator-only, not app faults: Android 14 emulator on Apple M4 reports SVE2, which the M4 cannot run outside
  streaming mode, so OpenCV 4.12 (KleidiCV) crashes with SIGILL (cnth); skip BackgroundAnalysisTest and
  ResponsiveVideoPlayerTest there. Tests needing a row video get demo_row.mp4 (25 s, metadata removed) pushed as
  row_videos/import_20261113_152724.mp4 and import_20260831_231130.mp4. Test-only: dialog screenshots skipped
  below Android 9 (test tool limit). BackgroundAnalysisTest now stops at once with the app's message if detection
  ends early. Run on an emulator with ANDROID_SERIAL=emulator-5554 so nothing installs on the phone.
  Real phone afterwards: check-all --phone 118/118, ml.RuntimePipelineTest 6/6 (CPU fallback uses the mapped model;
  GPU matches the original pipeline). check-all now holds portrait during phone tests and restores the rotation
  setting (a phone lying sideways turned the app to landscape and 9 layout tests failed).
- Play graphics (2026-11-18): 8 screenshots (1080 x 1920, Play allows at most 2:1) in docs/release/graphics/screenshots
  and feature_graphic_draft.png, from a real run on emulator viweed_shots (Android 8, Pixel 1080 x 1920) with a
  metadata-free clip of Weed_VDO_5/20250801_085149.mp4: 115 dicots, 16.64 ft2, cover 11.1%. Found on the way: four
  strings.xml entries lost their edge space (Android trims unquoted spaces), so "counted,not", "size,so" and
  "GPS:  Not captured"; now quoted, and ScreenTextResourcesTest stops it happening again. Note: the setup on the
  Setup tab is kept only while the app runs (not saved between starts); each video keeps its own copy.
- R8 (2026-11-18): release build now shrinks code (app/proguard-rules.pro keeps LiteRT, TensorFlow Lite, OpenCV and
  com.paperweed.inference whole, since native code calls them by name; line numbers kept for crash reports).
  App code 37 MB (debug) -> 3.8 MB. Checked on the screenshot emulator with the release build signed with the debug
  key: detection (Quick, 89 weeds), saving, results and detailed herbicide guidance all work, no crash. Keep the
  mapping file app/build/outputs/mapping/release/mapping.txt for each Play upload (Play Console takes it).
  Baseline profile: the release app already carries the library profiles (Compose etc., assets/dexopt/baseline.prof)
  and profileinstaller. A profile for ViWeed's own screens needs a generator module and a device run; small gain
  (detection speed is native code and unaffected), so not added. APK size left: the model is in twice (CPU 38 MB +
  GPU 38 MB, same weights); Play's app bundle sends only one chip type's native libraries.
- Planned after the field day (user agreed 2026-11-18): ship one model file. Keep the GPU-compatible copy
  (weed_yolo26s_960_gpu.tflite) and run it on the CPU when a phone's GPU cannot, with the same NHWC reordering and
  raw-head decoding as the GPU path; drop weed_yolo26s_960.tflite from the app (-38 MB). Prove parity with the
  existing pipeline checks (same frames, counts, boxes, area) on the phone with GPU off and on the Android 8 emulator.
  The original export stays reproducible from shared/model/weed_yolo26s_960.pt.
