# Preliminary Decision Wording

## Current Production Revision

The user subsequently rejected What this suggests and approved an optional
personal weed-cover target. PERSONAL_COVER_TARGET.md documents the current
Preliminary interpretation: above/at/below the grower's saved monitoring
target, not a universal treatment threshold. The prior age-based takeaway
function remains as legacy code with regression coverage but is no longer
called by the production preliminary UI. The historical specification and
verification below describe the previous revision. Blue guidance/safety
grouping remains in effect.

Updated 2026-10-22, following the user's choice of treatment-versus-monitoring
support instead of an extra count-density interpretation.

## What Is Implemented

These are conditional inspection prompts, not a validated automatic decision
to spray, withhold treatment or wait a fixed number of days. No herbicide,
application rate, carrier quantity or severity threshold is selected here.
The selected analysis supplies the weed evidence and its own saved vineyard
answers. Latest setup-page values or another analysis's answers are not used.

| Available evidence | Main suggestion |
| --- | --- |
| Inconsistent counts, stale saved category or contradictory area | No management takeaway; use the detection/measurement recovery message |
| No counted weeds, without contradictory positive area/volume | Verify video and current field conditions; continue monitoring only if the field check agrees |
| Detected weeds, no known/supported saved vine age | Ask for vineyard conditions before choosing treatment or monitoring |
| Detected weeds, first through third year | Inspect competition near trunks before deciding to wait; low average cover does not establish that waiting is appropriate |
| Detected weeds, mixed vine ages | Inspect younger replacement vines separately rather than relying on the pass average |
| Detected weeds, fourth year or older | Check current competition, seed formation and operational interference; review control if present, otherwise check species/stage before choosing monitoring |

The age grouping is a conservative review prompt, not proof of establishment,
stress, weed location, seed formation or product eligibility. Those conditions
are not measured by the detector. Unknown answers and unsupported guidance
versions do not default to established vines. Existing detailed guidance still
checks growth stage, harvest, location and label references separately.

A second short point retains the valid group-coverage or count/area mismatch
check. Count density has been removed from What this suggests. The four primary
results, cover and comparison remain unchanged. Volume is still not measured
height, biomass or spray liquid and cannot choose the management branch.

## Evidence And Limits

Reviewed 2026-10-22:

- UC IPM, Grape: Integrated Weed Management:
  https://ipm.ucanr.edu/agriculture/grape/integrated-weed-management/
- Pacific Northwest Pest Management Handbooks, Weed and Vegetation Management:
  https://pnwhandbooks.org/weed/horticultural/orchards-vineyards/vineyard-grape/weed-vegetation-management

The sources support attention to establishment, site conditions, species and
management interference. The app's conditional wording is an interpretation
of those principles, not a source-published cover-based decision algorithm.
The reviewed material does not validate the proposed universal 10% trigger.
No automatic treatment-versus-monitoring threshold is claimed. Measured weed
height, distribution, competition, species/stage and local action thresholds
remain separate research/validation needs. No blanket one-week recheck is set.

Sources and a plain explanation of decision inputs are available under
Reasoning and safety disclaimer > Sources and regional scope.

## Safety Layout

Reasoning and safety disclaimer uses the existing high-contrast amber warning
color, not the green action color. Production weed-specific precautions are
one collapsed row inside the blue Basic control guidance section after saved
conditions, not a third standalone card. Expanding preserves the original,
deduplicated safety text. Font sizes and 48 dp controls are retained.

## Verification Scope

Focused tests cover all vine-age options, missing/unknown/versioned answers,
zero/contradictory/invalid results, failed camera scale, no artificial 10% boundary,
volume independence and unchanged result data. Phone tests cover save/cancel,
age changes on the same result, cross-record gating, amber disclaimer text,
one embedded precaution section and retained expanded safety text.

Final verification (2026-10-22): build/lint and all 275 JVM tests pass. All 16
native presentation tests pass at 320 dp / 1.5 font scale and 414 dp / normal
text (32 final executions). Initial screenshots were inspected together; one
copy-shortening correction and a confirmation round followed. Confirmed the
amber safety action, expanded precaution contents and shorter conditional
wording without clipping. Layout/type detectors report no findings; no new
suppression was added. Evidence and logs are in work/wording_library_20261022/
(*_amber_safety_action.png, *_embedded_precaution_text.png,
*_established_monitoring_checks.png and viweed_safety_decisions_*).
Updated app installed on Samsung SM-S928U1. Video and analysis history hashes
are unchanged. Test-only APK removed and normal app reopened after verification.
