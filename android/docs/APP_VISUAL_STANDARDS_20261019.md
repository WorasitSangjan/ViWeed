# ViWeed visual standards

The user requested an app-wide typography and color polish, preserving existing
workflows, images, language, and the green identity. This is refinement of the
current native Android light interface, not a new layout or brand.

## Typography

Use Android's native sans-serif through `FontFamily.Default`. All sizes are sp,
respect the user's font scaling, and have zero letter spacing. Font sizes live
only in `ui/theme/Type.kt`; screens select roles instead of setting sizes.

| Role | Shared style | Size / line height | Use |
| --- | --- | --- | --- |
| Page title | headlineLarge | 28 / 34 | Setup, Capture, Videos, Analysis and secondary-page titles |
| Emphasized results / guidance section | headlineMedium | 24 / 30 | Detection results and Basic control guidance, at the same level |
| Section / method title | titleLarge | 21 / 27 | Main content groups, capture choices and detection choices |
| Compact heading / primary command | titleMedium | 17 / 23 | Record titles, disclosures and full-width action labels |
| Subheading / field-group label | titleSmall | 15 / 20 | Compact context labels and nested groups |
| Main prose / field input | bodyLarge | 16 / 24 | Instructions, ordinary paragraphs and editable values |
| Supporting prose | bodyMedium | 14 / 20 | Helper text, method descriptions and concise warnings |
| Metadata / captions / technical details | bodySmall | 13 / 18 | Dates, GPS, measurement provenance and image captions |
| Standard command / navigation | labelLarge | 14 / 18 | Text buttons, compact actions, units and bottom navigation |
| Explainer | bodySmall + italic, muted ink | 13 / 18 | Sentences that explain a result directly under it (Detection results) |
| Badge | labelMedium | 13 / 18 | Saved detection-mode badges |
| Small label | labelSmall | 12 / 16 | Rare compact markers, not long prose |
| Emphasized recommendation prose | recommendationBody | 18 / 26 | Existing grower-facing recommendation reading size |

Page/section headings are bold. Compact headings and controls use semibold or
bold according to emphasis. Body and metadata are normal weight, with bold used
for meaningful labels rather than entire paragraphs. The recommendation reading
role intentionally retains the larger size previously requested by the user.
The 24 sp emphasized-section role follows the user's subsequent results/guidance
header decision. General groups still use 21 sp; nested groups use 17 sp.
These are existing tokens, not new page-local sizes. The current compact
results and basic-guidance prose use bodyLarge (16 sp); the 18 sp recommendation
role is retained for legacy reading surfaces, not imposed on every paragraph.

## Colors

All screen colors resolve through `ui/theme/Color.kt`. `Theme.kt` supplies the
same roles to Material controls, dialogs, fields, selection handles and menus,
including surface containers, outlines and error states. This avoids default
purple Material surfaces appearing among green custom controls.

- Ink: headings, normal content and actionable method titles.
- Muted ink: supporting text and compact read-only information.
- Green: primary actions, links, selected controls, selected badges and success.
- Pale green: selected and capture surfaces with dark readable text.
- Blue: Import Video plus the established control-guidance band and its form
  actions. Use the blue family's supporting-ink token on blue surfaces.
- Red: errors, unavailable measurements, deletion and important safety warnings.
- Amber: caution text on a pale caution surface, not bright orange body text.
- White / neutral gray-green: ordinary backgrounds and informational surfaces.
- Video overlays: independent light-on-dark text/status colors and black video
  background; these do not inherit light-screen text colors.

Filled green buttons use a darker green so white labels meet 4.5:1 contrast.
Capture's Record Video tile instead uses pale green with an ink title and dark
green description; black titles must not be placed on a dark filled button.
User-requested follow-up: strengthened Record Video to `#A9D9B8` and Import Video
to `#B9D8F4`. Titles and body styles are unchanged; both descriptions still meet
4.5:1 contrast, including their existing text opacity.
Input outlines are stronger than decorative dividers. Disabled colors remain
distinct from actionable content; pending information is not a green success.

## Scope and guardrails

- Keep existing layouts, artwork, control shapes and metadata grouping. Do not
  redesign page structure as a side effect of typography work.
- Keep the user's existing light-mode/wallpaper-independent behavior. Dark-theme
  activation is not added or advertised by this change; some legacy components
  intentionally use the fixed light palette.
