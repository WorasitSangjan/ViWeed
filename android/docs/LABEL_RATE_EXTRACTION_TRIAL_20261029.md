# Label rate extraction trial (for approval, not in the app)

Extracted 2026-10-29 for the 11 existing-weed uses in the catalog. Nothing here
is loaded by the app. No rate, amount or recommendation reaches the user until
each row is approved. Page numbers are PDF page positions, not printed page
numbers. Rates are per broadcast acre of the exact reviewed label, not for every
product with the same active ingredient.

Sources: the EPA PPLS label PDFs already recorded in `product_references.json`.
Three (fluazifop, glufosinate, oxyfluorfen) were not on disk and were downloaded
from the same EPA addresses; the rest came from the saved text in
`work/product_rules_20261020/`. Values in "lb ai" that the label states are
marked (label). Values I calculated from the formulation strength in the catalog
are marked (calc) and need checking.

## Table

| Ingredient (reviewed label) | Label rate per acre | Max single / season | Interval, applications | PHI | REI | Source |
| --- | --- | --- | --- | --- | --- | --- |
| Glufosinate (Liberty 280 SL, 7969-448, 2026-08-26; 2.34 lb ai/gal) | 48 to 82 fl oz broadcast directed. By weed size: under 3 in 48-82; under 6 in pre-tiller grass 56-82; over 6 in or tillered grass 64-82. Spot: 1.7 fl oz per gallon of water | 82 fl oz = 1.50 lb ai (label) single. 246 fl oz = 4.50 lb ai (label) per year for grape | At most 3 applications a year at the 82 fl oz rate. Minimum interval for grape not found on the pages read | 14 days | 12 h (catalog; label p.5 not re-read) | PDF pp 25-26 |
| Glyphosate (524-659 master, 2024-12-13; 4.8 lb ae/gal) | 10 fl oz to 3.125 qt, set by the annual-weeds and perennial-weeds rate sections (not read) | 6.75 qt = 8 lb ae (label) per year | At least 14 days between applications | 14 days | 4 h (catalog) | PDF pp 47, 50 |
| Paraquat (Gramoxone 3LB, 100-1652, 2022-08-24; 3 lb cation/gal) | 1.7 to 2.7 pt, directed spray, suckers no more than 8 in | 2.7 pt single. 13.3 pt per year, no more than 5.0 lb cation (label) | At least 7 days, at most 5 applications | Harvest at normal crop maturity (no day count) | 48 h (label) | PDF p 61 |
| Fluazifop-P-butyl (Fusilade DX, 100-1070, 2025-09-17; 2 lb ai/gal) | 6 to 24 fl oz, broadcast, directed, strip band or spot | 24 fl oz = 0.375 lb ai (label) single. 72 fl oz = 1.125 lb ai (label) per year | At least 14 days, at most 3 applications | 50 days | 12 h (catalog) | PDF p 50 |
| Sethoxydim (Poast, 7969-58, 2020-12-03; 1.5 lb ai/gal) | Set by weed species and height. West annual grasses 1.5 pt (0.28 lb ai, label table). Perennial grass table not read | 2.5 pt single. 5.0 pt per year | Not read | 50 days | 12 h (catalog) | PDF pp 13, 24 |
| Clethodim (Select Max master, 59639-132, 2026-04-06; 0.97 lb ai/gal) | 9 to 16 fl oz (0.068 to 0.121 lb ai, label). **Non-bearing vines only** | 16 fl oz single. 64 fl oz = 0.485 lb ai (label) per year | At least 14 days, at most 4 applications | None stated | 24 h (catalog) | PDF p 74 |
| Carfentrazone-ethyl (AIM EW master, 279-3242, 2025-09-12; 1.9 lb ai/gal) | Up to 2.0 fl oz (0.031 lb ai, label), directed or hooded | 2.0 fl oz single. 7.9 fl oz = 0.124 lb ai (label) per season | At least 14 days apart | 3 days | 12 h (catalog) | PDF pp 40-41 |
| 2,4-D (Weedar 64, 71368-1, 2021-01-26; 3.8 lb ae/gal) | 1.8 to 2.7 pt. Band or spot: calculate by the portion of an acre treated. CA, OR, WA only; vines at least 3 years | 2.7 pt = 1.36 lb ae (label) per application | 1 application per crop cycle | 100 days | 48 h (catalog) | PDF p 12 |
| Rimsulfuron (Matrix SG, 352-768, 2023-01-24) | 4 oz (0.0625 lb ai, label) single broadcast, or 2 banded applications at 50% band or less. Vines established one full season | 4 oz = 0.0625 lb ai per year | 30 days between applications | 14 days | 4 h (catalog) | PDF pp 14, 22 |
| Flazasulfuron (ISK parent label, 71512-18, 2026-07-27) | 2.14 to 2.85 oz (0.033 to 0.045 lb ai, label). Third planted season and older. Banded rates: label's Product Information section (not read) | 2.85 oz single. 5.7 oz = 0.09 lb ai (label) per year | At least 90 days, at most 2 applications | 75 days | 12 h (catalog) | PDF pp 16-17 |
| Oxyfluorfen (Goal 2XL, 92894-2, 2021-02-04; 2 lb ai/gal) | Dormant: pre 5-6 pt broadcast, 5-8 pt banded; post 2-6 pt broadcast, 2-8 pt banded. Non-dormant (California wine and raisin grapes only): pre 2 pt, post 1-2 pt | Dormant: 8 pt banded or 6 pt broadcast per season. Non-dormant: 6 pt per season | Not stated on the pages read | Dormant: none stated. Non-dormant: 14 days | 24 h (catalog) | PDF pp 67-70 |

