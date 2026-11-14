# Agreed ViWeed development plan

Persistent project-folder memory of the user's discussion on 2026-10-14. Read
this and PROJECT_FOLLOW_UPS.md when continuing. This is not a promise of automatic
memory outside this project, and the plan must not be described as implemented.

## Priority 1: weed height and volume

The user changed the proposed order: work on volume BEFORE second-stage results,
so validated measurements can be used there. User asked to prepare code before
collecting ruler measurements. They will supply a short video, identified weeds,
ruler heights and preferably reference photos; we will prepare annotations.

An individual detection box does not establish physical plant height. Test
calibrated top/base geometry and explicitly unverified box-edge approximations.
Combine observations of the same track, never add it again for every frame.
Do not present a plausible mathematical output as validated plant height.

Current production volume is area times fixed class assumptions, NOT 3D volume.
Dicot/class 0 uses 16 cm, monocot/class 1 uses 13 cm, other classes 14 cm. Keep
the distinction from camera mounting height, green-cover area, canopy envelope,
biomass, spray-water volume and chemical dose. Area also needs physical checks;
height estimation does not cure green-grape contamination or perspective bias.

Prototype code/tests and field-data protocol:
HEIGHT_VOLUME_PROTOTYPE_20261014.md. Experimental code stays out of the phone's
normal pipeline until field testing supports activation. If unreliable, use
unavailable/explicit uncertainty, not silent guessed heights. Optional user-entered
representative weed heights remain a fallback proposal, not an agreed mandatory
measurement of every weed by every grower. Ruler measurements are for development
validation first. Do not add segmentation/ARCore automatically as part of this task.

2026-10-17 addition: user approved trying the Depth Anything project. A separate
computer-side official V2 Small metric-depth runner is now prepared and tested
on three original frames, with raw outputs and pinned provenance. See
DEPTH_ANYTHING_EXPERIMENT_20261017.md. Its 5-6 m predicted scene medians are not
validated measurements or weed heights. No depth inference was added to Android,
and the existing experimental height path and production volume remain unchanged.
Use controlled physical references to evaluate scale/ground-plane reconstruction
before connecting depth to weed height or volume.

2026-10-19 reference plan: user will check the existing irrigation pipe's height
above local ground. Preserve it as unknown until they supply a measured or
explicitly estimated value. AREA_CALIBRATION_REFERENCE_PLAN_20261019.md records
the matching source video, reference options and implementation status. A known
ground-plane rectangle and a vertical ruler address different area/height
validation needs; a guessed pipe height is not physical ground truth. No
pipe-based calibration or automatic depth-to-volume feature is implemented.

## Priority 2: second-stage detailed results

2026-10-19 safeguards now disable unverified cover treatment tiers and fixed
spray-liquid planning, guard historical display without rewriting history, label
ingredients as unverified references and flag inconsistent area. A higher cutoff
was suggested but not invented. See PRELIMINARY_GUIDANCE_SAFEGUARDS_20261019.md.
Verified regional product/formulation matching remains pending; this is not an
eligibility engine or a substitute for physical area validation.

2026-10-19 first step implemented while physical measurements are pending:
three questions (vine age, current vine growth stage, harvest expected this
season), saved independently with each analysis, plus conservative contextual
precautions. See SECOND_STAGE_QUESTIONS_20261019.md. This does not implement
conditional extra questions, region/label-based product/rate selection, AI or
cloud processing. Uncertain area/height remain outside treatment decisions.

2026-10-19 clarified usability constraint: ask only for information that changes
the answer, not a rigid maximum of three questions. The latest addition is
vineyard country/state alongside vine age, current growth stage and harvest
expected this season. Country/state identifies the vineyard, not the phone's
current GPS location; it is not physical treatment area. Optional country/state
fields are implemented with backward-compatible local saving/editing; current
precautions remain general, not region-matched. Reuse saved
recording/detection metadata and answers; allow Not sure. Do not automatically
add a Refine options questionnaire, method-choice menu or basic nonchemical
education. Tailor the specificity of guidance to the available information,
instead of demanding every potentially useful field. Preliminary results remain
available without completing this optional follow-up.

Ask further questions only when needed for the requested conclusion: confirmed
weed species for product-specific advice, actual treatment area for spray-liquid
planning. Do not request all possible inputs up front. Briefly explain why an
input matters. Country/state alone does not validate local product eligibility.

These context answers do not establish product/rate suitability. Missing
safety-critical facts must limit the answer, not be guessed or bypassed by a
disclaimer. Any future product-specific workflow needs separately agreed scope
and verified requirements. Monocot/dicot is not species identification.

