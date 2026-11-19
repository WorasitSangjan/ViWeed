---
name: ViWeed
description: Under-vine weed scanner for growers, used outdoors from an ATV.
colors:
  primary: "#17633D"            # deep green: links, text buttons, selected states
  action: "#237B45"             # mid green: filled action buttons
  text: "#16231B"
  text-muted: "#59665D"         # grey text on white and green pages
  text-muted-guidance: "#4C6170" # grey text on the blue guidance pages
  background: "#F7F9F7"
  surface: "#FFFFFF"
  surface-variant: "#EDF2EE"
  selected-container: "#E1EFE5"
  outline: "#748277"
  outline-variant: "#D4DDD6"
  warning: "#805000"
  warning-container: "#FFF4DE"
  error: "#C43B2F"
  error-container: "#FCEAE7"
  results-container: "#F1F6F2"  # green block: detection results
  guidance-container: "#EDF4FC" # blue block: control guidance
  guidance-ink: "#164C76"       # links and buttons on guidance pages
  composition-grass: "#3B8860"
  composition-broadleaf: "#5187B5"
  video-background: "#000000"
  overlay-surface: "#101410DD"
  zone-line: "#FFC828"
typography:
  screen-title: { fontFamily: "system sans (Roboto)", fontSize: "24sp", fontWeight: 700, lineHeight: "30sp" }
  block-title:  { fontFamily: "system sans (Roboto)", fontSize: "21sp", fontWeight: 700, lineHeight: "27sp" }
  card-title:   { fontFamily: "system sans (Roboto)", fontSize: "17sp", fontWeight: 700, lineHeight: "23sp" }
  primary-button: { fontFamily: "system sans (Roboto)", fontSize: "17sp", fontWeight: 700, lineHeight: "23sp" }
  value:        { fontFamily: "system sans (Roboto)", fontSize: "16sp", fontWeight: 600, lineHeight: "24sp" }
  subheading:   { fontFamily: "system sans (Roboto)", fontSize: "14sp", fontWeight: 700, lineHeight: "20sp" }
  body-strong:  { fontFamily: "system sans (Roboto)", fontSize: "14sp", fontWeight: 600, lineHeight: "20sp" }
  body:         { fontFamily: "system sans (Roboto)", fontSize: "14sp", fontWeight: 400, lineHeight: "20sp" }
  button:       { fontFamily: "system sans (Roboto)", fontSize: "14sp", fontWeight: 700, lineHeight: "18sp" }
  control:      { fontFamily: "system sans (Roboto)", fontSize: "14sp", fontWeight: 600, lineHeight: "18sp" }
  section-label: { fontFamily: "system sans (Roboto)", fontSize: "13sp", fontWeight: 600, lineHeight: "18sp" }
  label:        { fontFamily: "system sans (Roboto)", fontSize: "13sp", fontWeight: 400, lineHeight: "18sp" }
rounded:
  inner: "8dp"
  card: "12dp"
  pill: "50%"
spacing:
  xxs: "2dp"
  xs: "4dp"
  s: "8dp"
  m: "12dp"
  l: "16dp"
  xl: "24dp"
  card-inset: "14dp"
  min-touch: "48dp"
components:
  card:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.card}"
    padding: "12dp 14dp"
  button-primary:
    backgroundColor: "{colors.action}"
    textColor: "{colors.surface}"
    typography: "{typography.primary-button}"
    rounded: "{rounded.card}"
    height: "52dp"
  button-card-action:
    backgroundColor: "{colors.action}"
    textColor: "{colors.surface}"
    typography: "{typography.button}"
    rounded: "{rounded.card}"
    height: "{spacing.min-touch}"
  button-pill:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.primary}"
    typography: "{typography.button}"
    rounded: "{rounded.pill}"
    height: "36dp"
  choice-tile:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.text}"
    rounded: "{rounded.card}"
    padding: "16dp"
  choice-tile-selected:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.surface}"
  segmented-selected:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.surface}"
    typography: "{typography.control}"
    rounded: "{rounded.inner}"
  block-results:
    backgroundColor: "{colors.results-container}"
    rounded: "{rounded.card}"
    padding: "16dp"
  block-guidance:
    backgroundColor: "{colors.guidance-container}"
    rounded: "{rounded.card}"
    padding: "16dp"
---

## Overview

ViWeed is a task tool for vineyard growers: set up the phone on an ATV, record or import a row video, detect weeds,
read the results, then read label-based herbicide references. It is used outdoors in daylight, often with one hand,
by people who are not software users first. The interface is quiet and plain: white cards on a pale green-grey
page, one filled action per screen, numbers that are easy to find. Two tinted blocks mark the two kinds of output:
green for what the video measured, blue for control guidance.

