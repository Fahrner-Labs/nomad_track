---
title: Design review
summary: How the Design Consultant gets NomadTrack screenshot goldens and reviews UI changes against them.
status: living
date: 2026-12-11
---

# Design review

What the design is checked against: [PRODUCT.md](../../PRODUCT.md) (users, purpose, principles, accessibility) and
[DESIGN.md](../../DESIGN.md) (tokens, direction, and the decisions with their status: fixed, reopened, open). A
**fixed** decision is not a finding; a **reopened** one is reviewed against the proposal on its ticket. This file keeps
only the project's review rules: where the material comes from and what to look at.

NomadTrack renders its main screens on the JVM with Roborazzi and Robolectric, so a UI change ships with
screenshots a reviewer can open without a device. The review gate uses its default stages: Staff Engineer, then the
Design Consultant for issues labelled `ui`, then the owner. Nothing in the gate configuration is NomadTrack-specific.

## Design contract

- Screen register: [docs/design/screens.md](../design/screens.md) - one row per screen, dialog, sheet and state.
- Kit (shared components, names as in code): [docs/design/components.md](../design/components.md); the gate check
  that fails on raw platform components in screens: `verifyNomadKitUsage` in `./gradlew gate` (`NomadButtonTest`,
  `ScreenKitCheck`).
- Mappings from mockup to code: [docs/design/icons.md](../design/icons.md) (Material to Lucide).
- Fidelity captures of the running app (including a scrolled state of each top-level screen: Today, Trips, Visas):
  the QA Engineer's device pass through `pc-device-qa` on the Android test device ([qa.md](qa.md)), attached to the
  issue. Goldens and previews are not fidelity material.

## Where the goldens are

`androidApp/src/test/screenshots/` holds one committed PNG per screen and theme:

| File | Screen |
|---|---|
| `overview_light.png`, `overview_dark.png` | Today / Overview |
| `stays_light.png`, `stays_dark.png` | Stays list |
| `stays_*` | Stays list states (default, attention, attention-empty, empty, loading, long) in en and de at 1.0x and 2.0x font, light and dark (FAH-721) |
| `stay_detail_*`, `stay_edit_*` | Stay detail (default, no attachments, low confidence) and edit mode in en and de at 1.0x and 2.0x font, light and dark (FAH-721) |
| `country_search_*`, `options_sheet_*` | Country search sheet (matches, no matches) and the kit option/evidence picker sheet in en and de at 1.0x and 2.0x font, light and dark (FAH-721) |
| `visas_*`, `visa_*` | Visas list states and visa detail/editor in en and de at 1.0x and 2.0x font, light and dark (FAH-722) |
| `stats_light.png`, `stats_dark.png` | Stats |
| `profile_*`, `document_*` | Profile and personal document detail/editor in en and de at 1.0x and 2.0x font, light and dark (FAH-722) |
| `settings_*`, `rules_*`, `applock_*`, `reminders_*` | Settings (default, attention), Rules, App lock (default, off) and Reminders and warnings in en and de at 1.0x and 2.0x font, light and dark (FAH-724) |
| `numeric_selector_*`, `relock_picker_*`, `pdf_language_*`, `handoff_*` | Numeric warning-lead selector, re-lock timeout and PDF language option sheets, and the system picker handoff (ZIP default and cancelled, PDF default) in en and de at 1.0x and 2.0x font, light and dark (FAH-724) |
| `country_badge_light.png`, `country_badge_dark.png` | Country badge component (three sizes, neutral fallback) |
| `restore_*` | Restore flow and onboarding welcome choices: every state in en and de at default and 200 % font scale, light and dark (FAH-702) |
| `permission_*` | First-stay setup (no permission on entry, current-location, manual pick, denied) and guided tracking setup (intro, background rationale, battery, notifications, done) in en and de, light and dark (FAH-703) |
| `trips_*`, `trip_*` | Trips list (default, calm, over, overlap, no-data, empty, loading) and trip editor (default, ok, over, overlap, no-data, draft, edit) in en and de at 1.0x and 2.0x font, light and dark (FAH-723) |

They are rendered with `OverviewSampleData` and `ScreenshotSampleData` — the sample countries, dates, visas and
documents the debug build seeds — at 411 × 891 dp, 420 dpi, English, light and dark `NomadTrackTheme`. The sample
"today" is fixed, so the images never drift between days.