Active ingredient per fluid ounce, pint or quart is not on the labels as a
single figure. If the app shows active-ingredient amounts, they come from the
formulation strength (calc), for example glyphosate 4.8 lb ae/gal, so 10 fl oz
is about 0.375 lb ae. Each figure would be shown with its source row.

## Not yet resolved (needs a decision or more reading)

- Glyphosate: the annual and perennial rate sections that fix the rate inside
  10 fl oz to 3.125 qt were not read.
- Sethoxydim: perennial grass table and minimum interval not read. Rates change
  with weed species and height, so one number would be misleading.
- Glufosinate: grape minimum re-treatment interval not found on the pages read.
- Flazasulfuron: banded-rate calculation lives in another section.
- REI values come from the catalog, not from re-reading each label here.
- Several labels are historical snapshots or federal master labels. The
  container label must match before any of these numbers is used.
- Band and spot use change the treated area, not the per-acre rate. Banded
  amount = band width / row width x broadcast rate (glufosinate, rimsulfuron).
- Prevention-only uses (indaziflam, oryzalin, pendimethalin, isoxaben,
  flumioxazin, diuron, simazine, napropamide) were not extracted: they do not
  control the weeds detected.

## Cross-check against EPA's label system (2026-10-30)

Source: EPA Pesticide Product Label System, one page per registration number
(`ordspub.epa.gov/ords/pesticides/f?p=PPLS:102:::NO::P102_REG_NUM:<reg no>`),
reached from epa.gov/pesticide-labels.

- Latest accepted version: for all 11 registrations, the label used here is the
  newest accepted version EPA lists today (Liberty 2026-08-26, Gramoxone
  2022-08-24, Fusilade DX 2025-09-17, Poast 2020-12-03, V-10137 1 EC 2026-04-06,
  AIM EW 2025-09-12, Weedar 64 2021-01-26, Matrix SG 2023-01-24, ISK
  flazasulfuron 2026-07-27, Goal 2XL 2021-02-04, MON 301108 2024-12-13).
- File integrity: the 8 saved label PDFs re-downloaded from EPA today match the
  SHA-256 recorded when they were reviewed. The other 3 were downloaded fresh
  for this trial.
- Glyphosate: EPA lists transfers of 524-659 (to 524-729 and others, 2026), so
  the product on a container may carry a different registration number. The
  numbers above are the master label's.
- Arithmetic consistency (my calc from the formulation strength): matches the
  label's stated lb ai for fluazifop, glufosinate, clethodim, sethoxydim,
  rimsulfuron, flazasulfuron, paraquat annual limit and glyphosate annual limit.