The Android source of truth is `android/app/src/main/java/com/paperweed/weedscanner/ui/AppStyle.kt` (spacing, text
roles, shared components) and `ui/theme/` (colours, type scale). Screens do not set their own sizes, weights, gaps or
corners; `VisualStandardsTest` fails the build's tests when one does.

## Colors

- **Text is black or grey.** Titles and body text use `text`; explanations, labels and dates use the page's muted
  colour. Titles are never coloured.
- **Colour means something.** Deep green (`primary`) is ink for links, text buttons and selected states. Mid green
  (`action`) only fills buttons that do something. Amber (`warning`) means "check before relying on this". Red
  (`error`) means a problem or a destructive action.
- **Each page has one accent.** Setup, capture, video and results pages are green. Guidance pages are blue: their
  links and buttons use `guidance-ink` and their grey text uses `text-muted-guidance`, so nothing grey-green sits on
  a blue surface. The page provides both through `LocalAppLinkColor` and `LocalAppMutedColor`; components read
  `AppLink` and `AppMuted`.
- **Over video**, text and buttons sit on a dark plate (`overlay-surface` or 62% black). Never draw coloured text
  straight on a picture.
- The app ships light only. It is used in sunlight, where a dark theme loses contrast.

## Typography

One family (the system sans) and six sizes: 24, 21, 17, 16, 14, 13. Hierarchy comes from size, then weight, then
colour. Every piece of text takes a role from `AppText`:

| Role | Use |
|---|---|
| `screenTitle` | The page title. One per screen. |
| `blockTitle` | The heading of a tinted block ("Detection results"). |
| `cardTitle` / `itemTitle` | Card titles, step and choice titles. |
| `value` | A name or figure that leads its row (an ingredient in a list). |
| `subheading` | A heading inside a card ("Area to treat"). |
| `bodyStrong` | A status or a topic name in body text. |
| `body` | Sentences, rows, bullets on a card. |
| `label` | Explanations and notes, in the muted colour. |
| `sectionLabel` | Small headings and step lines, in the muted colour. |
| `button`, `control`, `primaryButton` | Text buttons and tabs, segmented options, the full-width action. |

Explanations are plain, not italic. Numbers in result rows use tabular figures. All sizes are `sp`, so the phone's
font-size setting is respected.

## Layout

- Screen: 16dp side gutter, 16dp between blocks (`AppScreen`).
- Card: 14dp side inset, 12dp top and bottom, 12dp between groups (`AppCard`, `NumberedResultCard`).
- Inside a group: 8dp between items, 4dp between lines that belong together, 2dp between a label and its value.
- A tinted block has a 16dp inset and holds white cards 12dp apart.
- More space above a heading than below it; a helper sentence sits 4dp under what it explains.
- "Prepare this video" and the under-vine lines page must fit one phone screen without scrolling.
- Every touch target is at least 48dp high.

## Elevation & Depth

Flat. Cards are separated from the page by a 1dp `outline-variant` border, not by shadow. Tinted blocks are a fill
with no border. Nothing floats except dialogs and drop-down menus, which use the platform's elevation.

## Shapes

- 12dp corners: cards, tiles, tinted blocks, filled buttons, overlay buttons, tab highlights.
- 8dp corners: boxes inside a card (label figures, status chips), pictures, segmented controls.
- Full pill: outlined secondary buttons and the fit chip.

## Components

- **AppPrimaryButton**: the one full-width action on a screen.
- **AppCardActionButton**: the main action of a card in a list ("Detect", "Analysis").
- **AppPillButton**: secondary actions (View, Share, Edit); red outline for Delete.
- **AppChoiceTile**: a whole-tile choice (capture method, detection mode); filled deep green when chosen.
- **AppChoiceButton**: one of a pair of choices as buttons (Auto check / Manual); tinted and outlined when chosen.
- **AppSegmentedChoice**: two or three options for one setting (units, area to treat).
- **AppConfirmDialog**: every yes/no question; a destructive confirm is red.
- **NumberedResultCard**: a white card with a numbered badge, for steps and results that have an order.
- **GuidanceDisclosure**: a fold for detail the grower may skip ("How these were estimated", "Sources and notes").
- **ResultValueRow**: muted label on the left, strong value on the right; a missing value says why when tapped.
- **AppOverlayButton**: Back and Analysis over the detected video.

## Do's and Don'ts

- Do use an `AppText` role and `AppSpace` step; don't write a size, weight, gap or radius in a screen file.
- Do keep one filled button per screen or card; don't fill a second action.
- Do show a warning in amber with words; don't rely on colour alone.
- Do show active ingredients; don't show product names or recommend a product.
- Do give every shown fact a source the grower can open (standard paper sizes excepted).
- Don't colour titles, don't use italics, don't restate a screen title inside its card.
- Don't add a card inside a card; use a tinted box or a divider.
