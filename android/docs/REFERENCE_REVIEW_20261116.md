# Reference data check by Claude (2026-11-16)

Files: `shared/reference-data/herbicide_rules.json` (version 21) and `guidance_summaries.json`.
Checked by Claude against the cited sources; not a review by a person. No file was changed by this check.
Label texts: the 18 EPA PDFs linked in the matrix, downloaded 2026-11-16 and read with pypdf (page numbers are PDF pages).

## 1. Ingredient rows (activeIngredientMatrix): 18 of 18 match their labels

Checked claim by claim (intervals, applications per year, vine age, regions, soils, timing, brand, group):

| Ingredient | Label checked (PDF page) | Result |
|---|---|---|
| fluazifop-P-butyl | Fusilade DX, small-vine section p50: 14 days, max 3/yr, broadcast/directed/band/spot; Nassau/Suffolk p3; no sedges p11 | match |
| sethoxydim | Poast grape p24: ground only, no aerial; no grazing; pomace/raisin-waste exception | match |
| clethodim | Select Max (59639-132) nonbearing section p74: 14-day interval, 4/yr, not for rootstock, no fruit for 1 year, direct at base | match |
| carfentrazone-ethyl | 279-3242 small-vine row p40: 14 days apart, season limit includes preplant; no seedling/new transplants p41; sucker use p40 | match (label prints "Aim EW"; EPA register lists SHARK EW as alternate brand) |
| 2,4-D | Weedar 64 grape p12: CA/OR/WA only, established 3 years, after shatter or dormant, hooded boom, 1 application per crop cycle | match |
| oxyfluorfen | Goal 2XL p68-70: Feb 15 / Feb 1 Coachella, 3 ft trellis or grow tubes, non-dormant California only, raisin/wine only, from completion of bloom | match (group 14 not printed on this 2021 label) |
| glyphosate | 524-659 p47: avoid green bark, canes, vines | match |
| glufosinate | Liberty 280 SL p5: callused mature bark or wraps; p26: no aerial on perennial fruit, no irrigation-system application; grape listed p7 | match |
| paraquat | Gramoxone 3LB grape 8.17 p61: REI 48 h, no grazing/feeding cover crops, PHI "harvest at normal crop maturity"; restricted use p3 | match |
| oryzalin | Surflan A.S. p8: not over 5% organic matter; p11: no emerged/rhizome control; no PHI on label | match (group 3 not printed on this 2014 label) |
| pendimethalin | Prowl H2O grape p21: 30-day interval, settled soil no cracks, not over leaves/buds/fruit, not by air | match |
| isoxaben | Trellis SC: band each side of vine rows p4; no irrigation systems, not by air, nurseries excluded p11; nonbearing 1 year p19 | match |
| flumioxazin | 59639-99 grape precautions p67: under 2 years 3 ft trellis or nonporous wrap; trellised/staked/free standing; own-rooted 8 in; no mowing bud break to final harvest; table grapes harvest-to-budbreak; juice/raisin/wine shielded | match (PDF is printed as Valor; EPA register lists CHATEAU HERBICIDE SW as alternate brand) |
| indaziflam | Alion (264-1106) p7: 3 years after transplanting, 6 in soil over main roots; p18: not FL/GA, not sand, not 20%+ gravel | match |
| simazine | Princep 4L p23-24: after harvest to early spring, 1/calendar year, 36 months established, avoid sand/sandy loam/loamy sand; handguns spot only p10 | match |
| rimsulfuron | Matrix SG p12: established at least one full growing season; pomegranate supplement present | match |
| napropamide | Devrinol 50-DF grape p21: 70 days before harvest, 1 application/yr, weed-free soil | match |
| flazasulfuron | ISK grape p16-17: 3rd year planted vines, sleeve for third-year vines, no exposed roots, no stony soils, <4 in / before tillering, 2/yr, 90-day retreatment | match |

Group numbers: 16 printed on the labels and match; oxyfluorfen (14) and oryzalin (3) are standard WSSA groups not printed on the cited labels.
CDMS recheck (2026-11-16, PDFs linked in CDMS_LABEL_COMPARISON_20261020.md): the marketed Liberty 280 SL specimen (ldG9N006) has no grape mention; the marketed Weedar 64 specimen (ld08K005) mentions grapes only as drift-sensitive crops, with no vineyard directions; the marketed Roundup PowerMAX 3 specimen (ld0RF012) includes grape. The "Pending CA,NY" note is a CDMS search-list attribute (interactive page) and could not be rechecked.

