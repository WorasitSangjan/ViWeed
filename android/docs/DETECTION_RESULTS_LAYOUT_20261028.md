# Detection Results Layout (current)

Implemented 2026-10-27 and 2026-10-28 at the user's request. This is the
current reading order and wording for the green Detection results block. It
replaces the "Current Reading Order" in PERSONAL_COVER_TARGET.md and the layout
descriptions in PRELIMINARY_RESULTS_20261022.md and RESULTS_LAYOUT_20261020.md,
which remain as development history.

No measurement, counting, area, volume, tracking, chemical-catalog or
suitability rule changed. Saved analysis records and saved limits are unchanged;
only presentation and wording differ. The first look contains no chemical or
product content; that belongs to Detailed guidance.

## Reading order

1. Heading: Detection results.
2. Headline (21 sp, bold): what was found, by count majority. "Mostly dicot
   (broadleaf) weeds" or "Mostly monocot (grass-type) weeds"; "An even mix of
   monocot (grass-type) and dicot (broadleaf) weeds" when counts are equal.
   ", covering about X% of the ground monitored" is added only when cover is
   validated ("less than 0.1%" for very small cover). Hidden when counts are
   inconsistent or no weeds were counted.
3. Weed detection: Weeds counted (emphasized), indented Monocot (grass-type)
   weeds and Dicot (broadleaf) weeds, a density line, then the monocot/dicot
   composition bar with its legend. The bar is the same split as the counts,
   shown as a share, so it sits in this group and not under its own divider.
4. Area: Ground monitored area, Estimated weed area, indented Monocot and
   Dicot weed area, then Weed cover (emphasized).
5. Volume: Estimated weed volume, visible (not collapsed), with a one-line
   caveat directly under it. Omitted when area was not calculated at all.
6. Your Weed Area Limit: heading, Set/Edit Weed Limit button directly under it,
   one scope line, then the verdict.
7. How these were estimated: collapsed disclosure holding only the method
   bullets (ground, area, volume, cover, rounding).

Groups are separated by hairlines (`WeedOutlineVariant`), not nested cards.
The Basic control guidance (blue) block follows, unchanged.

## Rules behind the new elements

- Density: "About N weeds per 100 ft2 (or m2) of ground monitored." Hidden when
  counts are inconsistent, there are no weeds, there is no ground, or any area
  unavailable cause is present (camera height, tilt, field of view, invalid
  frames). It is a count/ground ratio, not cover and not a threshold.
- Composition basis stays visible ("Share of estimated weed-covered area" or
  "Share of counted weeds, not ground cover"). The area share and the count
  split can differ a lot (for example 0.1% monocot by area, 2 of 97 by count),
  so the basis line is not removed. A count share is never called ground cover.
- When area, ground and cover are all missing, one message replaces the rows:
  "Area, cover and volume were not calculated for this run. Run detection again
  to get them." plus the real reason. Individual unavailable values elsewhere
  keep their tappable red reason.