- Preserve the compact no-icon Vineyard conditions heading and current safety
  wording. No detection, counting, area, volume, GPS, database or storage behavior
  changes are part of this polish.
- Test narrow screens with enlarged text, dropdowns, warnings, empty/error
  states, and real video playback. Do not reduce font scaling to make text fit.
- `VisualStandardsTest` checks type roles, contrast, native sp units and no inline
  screen hex colors/font sizes. `VisualThemeTest` checks Material role/selection
  integration. Existing responsive and workflow tests provide screen coverage.

## Verification

### Results And Vineyard Conditions Polish, 2026-10-23

Refinement of the two existing pages, not a redesign or wording change:

- Both page titles use 28 sp bold ink. Vineyard conditions keeps its plain,
  unframed background and no icon; its selected-video context is 14 sp muted
  supporting information instead of another blue 17 sp heading.
- Preserve green Detection results and blue Basic control guidance, each with
  the previously agreed 24 sp heading and small icon. Body, unavailable reasons,
  measurement notes, comparisons and safety content retain their existing roles.
- Result metadata stays 13 sp, selected-video title 17 sp, compact action labels
  14 sp, and full-width form actions 17 sp. Form save-error feedback is 14 sp red.
- Back and result-video actions have minimum 48 dp touch height. Align form
  Back with its title and fields. Keep compact metadata lines at 4 dp spacing;
  separate result groups with 12 dp. Existing card shapes and content stay.
- GPS and detected-video filename use the full card width below the title/badge
  row, avoiding unnecessary narrow-column wrapping beside the detection badge.
- Valid fallback measurement values use ink, not success green. Missing/error
  status roles are retained. No detection, counting, area, volume, threshold,
  chemical guidance, saved-answer or storage logic is changed.
- Expanded the existing contrast checks for blue guidance text/actions and form
  errors on the app background. All values remain shared semantic tokens.

Current evidence: `work/results_conditions_polish_20261023/`.

Build, lint and all 292 JVM tests pass. Nine final native cases pass: three
full-page result/conditions checks (414 x 780 dp, 320 x 640 dp at 1.5 font scale,
640 x 360 dp), three save/reopen/edit/cancel and failure-recovery cases, two
results/guidance presentation-navigation cases, and the Material theme check.
The first regression attempt lost its test Activity in two form tests; the
dedicated final rerun passed all three form cases. The interrupted log is kept,
not suppressed. The confirmation screenshots show full-width metadata and
readable wrapping at all three sizes. No new design suppressions were added.
Physical rendering was checked on the Samsung SM-S928U1, not additional phone
models. Video/analysis history SHA-256 values match the pre-task baseline.

### Earlier App-Wide Pass, 2026-10-19

Evidence: `build/visual_polish_20261019/`. Debug app/test builds and lint passed;
208 JVM tests passed, including five new visual-standard checks. Native coverage
includes 33 distinct test/configuration cases after rerunning the one test that
still asserted the old 16 sp precaution body instead of the new 14 sp supporting
role. All warning text and safety wording are still checked. The retained earlier
failure is a superseded size assertion, not a suppressed content/layout failure.

Reviewed 14 main surfaces at 414 x 780 dp / 1.0 font, 320 x 640 dp / 1.5 font,
and 640 x 360 dp / 1.0 font. All three reports contain zero overflow/unreachable
control issues across 30 observations each. The same confirmation batch covers
normal/small recommendation text, red warnings, the phone dropdown, metadata,
form input/save/reopen, per-analysis isolation and unavailable/zero area states.
Real two-second video decoding produced nonblank pixels; Analysis appeared only
after playback completed. The contact-sheet generator now preserves screenshot
aspect ratio instead of stretching landscape images into portrait previews.

The initial/confirmation visual passes preserved the established layout and
brand. A final unused Material tertiary-role foreground correction pairs white
with the dark caution fill; it does not alter any rendered screen in the
captures. Typography/colors are presentation-only. Physical Samsung SM-S928U1
was used for native rendering; additional physical phone models and a new dark
theme were not validated or claimed.

Latest APK installed in place. No user video/analysis history changed, verified
against the pre-test SHA-256 values. Test APK and task-generated temporary files
are removed after evidence capture; MainActivity is reopened.