Wording suggestions (no meaning change): flumioxazin "which lists Chateau SW" -> "EPA's product register lists Chateau Herbicide SW as an alternate brand of 59639-99"; carfentrazone could add that the label is printed as Aim EW.

## 2. Category rules: consistent

Candidate ingredients per rule match the matrix categories (grass: fluazifop, sethoxydim, clethodim; broadleaf: carfentrazone, oxyfluorfen; mixed: glyphosate, glufosinate, paraquat; prevention: the 9 residual ingredients). "Detections are accepted from 10% model confidence" matches the code (VideoFrameAnalyzer ConfidenceThreshold = 0.10).

## 3. Findings that need a decision

| # | Item | Problem |
|---|---|---|
| A | Cover tiers 0.5% / 1.5% (coverageThresholds) | No traceable source; the file itself says "the specific primary source for this range could not be verified". The app uses it to label rows below / within / above "the usual treatment range". |
| B | vineAgeCaveat: 80% dry mass, 28% node counts | The file says these "could not be traced to primary papers". |
| C | Carrier volume 60 gal/acre | Source (UC IPM, "Weed management in organic vineyards") says "good coverage (60 or more gallons per acre spray volume) is essential" for organic contact herbicides. The app's basis text drops "organic" and the app applies it to every category. |
| D | Tank-mix antagonism (dicamba, imazapic, bentazon, 2,4-DB with clethodim); paraquat banned in the EU | Plausible but no source links in the file (every shown fact needs a link). |
| E | Above-range tier text: "Treatment is likely warranted here" | Stronger than an unverified range supports. Its short summary is already more cautious. |

## 4. Guidance summaries: 39 of 39 match

All 39 source texts still exist in the current data. Every summary was compared with its source text: no new numbers, no new facts; changes are plain-language rewording. Three cover-tier summaries (coverBelow, coverWithin, coverAbove) are more cautious than their source text (they say the range is not a validated trigger).

## 5. What growers actually see (found 2026-11-16)

Every new result passes through `guidance/PreliminaryGuidancePolicy.kt` (`asReferenceGuidance`), which already drops the
cover tiers (thresholds = null, shown as "Not classified"), the carrier volume, the tank-mix note and the vine-age
figures, replacing them with neutral sentences. Screens build their own wording (ResultWording) and do not render the
stored notes; `recommendationOptions` in ui/RecommendationPresentation.kt is not called. So findings A, B, C and E are
dormant text in herbicide_rules.json: not shown in the app today, including for the two pre-policy drives saved on the
phone (1792007813177, 1792045015240) that still store "Above the usual treatment range". The regionScopeNote (with the
paraquat sentence, finding D) is also stored but not rendered. About 10 guidance-summary entries (cover tiers,
vine-age, tank-mix, carrier, density, safety, region notes) summarise these dormant texts.

## 6. Sources found and wording (approved by the user 2026-11-16, option 1: correct with sources; applied as version 22)