- Volume is shown because it is one of the three basic results. It still uses
  assumed class heights, so the line under it ("Uses assumed weed height; not
  spray volume." or "Height unconfirmed; not spray volume.") stays. Volume is
  not used for spray volume, product amount or herbicide-rate decisions.

## Your Weed Area Limit

- Unset: Set Weed Limit button, then "Optional. Set a limit for your own
  monitoring."
- Set: Edit Weed Limit button, then "Your own monitoring limit, not a spraying
  threshold.", then the status label and three rows:
  - Your limit: `{target}% ({area})`
  - Your weed cover: `{cover}%`
  - Over your limit by / Under your limit by: `{area} ({times}× limit)` or
    `{area} ({relative}% lower)`. Zero limits show the area only.
- At the limit: the At your limit label and the first two rows only.
- Above the limit with the blue block present: "See Basic control guidance
  below."
- Unavailable measurements: "Limit comparison unavailable" and one short
  recovery line.
- Status label is a tonal chip (Above: warning; Below: selected green; At:
  neutral). The limit sentences and bullet dots were removed; the numbers sit in
  value rows like every other group. The time-multiple is the weed area divided
  by the limit area, so 2.0× means the weed area is twice the limit.
- Arithmetic is unchanged (see PERSONAL_COVER_TARGET.md and
  AREA_TARGET_REVIEW_20261022.md). The relative percent is still against the
  limit area, never monitored ground or percentage points.
- The editor dialog is unchanged except its scope line uses the explainer style.

## Explainer text

Every sentence that explains a result uses one style: `bodySmall` (13 sp) in
muted ink, italic, placed directly under what it explains. Results stay upright
in normal ink. The role is `ExplainerText` / `explainerStyle()` in
`DetectionGuidanceSection.kt`; no new size or color token was added. Used for
the density line, cover basis, composition basis, volume caveat, limit scope,
the limit-unavailable line, the not-calculated reason and the method bullets.
Brackets were not used: they read as placeholders and are spoken by screen
readers.

## Spacing

Group gap 12 dp, row gap 2 dp, value-row padding 2 dp. The two answer values
(Weeds counted, Weed cover) use titleLarge with tabular numerals; other values
use bodyLarge semibold. Buttons keep a 48 dp minimum height for use on a moving
ATV. The composition legend is two one-line rows (swatch, label, percent
right-aligned), not wrapped side-by-side columns.

## History list

Each saved card shows weed cover when it is available and
"Unavailable" for volume when it is not, instead of leaving the line out.

## Wording catalog

`result_wording.properties` changes (keys and variables validated by
`ResultWordingTest`):

- Labels: Monocot (grass-type) weeds, Dicot (broadleaf) weeds, Weeds counted,
  How these were estimated.
- Added: headline.*, count.density, area.not_calculated, target.current,
  target.limit_label, target.cover_label, target.over_label,
  target.under_label, target.area_only.
- Shortened: target.unset, target.scope, target.above_summary,
  target.below_summary, target.guidance_hint.
- Removed: target.area_basis, target.above_area_only, target.below_area_only,
  target.at_summary. Literal square brackets removed from the note strings.

## Test tags

Kept: detection-guidance-basis, preliminary-detection-summary,
detected-weed-values, measurement-detection, measurement-area,
measurement-volume, weed-composition, weed-composition-bar,
preliminary-volume-basis, preliminary-takeaway, cover-target-status,
cover-target-comparison, cover-target-scope, cover-target-invitation(-text),
edit-cover-target, result-value-<label>, preliminary-measurement-notes.
Added: detection-headline, weed-density, area-not-calculated.

## Verification and open items

- Build, debug install and the JVM unit tests pass (295 at the last full
  count), including the headline, density and wording tests and the
  VisualStandardsTest contrast and size rules.
- Checked on the Samsung SM-S928U1 at normal text size after each change, and
  at 1.3× text size for the earlier redesign and the limit-at-top version.
  The final compact layout and the merged composition group were checked at
  normal size only. At 1.3× text the value rows stack, which is the existing
  fallback, but it has not been re-captured for the final layout.
- The saved analysis history was unchanged by every install (md5
  `f173f00eeba881176d2957a2207b6cdb`). Text size was restored to 1.0 each time.
- The instrumentation tests were updated and compile, but have not been run on
  the phone. The unset-limit state and the Under your limit by row were not seen
  on the phone, because the one saved analysis with area is above its limit.
- The saved test video (97 weeds) is a made-up test, not a vineyard result.

## Update 2026-11-08: key figures and numbered cards

Replaces the reading order above (approved mock-up, Option B version 4).

1. Heading: Detection results.
2. "Estimated from this video" (13 sp, muted), then four tiles in a 2 × 2 grid: Weeds counted,
   Weed cover, Weed area, Weed volume. Values use titleLarge (21 sp, bold, tabular); labels 13 sp.
   Every figure is an estimate, so no tile carries its own "est." tag. A missing figure reads
   "Unavailable" in red and opens its own reason when tapped (tag `result-unavailable-reason-<label>`).
3. Two explainer lines under the tiles: the weed-type line without cover ("Mostly monocot
   (grass-type) weeds."; `detectionHeadline(units, includeCover = false)`) and the volume caveat.
   The big bold headline is gone; it read like a section title.
4. Card 1 Weed types: monocot and dicot counts, density, composition bar and legend.
5. Card 2 Area: ground monitored, monocot and dicot weed area (ordinary 16 sp rows, normal ink),
   then "Weed cover = estimated weed area ÷ ground monitored." Weed area and cover are not repeated
   here because they are tiles. When nothing could be calculated, the not-calculated message
   replaces the rows.
6. Card 3 Your Weed Area Limit (last): Set/Edit button first, then the scope note, then the status
   chip (13 sp) and the limit rows. "Your weed cover" was removed because cover is a tile.
7. How these were estimated (collapsed), unchanged.

Cards are white with a hairline border and 12 dp corners on the green block, each with a numbered
badge that grows with text size. Text sizes inside the block: 21 (tile values), 16 (all card rows,
labels regular and values bold), 13 (tile labels, chips, explainers); the section title stays
headlineMedium. No calculation changed. Checked on the Samsung at normal and 1.3× text (US units).
Phone tests: RecommendationPresentationUiTest, ProductReferenceUiTest, GrowerQuestionsFlowTest,
AreaStatusDisplayTest and ProductReferenceStoreTest, 55 pass.

Follow-up the same day: the volume caveat moved inside the Weed volume tile ("Height assumed, not
measured", tag `preliminary-volume-basis`); "not spray volume" stays only in How these were
estimated. "See Basic control guidance below." was removed from the limit card (that block follows
directly). The over-limit value is "{area} ({times}×)". ResultValueRow keeps label and value on one
line whenever both fit, and stacks only when they do not (previously the value was limited to 45% of
the row). 58 results-section phone tests pass, including CoverTargetPersistenceTest.

Limit rows (same day, for every phone width): one short value per row. "Your limit" 5%; "Over/Under
your limit by" the area difference; "Weed area vs limit" 2.8× or 35% lower; the limit's own area is
the note "5% of the ground monitored is 18.14 ft²." (keys target.percent, target.area_note,
target.ratio_label, target.times, target.lower; the old combined keys stay in the catalog, unused).
At 320 dp with 1.5× text the values stay beside their labels; only long labels wrap. 58 phone tests pass.

Final limit card (same day): labels "Your limit" and "Over limit by" / "Under limit by"; the ratio
moved into the status chip ("Above your limit · 2.8×", "Below your limit · 35% lower"; key
target.status_ratio); the limit area stays in the note. At 320 dp with 1.5× text both rows stay on
one line; only a long chip wraps inside itself. 58 results-section phone tests pass.

Area and volume (same day): the volume note left the tile (the four tiles hold numbers only) and card 2
became "Area and volume": Ground monitored, Monocot and Dicot weed area, Monocot and Dicot weed volume,
then the cover formula and "Volume uses an assumed weed height, not a measured one." Per-type volume
splits the saved total by each type's area times its class height (monocot 16 cm, dicot 13 cm,
`volumeCm3ForArea`), so the two always add up to the total; measured per-type volume from the planned
depth model can replace this split in `measurementSentences`. "Ground monitored area" is now "Ground
monitored". Checked on the phone (Block A: 19.349 + 3.267 = 22.616 ft³). 58 phone tests pass.
