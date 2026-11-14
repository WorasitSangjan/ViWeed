# State registration check of the 18 reference products (2026-11-08)

Each product's EPA registration number was searched, one request per number, in the state's own public product
registry. A registry shows that a product is registered; it is not a substitute for the label and shows no
use-specific (grape) restrictions. Registrations renew every year, so the check should be repeated with the catalog
review ("recheck by" date).

| State | Registry searched | Result |
| --- | --- | --- |
| California | DPR Product/Label Database, search by EPA number (apps.cdpr.ca.gov) | 17 of 18 active. Paraquat (Gramoxone SL 3.0, 100-1652) is INACTIVE since 2026-04-01. |
| Idaho | ISDA Idaho Registered Pesticides (pestreg.isda.idaho.gov) | 17 of 18. Flazasulfuron (71512-18) not found. |
| Michigan (2026-11-09) | MDARD "Pesticides Registered in Michigan" list (public Power BI report linked from michigan.gov/mdard; registration year ending 2027-06-30), searched by EPA number | 17 of 18. Carfentrazone (Shark EW 279-3242) not registered; Aim EC 279-3241 and other carfentrazone products are. Flazasulfuron is registered as Mission (71512-18-88783, a distributor product of the reviewed registration). Paraquat (Gramoxone SL 3.0) is listed as federal restricted use; no reference product is state restricted. |
| Oregon | ODA Pesticide Product Registrations (mylicense.oda.state.or.us) | 16 of 18. Carfentrazone (279-3242, only "Aim EW" listed, cancelled by registrant) and oryzalin (Surflan A.S. 70506-43, cancelled 2026-07-21) not registered. |
| New York | NYSDEC product open data (extapps.dec.ny.gov/nyspad, file downloaded 2026-11-08) | 15 of 18 registered. Not registered: carfentrazone (Shark EW; Aim EW expired 2012, but 27 other carfentrazone products are registered), oryzalin (71 products listed, none registered) and isoxaben (Trellis SC has no record; the one isoxaben product listed is not registered). |
| Pennsylvania | Department of Agriculture Product Registration Brand Search, fiscal year 2026 (paplants.pa.gov) | 16 of 18 registered (Goal 2XL is listed as 92894-2-71368). Carfentrazone (Shark EW; Aim EC 279-3241 is registered) and oryzalin (no oryzalin or Surflan brand found) not registered. |
| Washington | WSDA Pesticide Registration search (fortress.wa.gov/agr/pisces) | 16 of 18. Carfentrazone (Shark EW 279-3242) and oryzalin (Surflan A.S. 70506-43) not registered; the same ingredients are registered under other products (carfentrazone: Aim EC 279-3241; oryzalin: Surflan Flex 70506-308, Quali-Pro Oryzalin 4). |

Registered in all four states (14): fluazifop, oxyfluorfen, glufosinate, indaziflam, sethoxydim, clethodim, 2,4-D (label limit
CA/OR/WA only), glyphosate, pendimethalin, isoxaben, flumioxazin, simazine, rimsulfuron, napropamide.

Differences (4 products): carfentrazone (not OR, not WA), oryzalin (not OR, not WA), paraquat (inactive in CA), flazasulfuron (not ID).

Notes: glufosinate 7969-448 is listed in California as Rely 280 and Fever TNV (Liberty 280 SL is not listed there; the
registration number is active). The CA search matches by prefix, so only exact EPA numbers were counted.
Not checked: special-local-needs labels, county rules, whether another product of the same ingredient is registered
in Oregon.

## How the app treats a product a state does not register

- No registered product of that ingredient found in the state: the card is hidden and the note under the section names it
  (`unregisteredStates`): flazasulfuron in Idaho; oryzalin in New York, Oregon (every oryzalin product listed is cancelled)
  and Pennsylvania; isoxaben in New York.
- The reviewed product is missing or inactive but other products of the ingredient are registered: the card stays with a
  "Label review needed" warning: carfentrazone in Michigan, New York, Oregon, Pennsylvania and Washington (Aim EC and others);
  oryzalin in Washington (Surflan Flex, Quali-Pro); paraquat in California (inactive since 2026-04-01).

## New York specifics read from NYSDEC's product data

- Long Island: the registrations of fluazifop, glufosinate, indaziflam and simazine prohibit sale and use in Nassau and
  Suffolk counties; clethodim is limited to 32 fl oz (0.25 lb ai) per acre per season on Long Island.
- State restricted use: indaziflam, clethodim and simazine (paraquat is federally restricted).
- Flazasulfuron: no aerial application and no application within 100 ft of water bodies.

Not cross-checked for New York and Pennsylvania: Cornell's New York and Pennsylvania grape guide is a paid publication
and only its preview was reachable, so the rates keep their EPA label plus Oregon State, PNW and UC IPM cross-checks.

## Special-local-needs (24(c)) labels for grapes (checked 2026-11-09)

None found for the 18 reference products. Oregon (ODA registry rows: seed crops, onion, clover), Washington (WSDA SLN
search: no SLN for crop "grape" or "vineyard"; the three SLNs on reference products are for seed crops and onion), Idaho
(all 49 ISDA SLN labels are for other crops), Pennsylvania (no SLN registrations in its 2026 system). New York's data does
not list crops; glufosinate (Rely 280) carries a 2(ee) recommendation for grape sucker control, not weed control.
California (checked 2026-11-09 in DPR's Section 24 Special Local Need Registrations database, apps.cdpr.ca.gov/sln, crop GRAPES or GRAPES (ALL OR UNSPEC), pesticide type herbicide): five records. Four are inactive oxyfluorfen
registrations from 1995-1999 (Goal 2XL, Goal 1.6E, Visor 2E; the latest expired 2011). One is active: Garlon 3A (triclopyr),
CA-260002, which is not one of the 18 reference ingredients. The reference California oxyfluorfen use comes from the federal label.
Decision: nothing added to the app, since no grape SLN changes any option; the Local checks already tell growers to verify
SLN labels with the state. Repeat this check at each catalog review.

Michigan (checked 2026-11-09): MDARD's 24(c) list has five herbicide SLNs, all for vegetables (lettuce, onion, cole crops,
green onion); the only grape SLN is an insecticide (Bifenture EC). None affects the reference products' grape use.
Kelly Solutions and NPIRS were not used: Kelly blocks automated requests and NPIRS requires a reCAPTCHA.
2,4-D: the reviewed grape use is limited to CA/OR/WA on the label, so Michigan already gets a conflict for it.

Michigan and California were added to this check on 2026-11-09. Possible follow-up: triclopyr (Garlon 3A) has an active
California grape SLN; read it and decide whether it belongs in the catalog (woody and perennial broadleaf weeds).