Sources (checked 2026-11-16):
- Tian, L., Reid, J.F., Hummel, J.W. (1999). Development of a precision sprayer for site-specific weed management. Transactions of the ASAE 42(4):893-900. doi:10.13031/2013.13269. Abstract: corn and soybean; "using 0.5% weed coverage as the control zone threshold, herbicide savings of 48% could be realized." The 1.5% figure appears only in a partial copy and is not confirmed.
- Alcorta, M., Fidelibus, M.W., Steenwerth, K.L., Shrestha, A. (2011). Competitive effects of glyphosate-resistant and glyphosate-susceptible horseweed on young grapevines. Weed Science 59(4):489-494. doi:10.1614/WS-D-10-00186.1. Glasshouse pots, 'Syrah'; vines with horseweed had about 20% less dry mass.
- Burke, I.C., et al. (2004). Annual grass control in peanut with clethodim and imazapic. Weed Technology 18(1):88-92. doi:10.1614/WT-03-026R. Clethodim + imazapic reduced control of fall panicum, goosegrass, large crabgrass; bentazon + 2,4-DB substantially reduced clethodim's grass control.
- Underwood, M.G., et al. (2016). Weed Technology 30:639-647. doi:10.1614/WT-D-16-00016.1. Dicamba added to clethodim reduced volunteer glyphosate-resistant corn control by 11-12% in soybean; Harre et al. (2020, Weed Technology 34:394-401) found no such reduction, so dicamba evidence is mixed.
- EU General Court, Case T-229/04 Sweden v Commission, 11 July 2007 (ECLI:EU:T:2007:217): annulled the EU approval of paraquat; paraquat is not approved under Regulation (EC) 1107/2009.
- UC IPM, Weed management in organic vineyards (https://ipm.ucanr.edu/agriculture/grape/weed-management-in-organic-vineyards/): organic contact herbicides, "good coverage (60 or more gallons per acre spray volume) is essential."

Proposed changes to herbicide_rules.json (version 22):
- A coverageThresholds.referenceRange -> "A precision-sprayer study in corn and soybean (Tian, Reid and Hummel 1999, doi:10.13031/2013.13269) used 0.5% weed cover as its spray/no-spray cutoff, which saved 48% of herbicide. It is not a vineyard value or a level at which treatment is needed. The 1.5% upper value could not be confirmed from an accessible copy of the source." validationStatus -> "Not used by the app: estimated cover is shown without a tier (PreliminaryGuidancePolicy)."
- B vineAgeCaveat -> "This range was not derived from vineyard data. In a glasshouse pot study, young 'Syrah' vines grown with horseweed had about 20% less dry mass than vines grown alone (Alcorta et al. 2011, doi:10.1614/WS-D-10-00186.1), so weeds can slow young vines before any cover cutoff is reached." (removes the untraced 80% and 28% figures and the "0 to 5 years" scope statement)
- C carrierVolumeGuidance.basis -> "UC IPM's guide to organic vineyards says organic contact herbicides need good coverage, 60 or more gallons per acre of spray volume." applicability gains "Not used by the app: no carrier volume is shown."
- D multiTypeTreatmentNote research sentence -> "Peanut research found that imazapic, and bentazon plus 2,4-DB, reduced grass control when tank-mixed with clethodim (Burke et al. 2004, doi:10.1614/WT-03-026R); for dicamba in soybean the findings are mixed (Underwood et al. 2016; Harre et al. 2020)." (drops the unsupported "cotton"). regionScopeNote paraquat sentence -> "for example, paraquat is not approved in the European Union (EU General Court, Case T-229/04, 2007) even though it is registered for use in the United States." (drops the uncited "many other countries").
- E tierExplanations.above_threshold -> "Ground cover is above the 0.5% sprayer cutoff from row-crop research. This is not a validated treatment trigger for vineyards; check the field, label, safety and legal requirements before deciding." within_threshold / below_threshold reworded the same way around the single 0.5% value.
- Matching guidance-summary entries are updated to the new texts, then both files get schemaVersion, reviewedOn, reviewAfter and a fingerprint, marked "checked by Claude against the cited sources".

## 7. Applied (2026-11-16)

- herbicide_rules.json version 22: the A-E texts rewritten in short plain sentences (user rule: simple, concise), six sources
  added under "sources" with sourceIds / noteSourceIds links, brand wording for carfentrazone and flumioxazin clarified.
  Numbers (0.5 / 1.5) and tier ids unchanged; tier labels now name the numbers ("Below 0.5% cover" etc.).
- guidance_summaries.json: the 7 entries for the changed texts updated (sourceDatabaseVersion 22).
- Both files: schemaVersion 1, reviewedOn 2026-11-16, reviewAfter 2027-02-14, reviewedBy "Claude (AI assistant), checked
  against the cited sources; not a review by a person", reviewedFileSha256 sealed by scripts/seal-checked-reference-files.mjs.
  The app refuses either file if edited after sealing (reference/ReviewFingerprint.kt, shared by all four files).
- Checks: node catalog tests 6/6 (cover guard now checks numbers and tier ids, not the old v18 sentences); phone 24/24
  (CheckedReferenceFilesTest, ProductReferenceStoreTest, VineyardScenarioStoreTest, PreliminaryGuidanceStoreTest);
  desktop 297 run, same 11 known failures.
- recommendationOptions was kept: unit tests and GuidanceScenarioExportTest still use it.
