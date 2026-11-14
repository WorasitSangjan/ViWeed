# Recommendation presentation cleanup

Later user clarification supersedes the observations-only layout described below:
recommendation details are restored on Preliminary Results; only provenance
stays exclusively in reasoning. Long notes now use concise safety-aware bullets
with original saved wording available. See RECOMMENDATION_BULLETS_20261014.md.
The sections below record the earlier implementation, not the current main card.

The user requested moving Recommendation out of Preliminary Results and into
the existing full-reasoning/safety destination, with clearer organization and
less repetition. This change is presentation only, not an agronomic review.

## Main results

Preliminary Results now shows estimated ground cover (by weed type for mixed
results), a short uncertainty note, and the existing details link. Counts and
area are not repeated there because Detection summary already displays them.
Treatment categories, ingredients, carrier-volume estimates and source notes
are on the details page. The long link has a padded 8-dp shape so wrapped text
is not clipped by rounded corners at large font sizes.

## Details

Unframed expandable sections replace the long card of continuous text:

- Guidance by detected weed type, plus an explicit combined alternative.
- How estimates were calculated, including cover assessment and carrier volume.
- Reference limits and vine age.
- Sources and regional scope, using the saved result's notes/database version.
- Safety and required checks.

The single-type branch now includes its category, wording, ingredients and
specific safety caution on this destination; previously those fields appeared
only on the main results page. Mixed-type options retain their distinct
guidance. Opening an option exposes its caution before candidate ingredients.
A short red preliminary-only notice remains visible above the collapsed list.
The full stored disclaimer remains available under Safety and required checks.

Shared coverage explanations and carrier-volume bases appear once with their
applicable option names. Identical carrier-volume values are grouped with their
associated options, not added together. Required checks are combined in order,
with only exact duplicates/whitespace-only entries removed. Distinct safety
restrictions, mixed-weed notes and source/vine-age limitations remain intact.
Long stored source/legal notes are preserved, not independently revalidated or
paraphrased into new treatment advice. No database, recommendation rules,
calculation, inference, counting or user-history data was modified.

## Verification

Build/lint and 132 unit tests passed, including four new presentation mapping/
deduplication checks. Two production UI tests ran at each of 414 dp/1.0 font
and 320 dp/1.5 font: observations-only main card, navigation, mixed and single
guidance, retained source/safety data, unique checks/explanations, wrapping and
missing-result recovery. They read the bundled database into isolated fixtures.
One full 14-surface application layout regression also passed at 320 dp/1.5.
These simulations ran on Samsung SM-S928U1, not multiple physical phone models.

The visual pass found a clipped details-link glyph at large text; padding and
shape were corrected and confirmed. Updated APK installed; instrumentation APK
and owned phone test artifacts removed after export.

- [Presentation checks](recommendation_presentation_validation_20261014.json).
- Runner: `tools/run_recommendation_presentation_validation.py`.
- Screenshots: `build/recommendation_presentation_20261014/`.
- Full-layout report: `build/recommendation_presentation_20261014/app_layout.json`.