- Two differences to settle against the label PDF before use:
  - 2,4-D: 2.7 pt of a 3.8 lb ae/gal product is 1.28 lb ae by arithmetic. The
    label states 1.36 lb ae. Show the label's printed figure with its page, or
    leave the lb ae out.
  - Carfentrazone: 2.0 fl oz of 1.9 lb ai/gal is 0.030 lb ai by arithmetic. The
    label prints 0.031. Use the printed figure.
- Limits of this check: it confirms version status, file integrity and
  arithmetic. It is not an independent second reading of the rates, because
  those come from the same EPA PDFs. A person comparing the table with the PDF
  pages is still the real check.

## Cross-check against CDMS specimen labels (2026-10-31)

Source: the CDMS label database (cdms.net), reached with plain requests. The
nine specimen PDFs listed in `CDMS_LABEL_COMPARISON_20261020.md` were
downloaded and read line by line against the EPA table above. CDMS publishes
marketed-brand specimens, which can be older or newer than the EPA master
label, so a match here confirms the number, not the version.

CDMS terms (https://www.cdms.net/Terms), read on 2026-10-31 after this check:
the site may be displayed for your own use and a selected record printed, but
the material may not be copied, downloaded, archived or stored in a database
without CDMS's written permission. The nine PDFs were downloaded to check
figures, which that wording does not allow. They and every text and image
extract made from them were deleted the same day. This document keeps only the
figures compared, which are the same figures printed on EPA's public labels.
Nothing from CDMS is, or will be, in the app. No further CDMS files will be
downloaded. Any later CDMS check has to be done by a person reading the page in
a browser, or after CDMS gives written permission.

Result: every figure checked matched the EPA row. No row changed.

| Ingredient (CDMS specimen) | Confirmed against CDMS | Not confirmed |
| --- | --- | --- |
| Fluazifop-P-butyl (Fusilade DX, 100-1070) | 6-24 fl oz; 24 fl oz single; 72 fl oz/yr; 14 days; 3 apps; PHI 50; REI 12 h (section 8.23, small fruit climbing subgroup incl. grape) | none |
| Sethoxydim (Poast, 7969-58) | Grape PHI 50; 2.5 pt single; 5.0 pt/yr; REI 12 h; ground only, not by air. **New: minimum 14 days between applications** | Rate per species is a table of 0.5 to 2.5 pt by weed, height and region. Only the table's structure was read, so the "West annual grasses 1.5 pt" figure is plausible but not re-checked row by row |
| Clethodim (Select Max, 59639-132) | 9-16 fl oz (0.068 to 0.121 lb ai) in the non-bearing fruit and nut list that includes grapes; 16 fl oz single; 64 fl oz/yr; 4 apps; 14 days; REI 24 h | none |
| Carfentrazone-ethyl (Shark EW, 279-3242, 2017 specimen) | Up to 2.0 fl oz (0.031 lb ai); 7.9 fl oz (0.124 lb ai)/season; 14 days; PHI 3; REI 12 h. The label prints 0.031, so use the printed figure | Older label than the 2025 EPA one; same figures |
| Glyphosate (Roundup PowerMAX 3, 524-659) | 10 fl oz to 3.125 qt; 6.75 qt = 8 lb ae/yr; 14 days; PHI 14 (berry and small fruit incl. grape); REI 4 h. The label's own table gives 10 fl oz = 0.375 lb ae | The annual and perennial rate sections that set the rate inside the range were not read |
| Paraquat (Gramoxone, 100-1652) | 1.7-2.7 pt; 2.7 pt single; 13.3 pt/yr and 5.0 lb cation/yr; 7 days; 5 apps; REI 48 h; PHI "harvest at normal crop maturity" | none |
| Rimsulfuron (Matrix SG, 352-768, revised 10-04-24) | 4 oz (0.0625 lb ai); 1 broadcast or 2 banded at 50%; 30 days between band applications (14 days for yellow nutsedge); PHI 14; REI 4 h. Band formula: band width / row width x broadcast rate | none |
| Flazasulfuron (Mission, 71512-18) | 2.14-2.85 oz (0.033-0.045 lb ai); 2 apps; 5.7 oz/yr; RTI 90 days; PHI 75; REI 12 h. **New: banded rate = broadcast rate x band width / row width** | none |
| Oxyfluorfen (Goal 2XL, 92894-2) | Dormant 5-6 pt pre and 2-6 pt post broadcast, 5-8 and 2-8 banded; 6 pt broadcast or 8 pt banded per season; non-dormant (California, wine and raisin only) pre 2 pt, post 1-2 pt, not within 14 days of harvest; REI 24 h | Interval between applications is not stated |

Rows CDMS cannot confirm: **glufosinate (Liberty 280 SL)** and **2,4-D (Weedar
64)**. The CDMS specimens for both have no grape directions (noted in the
2026-10-20 comparison), so the EPA label remains the only source for those two
rows. The 2,4-D 1.36 versus 1.28 lb ae question is still open for the same
reason.

Conditions the CDMS labels state that the table does not carry yet:

- Oxyfluorfen: not on grapes or kiwi younger than 3 years unless the vine is on a
  trellis wire at least 3 ft above the soil (or protected by grow tubes in WA
  and OR). Not on unstaked vines unless free-standing.
- Flazasulfuron: third-year planted vines and older only; a protective sleeve is
  required on third-year vines; directed spray to the soil under the vines.
- Carfentrazone: not on seedling or newly transplanted vines; keep spray off
  fruit and green bark.
- Glyphosate: keep spray off green shoots, canes and foliage; in the northeast
  and Great Lakes regions apply before the end of bloom or use a shielded
  sprayer.
- Sethoxydim: ground application only.

Gaps this check closed: sethoxydim minimum interval (14 days), the
flazasulfuron banded calculation, and the REI for nine of the eleven rows (now
read from a label instead of taken from the catalog; glufosinate and 2,4-D
remain catalog values).

## Prevention-only uses: the other 8 ingredients (2026-10-31, for approval)

These ingredients stop new weeds from sprouting; they do not control weeds that
are already growing. Source: the EPA PPLS label PDFs recorded in
`product_references.json`, read from the saved text in
`work/product_rules_20261020/` (indaziflam downloaded fresh from the same EPA
address, oryzalin's rate table checked against the page image). Nothing here is
loaded by the app. No CDMS source was used for these (see the terms note
above), so each row has one source, EPA, and a person comparing the PDF pages is
still the real check. Page numbers are PDF page positions. "(calc)" is my
arithmetic from the formulation strength; "(label)" is printed on the label.

| Ingredient (reviewed label) | Label rate per acre (grape) | Max single / season | Interval, applications | PHI | REI | Source |
| --- | --- | --- | --- | --- | --- | --- |
| Indaziflam (Indaziflam 200SC / Alion, 264-1106, 2025-05-19) | 3.5 to 5.0 fl oz (0.045 to 0.065 lb ai, label). Vines at least 3 years after planting; not on sand or soils with 20% or more gravel; not in FL or GA; 6 in of soil over the roots | 5.0 fl oz = 0.065 lb ai (label) per year or any 12 months | At least 90 days between applications | 14 days | 12 h (label) | PDF pp 6-7, 18 |
| Oryzalin (Surflan A.S., 70506-43, 2014-05-21; 4 lb ai/gal) | 2, 4 or 6 qt by length of control: short (2-4 months) 2, long (6-8) 4, longest (8-12) 6. All soil textures. 2 qt = 2 lb ai (calc) | 12 qt per year = 12 lb ai (calc). Single maximum not stated apart from the table | At least 2.5 months between applications | None stated for grape | 24 h (label) | PDF pp 11, 6; table checked on the page image |
| Pendimethalin (Prowl H2O, 241-418, 2024-09-25; 3.8 lb ai/gal) | 2.1 to 6.3 qt by weed program and infestation. 2.1 qt = 2.0 lb ai, 6.3 qt = 6.0 lb ai (calc). Bearing and non-bearing grape, ground or chemigation, not by air, not over the top of vines with leaves, buds or fruit | 6.3 qt per year | Single or sequential, at least 30 days apart | 21 days | 24 h (label) | PDF p 21 |
| Isoxaben (Trellis SC, 62719-659, 2020-05-18; 4.16 lb ai/gal) | 16 to 31 fl oz, banded on each side of the vine rows, 10 gal/A minimum, then rain or irrigation of 0.5 in within 21 days | 31 fl oz = 1.00 lb ai (label) per crop year, at most 2 applications | Minimum interval not stated on the pages read | 60 days | 12 h (label) | PDF p 22 |
| Flumioxazin (Valor master, 59639-99, 2026-09-17; 51% active) | 6 to 12 oz (0.191 to 0.383 lb ai, label), preemergence or postemergence with a burndown. Vines under 2 years: trellised at least 3 ft above soil or protected from spray. Table grapes: final harvest to bud break only. Wine, juice, raisin: after bud break only with shielded equipment | 12 oz per application; 24 oz = 0.765 lb ai (label) per year | At least 30 days | 60 days | 12 h (label) | PDF pp 66-69 |
| Diuron (Karmex XP, 66222-238, 2011-12-15; 80% active; historical snapshot, still the newest EPA lists) | Band treatment only, vineyards at least 3 years old, pounds of product: East of the Rockies 2-3 lb (low clay or organic matter) or 3-5 lb; West: first treatment 3-4 lb, later years about 2 lb. NY and PA perennial grass spot control: 5 lb, once every 4 years, vines at least 4 years | 5 lb single (label) = 4 lb ai (calc); 10 lb per year = 8 lb ai (calc) | At least 90 days, at most 2 applications per year | None stated for grape | 12 h (label) | PDF pp 11, 5 |
| Simazine (Princep 4L, 100-526, 2022-12-22; 4 lb ai/gal) | 2 to 4 qt (2 to 4 lb ai, label), after harvest through early spring. Vines established 36 months or more; avoid sand, sandy loam, loamy sand; limit irrigation to 1/2 in right after application | 4 qt = 4 lb ai (label) per calendar year | One application per calendar year | None stated for grape | 12 h (label; 48 h applies to Christmas trees only) | PDF pp 23-24 |
| Napropamide (Devrinol 50-DF, 70506-36, 2024-04-02; 50% active) | 8 lb product = 4 lb ai (label), to a weed-free soil surface; new or established crop | 8 lb per application, per crop cycle and per year | One application per year | 70 days | 24 h (label) | PDF p 21 |

EPA version check (PPLS, 2026-10-31): for 7 of the 8, the label used is the
newest accepted version EPA lists. Prowl H2O (241-418) now also lists a
2026-08-19 acceptance, but that file is a 6-page supplemental label for dry bulb
onion on the Navajo Nation and does not change grape directions, so the
2024-09-25 master label stands. Only the first page of each product's list was
read, newest first.

Points that change the screen, not just the numbers:

- Indaziflam says spot spraying around desired plants is not allowed, so for it
  the "weed patches only" amount should not be offered. The label also says no
  part of a field may get more than the highest label rate, whatever fraction
  is treated.
- Diuron's label amounts are in pounds of product and the label is a 2011
  snapshot. Show the figures as printed.
- Oryzalin and diuron have no pre-harvest day count for grape on the pages read;
  "none stated" is not the same as "none required".
- Isoxaben's re-treatment interval and oryzalin's single-application maximum were
  not found on the pages read.
- Banded use for these follows the label's own calculation (band width divided by
  row width, times the broadcast rate); the labels for indaziflam, diuron and
  simazine say so in words.

## Cross-check against university guides (2026-10-31)

Independent sources: Oregon State Extension, Pest Management Guide for Wine Grapes in Oregon 2026 (Table 3 and pp 32-33), and the UC IPM grape herbicide treatment table (ipm.ucanr.edu). Both are public extension guides; no CDMS content was used. They are secondary sources: they summarize labels, and they name example products, not the exact reviewed registrations.

Agree with the reviewed label (rate, limits, PHI, REI, vine-age or soil conditions as each guide gives them):
fluazifop, glufosinate, glyphosate, sethoxydim (including 14-day minimum interval), clethodim (non-bearing only), carfentrazone, flazasulfuron, indaziflam (3 years, 6 in of soil, no sand or 20% gravel), isoxaben, flumioxazin, simazine, napropamide, pendimethalin (REI 24 h), and oxyfluorfen dormant use.

Differences:
- Paraquat REI: Oregon State 24 h, reviewed label 48 h (EPA and CDMS agree on 48 h). Keep 48 h.
- Indaziflam vine age: UC says 5 years, the label and Oregon State say 3 years. Keep 3 years, note UC.
- Oxyfluorfen in season: Oregon State shows PHI 60 d for an Oregon use; the reviewed federal label allows non-dormant use in California wine and raisin grapes only (PHI 14 d). Not reconciled.
- Diuron: UC and Oregon State add trunk over 1.5 in and 1% organic matter. Not found on the 2011 label text. Oregon State's entry is a liquid 4L product with other rate units. A newer diuron label probably exists under another registration.
- UC: 2,4-D and paraquat need a permit in California. Oregon State: paraquat is restricted use.

Not covered by either guide: oryzalin, rimsulfuron (UC gives the one-season vine age only), 2,4-D rates and PHI.

Grape herbicides in Oregon State's guide but not in the catalog: sulfentrazone, norflurazon, pyraflufen, dichlobenil, tiafenacil, trifluralin, fluridone, pronamide. Labels not yet read.

## Approval and what the app does with it (2026-11-08)

The user replied "do it" to the list of 17 rows plus the proposed defaults. Approved: glufosinate, glyphosate,
paraquat, fluazifop, sethoxydim, clethodim, carfentrazone, rimsulfuron, flazasulfuron, oxyfluorfen (dormant and
California non-dormant), indaziflam, oryzalin, pendimethalin, isoxaben, flumioxazin, simazine, napropamide.
Not in the app: 2,4-D (held out) and diuron (deleted).

Choices made while writing the rows into the catalog:
- Sethoxydim shows "up to 2.5 pt" with no lower figure, because the lower figure in the earlier notes came from a
  CDMS specimen label, which is not used. Carfentrazone shows "up to 2.0 fl oz" for the same reason.
- Oxyfluorfen dormant amounts use the broadcast rates (2 to 6 pt); the banded rates are listed in the text only.
- Isoxaben and oxyfluorfen band-treatment wording is kept from the label; the amount is still the label rate per
  acre of ground treated.
- Glufosinate and glyphosate show the label's range with the comment that the rate depends on weed species and size.

## Second cross-check: PNW Weed Management Handbook (2026-11-08)

Source: PNW Weed Management Handbook, Section N, Orchard and Vineyard, "Vineyard and Grape" (pnwhandbooks.org,
chapter PDF). Public extension guide, read for comparison only; nothing copied into the app beyond the source name.

Agree with the reviewed label: fluazifop (maximum 0.375 lb ai), sethoxydim (up to 2.5 pt, 0.47 lb ai, PHI 50, 5 pt
a season), clethodim (9 to 16 fl oz, non-bearing), carfentrazone (up to 0.031 lb ai, PHI 3), paraquat (0.625 to
1 lb a year rate band, matching 0.64 to 1.01 lb cation), rimsulfuron (0.063 lb ai, 4 oz a year, vines established
1 year), flazasulfuron (2.14 to 2.85 oz, weeds under 4 in), oxyfluorfen dormant (5 to 6 pt pre, from 2 pt post),
indaziflam (3.5 to 5 oz, 3 years), isoxaben (0.495 to 0.998 lb ai, 2 applications), flumioxazin (6 to 12 oz),
simazine (2 to 4 lb ai, vines 3 years), napropamide (4 lb ai), pendimethalin (up to 6 lb ai).
Context differs: glyphosate (PNW rates are for site preparation), fluazifop low end (PNW 16 oz, label 6 fl oz),
clethodim season limit (PNW 68 fl oz is a different product).
No PNW grape entry: oryzalin, glufosinate, 2,4-D. Oryzalin and the California non-dormant oxyfluorfen use remain
single-source; their cards say so.

EPA version recheck 2026-11-08: all 18 catalog labels are still the newest listed (pendimethalin's 2026-08-19
document is the onion-only supplement).

Each rate row now has `crossChecks` (the guides whose figures agreed); the card shows "Also checked against" or
"Single source".
