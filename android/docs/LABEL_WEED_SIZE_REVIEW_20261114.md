# Weed-size limits on the reviewed labels: proposed rules (for sign-off)

Date: 2026-11-14. Status: **approved by the user and added the same day** (all six rules; catalog version US-grape-reference-2026-11-14.1, fingerprints resealed). The warnings show on each card under "Weed size"; grass-only and broadleaf-only products use the heights of that weed type only. Not yet seen on the phone screen.

## Why

The app measures weed height from the video (experimental). Today only 2 of 18 products use it
(glufosinate / Liberty 280 SL and flazasulfuron). This review reads the same EPA label PDFs the catalog already
links, for the 9 other products that control weeds already growing, and lists what each says about weed size.
The 7 prevention-only products (Alion, Surflan, Prowl H2O, Trellis SC, Chateau SW, Princep 4L, Devrinol) are applied
before weeds emerge, so they need no weed-height rule.

How to check: open each label link, go to the PDF page given, and compare the quoted words.

## Proposed new rules

All are "Check" rules: they add a visible warning on the product card and never hide a product. The height comes from
the video (experimental) unless the grower answered the height question.

| # | Product (ingredient) | Applies when measured height class is | Proposed warning text | Label words and place |
|---|---|---|---|---|
| 1 | Fusilade DX (fluazifop-P-butyl) | Over 6 in | "The label says not to treat grasses past their listed growth stage. Most annual grasses are listed at 2 to 6 in; some at 1 to 4 in." | "DO NOT apply to grasses which have tillered, formed seed heads, or exceeded listed growth stages." PDF page 19 (section 5.1). Height table 7.1, PDF page 23 (for example large crabgrass 1-2 in, barnyardgrass 2-3 in, green foxtail 2-4 in, downy brome 2-6 in, wild oats 2-6 in). |
| 2 | Poast (sethoxydim) | Over 6 in | "The label says it may not work on grasses taller than its listed maximum heights: 4 in for crabgrass, goosegrass, wild oats and volunteer cereals, 8 in for most other annual grasses (West region)." | "Poast may not be effective on grass weeds that have grown taller than the maximum heights listed." PDF page 11. Table 5, Region 1 (West), PDF pages 13-14. |
| 3 | Select Max (clethodim) | Over 6 in | "The label says to treat only at its listed grass heights: 2 to 6 in for most annual grasses, up to 8 in for some." | "Apply only to actively growing grasses at specified weed heights." PDF page 42, with the height table on PDF pages 42-43 (for example downy brome 2-6 in, Italian ryegrass 2-6 in, wild oats 2-6 in, green foxtail 2-8 in). |
| 4 | Shark EW (carfentrazone-ethyl) | 3 to 6 in, Over 6 in | "The label covers listed weeds up to 4 in tall (rosettes under 3 in across). Some weeds here may be taller." | "will provide control of the listed weeds up to four (4) inches in height, or as specified" PDF page 16; "make application to actively growing weeds up to 4 inches tall and rosettes less than 3 inches across" PDF page 22. |
| 5 | Gramoxone 3LB (paraquat) | Over 6 in | "The label says it works best on weeds under 6 in tall; larger weeds may be harder to control." | "For most effective control, apply to weeds less than six inches tall." PDF page 17. "Weeds 1-6 inches in height are the easiest to control. Larger weeds may be more difficult to control." PDF page 27. |
| 6 | Matrix SG (rimsulfuron) | 3 to 6 in, Over 6 in | "The label lists control of emerged weeds at 1 to 2 in. Some weeds here may be taller." | "POSTEMERGENCE WEED CONTROL GRASSES (1-2 inches) ... BROADLEAVES (1-2 inches)" PDF page 24 (grape and tree-crop weed list); "For best results, make postemergence applications to young, actively growing weeds" PDF page 23. |

## Reviewed, no height rule proposed

| Product | What the label says | Why no rule |
|---|---|---|
| Roundup PowerMAX 3 (glyphosate) | "Use a higher application rate within a given range when weeds are stressed, growing in dense populations or greater than 12 inches tall." PDF page 47 (section 10.0). | No maximum height. The app's height groups stop at "over 6 in", which is not the label's 12 in. Could be added later if a 12 in group is added. |
| Goal 2XL (oxyfluorfen) | Limits are by leaf stage: lower rate up to the 4-leaf stage, higher rates up to the 6-leaf stage; "Applications to weeds beyond the 6-leaf stage may result in partial control." PDF page 68. | The app measures height, not leaf number. The card already says to check seedling size. |
| Weedar 64 (2,4-D) | "Apply when weeds are in the bud to early bloom stage and growing vigorously." PDF page 12 (Grape vineyards). | A growth stage, not a height. |

## Limits of these rules (please read before approving)

1. The app does not identify weed species. Labels 1 to 3 set a different height for each grass, so the warning can
   only say "past the usual range", not "past the limit for your grass".
2. Rules 1 to 3 are grass products, but the app's height group today mixes grass and broadleaf weeds. Proposed code
   change with these rules: grass-only products use the heights of grass weeds only, broadleaf-only products the
   heights of broadleaf weeds only.
3. Measured heights are experimental until the ruler field day. Every warning keeps the "measured from the video
   (experimental)" sentence.
4. Rules 4 and 6 use the app's "3 to 6 in" group for a 4 in and a 2 in limit, the same compromise as the existing
   flazasulfuron rule.

## If approved

1. Add the six rules to `product_references.json` (scenarioRules of each product's use).
2. Recompute the review fingerprints with the catalog script, so the catalog loads.
3. Add the per-weed-type height groups (limit 2 above).
4. Check one result on the phone with a grass product and a tall measured height.

## Label files read

EPA PDFs, downloaded 2026-11-14 from the catalog's own links (text extracted with pypdf; page numbers are PDF pages):
000100-01070-20250917 (Fusilade DX), 007969-00058-20201203 (Poast), 059639-00132-20260406 (Select Max),
000279-03242-20250912 (Shark EW), 000100-01652-20220824 (Gramoxone 3LB), 000352-00768-20230124 (Matrix SG),
000524-00659-20241213 (Roundup PowerMAX 3), 092894-00002-20210204 (Goal 2XL), 071368-00001-20210126 (Weedar 64).