## Recording platform

**The reference platform is Linux**, the platform CI runs on (`ubuntu-latest` in
`.github/workflows/check.yml`). Robolectric renders text with native libraries, so the same UI can produce slightly
different pixels on Windows or macOS. The committed PNGs must be the Linux render; a golden recorded on another
operating system must not be committed, because `verifyRoborazziDebug` will fail in CI (and in `./gradlew gate`)
even when the UI did not change.

Record and re-record on Linux:

```sh
./gradlew :androidApp:recordRoborazziDebug
```

A checkout on the owner's Windows machine cannot record the reference images from PowerShell with a Windows JDK.
The route verified in FAH-616 is to hand the recording to a Paperclip agent: its workspace is Linux, it runs the
command above, and the re-recorded PNGs come back to the pull request to commit. The committed goldens verify
against a fresh Linux render (`verifyRoborazziDebug` passes), so a Linux re-record is safe to commit.

## Getting them for a review

1. Open the pull request. An intentional UI change includes the re-recorded PNGs in the diff; on GitHub, the
   "Files changed" tab renders the new images. That is the normal path.
2. If the images are not in the diff, check out the pull request's branch and either open the files in
   `androidApp/src/test/screenshots/` or run:

   ```sh
   ./gradlew :androidApp:collectScreenshotGoldens
   ```

   It writes `androidApp/build/screenshots/nomadtrack-screenshots.zip`; attach that archive to the review.

The engineer records on Linux with:

```sh
./gradlew :androidApp:recordRoborazziDebug
```

`./gradlew gate` (and CI) runs `:androidApp:verifyRoborazziDebug`, which fails on any pixel change. A deliberate
change re-records and commits the PNGs in the same pull request; an accidental one turns the gate red. When
verification fails after a recording, check which platform recorded it ([Recording platform](#recording-platform))
before changing the UI.

To see what moved on an existing pull request, run `./gradlew :androidApp:compareRoborazziDebug`. The diff images
(`*_compare.png`) and the HTML report land under `androidApp/build/outputs/roborazzi/` and
`androidApp/build/reports/roborazzi/` (the report entry point is `index.html` below that directory).

## Kit rule

Screens draw only with the kit: `NomadButton` (never raw `Button`, `FilledTonalButton`,
`OutlinedButton`, `TextButton`, `FloatingActionButton` or `ExtendedFloatingActionButton`), `ScreenHeader`
(never `TopAppBar`, `LargeTopAppBar` or `CenterAlignedTopAppBar`), `NomadIcons`/`NomadIcon` (never
`Icons.*` from `material-icons-extended`), `NomadNavigationBar` (never `NavigationBarItem`) and
`NomadDialog` (never raw `AlertDialog`). `verifyNomadKitUsage` in `./gradlew gate` fails on any of these
in app UI and feature code and prints the file, line and kit component to use; the allow-list is the kit
files `NomadButton.kt`, `ScreenHeader.kt`, `NomadNavigationBar.kt` and `NomadDialog.kt` themselves. A UI
pull request review checks the kit rule.

## What to look at

- Wording: it uses the glossary's terms and matches the German resources (the goldens are English; check
  `androidApp/src/main/res/values-de` for the German counterpart when the change adds a string).
- Layout and hierarchy: alignment, spacing, truncation, and that the primary action stays visible at the top of the
  scroll.
- Light and dark: contrast and container colours in both files. A change that only reads well in one theme is a
  finding.
- State coverage: the goldens show the seeded populated state. Empty, loading and error states are worth naming in
  the review even when no golden covers them.

## Limits

Roborazzi renders the Compose tree, not a device: map tiles (MapLibre) and camera/photo pickers do not appear, and
platform chrome (system bars, keyboards) is absent. Treat the goldens as a design review of the app's own UI, and
send anything that needs real hardware to the QA Engineer.

## Adding a screen

Add its UI state to `ScreenshotSampleData`, a test method for each theme in `ScreenScreenshotTest`, then
`./gradlew :androidApp:recordRoborazziDebug` on Linux (see [Recording platform](#recording-platform)) and commit the
new PNGs. The gate will fail until the goldens exist.