Keep database/rule-based results distinct from AI-generated responses. Retrieve
and review current product-label/registration evidence before any product/rate
feature. LLM prose or a disclaimer alone is not chemical validation. Invalid
area/height must remain unavailable and not silently become zero or a treatment
trigger. Volume is not, by itself, a basis for chemical dosage.

## Priority 3: Ask your AI inside ViWeed

User's firm requirements:

- User selects an AI provider and supplies THEIR OWN supported account access.
  ViWeed does not provide a shared LLM account/key or pay their LLM usage.
- AI answer should return to and be saved inside ViWeed, with the corresponding
  analysis, provider/model/source and uncertainty information.
- Choosing a provider does not mean connected. Enable Generate only after an
  actual supported connection is authorized and verified. Clear not-connected,
  revoked/expired, quota/billing, network and failure states are needed.
- Do not collect account passwords, scrape consumer chat apps, reuse Codex's
  credentials or imply that every ChatGPT/Claude/Gemini subscription enables API
  access. Implement/test only providers with an officially supported connection.

Investigate official user-authorized sign-in where eligible; otherwise evaluate
user-owned API credentials with separate provider billing and a secure credential
architecture. Normal API keys must not be bundled into the APK or logs. Account
sign-in and model-inference authorization are separate capabilities. Any backend
still has hosting/security costs even when the user pays LLM charges.

OpenAI's current docs describe an optional ChatGPT-plan usage flow for eligible
open-source/locally hosted apps. ViWeed's eligibility and Android callback/token
support are NOT established. Do not claim that flow is unavailable universally,
or promise it will work here. Verify current terms/eligibility per provider at
implementation time. No provider/account/API connection is implemented yet.

Prepare a provider-neutral, versioned standard request using saved counts,
area/volume methods and limitations, missing-data reasons, relevant grower inputs
and reviewed reference excerpts. Request organized interpretation, options,
missing information, uncertainty, safety checks and attributable sources.
Do not send the full video/exact GPS by default. User previews and consents to
shared information. Validate responses; structured formatting is not factual
validation. Save external AI guidance separately from deterministic results.

Share/Copy prompt into the user's existing AI app remains an optional fallback.
It cannot guarantee automatic answer return or compliance with the requested
format. The user prefers an in-ViWeed answer, not a mandatory manual handoff.

References, checked during discussion (not permanent availability guarantees):

- https://developers.openai.com/siwc/token-sharing-open-source
- https://developers.openai.com/siwc/token-sharing-open-source/preview-limitations
- https://developers.openai.com/api/reference/overview
- https://help.openai.com/en/articles/9039756-managing-billing-for-chatgpt-and-the-api-platform
- https://developers.openai.com/api/docs/guides/structured-outputs

## Priority 4: optional GPU/Colab route

Keep on-phone/offline processing available. User proposed OUR notebook/code run
in EACH USER'S OWN Google Colab account, accessible through a phone browser.
This is separate from the AI recommendation provider/account.

Proposed first workflow: export original video plus actual recording metadata,
open prepared notebook, user authorizes Google/starts an available GPU runtime,
runs detection/counting/area processing, downloads a versioned result package,
then imports it into the matching ViWeed video/analysis. Preserve video identity,
calibration provenance, model/counting versions and units. Reject mismatched
packages. This export/notebook/import pipeline is not implemented yet.

Do not represent free Colab as a reliable always-on backend, promise a GPU or
automatic execution/return, bypass the interactive notebook UI, use proxies or
share one developer session among growers. Colab availability/runtime limits
and terms must be checked when implementing. Dedicated paid GPU hosting would
be a different option requiring explicit cost/ownership approval.

Benchmark total upload + queue/start + inference/tracking/area/export + download,
not just model inference. Check results as well as speed. More GPU capacity
does not automatically fix tracking errors or missing calibration. Add user
consent, storage/retention/deletion controls; do not make private field videos
public to connect services.

Reference: https://research.google.com/colaboratory/faq.html

## Preserve existing work

Do not change YOLO26s-960 confidence 0.10, current Fast/Standard/High 3/5/8-fps
schedules, GPU defaults, accepted v19 tracking, calibration guards, unit storage,
chemical database or user history as a side effect. Preserve research evidence
and distinguish regression tests, synthetic math tests and field validation.
Record future experiments in PROCESSING_IMPROVEMENT_HISTORY.md as appropriate.
