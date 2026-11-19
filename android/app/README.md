# App code map (`app/src/main/java/com/paperweed/weedscanner/`)

| Folder | What is in it | Start with |
|---|---|---|
| (top) | `MainActivity` (app start, camera app hand-off, GPS, opening/sharing files), `AppViewModel` (what screens show and every change to saved data), `BackgroundAnalysis.kt` (`AnalysisRunner` + `AnalysisService`: detection keeps running in the background with a progress notification and Stop) and shared types split by topic: `AppModels.kt` (`RowMetadata`, `SavedRowVideo`, `SavedAnalysisRecord`), `AnalysisModels.kt` (`AnalysisState`, `AnalysisResult`, `WeedRecord`, `ScanQuality`, herbicide references), `CameraModels.kt` (lens, field-of-view presets, recording modes) and `Formatting.kt` (shown number/time formats) | `MainActivity.kt`, `AppViewModel.kt` |
| `data/` | Everything the app saves. Room database `viweed.db` (tables videos, drives, weeds, info), settings, one-time import of older saves | `ViWeedStorage.kt` (the only entry point), `StorageTables.kt`, `AppSettings.kt` |
| `reference/` | Reference files from `shared/reference-data` (products, vineyard checks, herbicide matrix, summaries) and the label logic on top of them | `ReferenceData.kt` (loads each file once) |
| `guidance/` | What the app tells the grower: grower answers, result wording, cover target, vineyard-check matching | `GrowerContext.kt`, `ResultWording.kt` |
| `measure/` | Area, tilt, paper reference, field of view, units, under-vine lines, per-drive weed summary | `GroundReference.kt`, `UnderVineZone.kt` |
| `capture/` | Recording helpers: GPS, location labels | `RecordingGps.kt` |
| `ml/` | Detection pipeline: frame reading, model, tracking/counting, sizes, motion height | `VideoFrameAnalyzer.kt` |
| `ui/` | Screens (Jetpack Compose) and the design standard (`AppStyle.kt`, see `/DESIGN.md`). Setup pages are split by topic: `SetupScreens.kt` (pages), `CameraCheck.kt`, `TiltFields.kt`, `SetupFields.kt`, `SetupGuide.kt`. Fixed screen text (titles, buttons, labels, short notes) lives in `res/values/strings.xml` and is read with `stringResource`; sentences built from results stay in their wording files (`ResultWording`, guidance copy). New screen text goes in strings.xml. | `WeedScannerApp.kt` |

Rules that keep this easy to fix:
- Screens never read files or the database directly: saves go through `ViWeedStorage`, reference files through `ReferenceData`.
- A database change raises the version in `ViWeedDatabase.kt`, adds a migration and keeps the exported layout in `app/schemas/`.
- Reference files are review-fingerprinted; reviewed text is never edited by hand.
