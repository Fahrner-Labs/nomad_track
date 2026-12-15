---
title: Screen register
summary: Every screen of the RC build (FAH-700 inventory), its approved mockup or "none", and where it stands.
status: living
date: 2026-12-15
---

# Screen register

One row per screen of the FAH-700 inventory (88 rows; many rows are states or sub-flows of a screen). A screen without
an approved mockup cannot reach design review as "built to the design": it is built from the kit
([components.md](components.md)) and its own frame is made first. Keep this file current in the pull request that adds,
removes or redesigns a screen.

**Status values:** `approved` (an owner-approved mockup exists), `kit, awaiting approval` (the pattern is drawn in the
FAH-706 kit mockup, `docs/design/FAH-706/mockup.html`; approval is open), `companion issue` (the frame is made in FAH-707),
`needs frame` (no mockup yet), `not reachable`.

Mockups: FAH-658 (`docs/design/FAH-658/mockup.html`), FAH-690 (`docs/design/FAH-690/mockup.html`), FAH-706 (the kit),
FAH-707 (companion frames: Visas, What-If, Settings, Stays).

| # | Screen | Mockup | Status |
|---|---|---|---|
| 1 | Onboarding: Welcome | FAH-690 `welcome` | approved |
| 2 | Onboarding: Location while app is open (permission page) | none (kit: button, header) | needs frame |
| 3 | Onboarding: Location in background (permission page) | none (kit: button, header) | needs frame |
| 4 | Onboarding: Notifications (permission page) | none (kit: button, header) | needs frame |
| 5 | Onboarding: Battery optimization (recommended page) | none (kit: button, header) | needs frame |
| 6 | Onboarding: Starting country / baseline — waiting state | none (kit: form, button) | needs frame |
| 7 | Onboarding baseline — Resolving / Resolved / Confirmed / Failed / Skipped | none | needs frame |
| 8 | Today / Overview — all scenario states | FAH-658 `today`, `r7-*`, forecast sheets | approved |
| 9 | Today — loading skeleton | FAH-706 `states` loading | kit, awaiting approval |
| 10 | Today — Add stay sheet | FAH-706 `sheet` | kit, awaiting approval |
| 11 | Today — gap rows / recent stays / documents / visa prompt / backup notice / weak-days row | FAH-658 `today` | approved |
| 12 | Stays list | FAH-707 Stays frame | companion issue |
| 13 | Stays list — loading skeleton | FAH-706 `states` loading | kit, awaiting approval |
| 14 | Add stay sheet (from Stays FAB / Country detail) | FAH-706 `sheet` | kit, awaiting approval |
| 15 | CountrySearchSheet (incl. search, selected check) | FAH-706 `dialog` country | kit, awaiting approval |
| 16 | CountrySearchSheet — no matches | FAH-706 `dialog` country-empty | kit, awaiting approval |
| 17 | DatePickerDialog (single) | FAH-706 `dialog` date | kit, awaiting approval |
| 18 | DatePickerDialog (range) | none (range picker not drawn; single date only) | needs frame |
| 19 | OptionsBottomSheet (generic single-choice) | FAH-706 `dialog` option | kit, awaiting approval |
| 20 | Stay detail | FAH-706 `detail` (stay content in the build ticket) | kit, awaiting approval |
| 21 | Stay detail — edit mode | FAH-706 `form` | kit, awaiting approval |
| 22 | Stay detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval |
| 23 | Stay detail — split-stay date dialog | FAH-706 `dialog` date | kit, awaiting approval |
| 24 | Stay detail — Crossing dates dialog | none (content dialog, uses NomadDialog) | needs frame |
| 25 | Stay detail — Day-by-day breakdown dialog | none (content dialog, uses NomadDialog) | needs frame |
| 26 | Stay detail — Merge confirmation dialog | FAH-706 `dialog` confirm | kit, awaiting approval |
| 27 | Stay detail — evidence kind picker (`RadioOptionPickerDialog`) | FAH-706 `dialog` option | kit, awaiting approval |
| 28 | Stay detail — evidence delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval |
| 29 | Country detail | FAH-658 `country` | approved |
| 30 | Country detail — empty/loading states | FAH-706 `states` | kit, awaiting approval |
| 31 | Weak days | none (kit: header, rows) | needs frame |
| 32 | Visas list — populated | FAH-658 `visas`, `r6-types`; FAH-707 Visas frame | approved; list structure in FAH-707 |
| 33 | Visas list — empty | FAH-706 `states` empty | kit, awaiting approval |
| 34 | Visas list — loading skeleton | FAH-706 `states` loading | kit, awaiting approval |
| 35 | Single visa detail | FAH-706 `detail` | kit, awaiting approval |
| 36 | Single visa detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval |
| 37 | Single visa detail — attachment kind picker | FAH-706 `dialog` option | kit, awaiting approval |
| 38 | Visa editor — add | FAH-706 `form` | kit, awaiting approval |
| 39 | Visa editor — edit | FAH-706 `form` edit | kit, awaiting approval |
| 40 | Visa editor — validation error | FAH-706 `form` errors | kit, awaiting approval |
| 41 | Profile | FAH-658 `profile` | approved |
| 42 | Profile — loading skeleton | FAH-706 `states` loading | kit, awaiting approval |
| 43 | Profile — home-country picker | FAH-706 `dialog` country | kit, awaiting approval |
| 44 | Profile — tax-year-start picker | FAH-706 `dialog` option | kit, awaiting approval |
| 45 | Personal document detail | FAH-706 `detail` | kit, awaiting approval |
| 46 | Personal document detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval |
| 47 | Personal document editor — add | FAH-706 `form` | kit, awaiting approval |
| 48 | Personal document editor — edit | FAH-706 `form` edit | kit, awaiting approval |
| 49 | Personal document editor — type/country pickers | FAH-706 `dialog` option, country | kit, awaiting approval |
| 50 | Trips list — populated | FAH-658 `trips` | approved |
| 51 | Trips list — empty | FAH-706 `states` empty | kit, awaiting approval |
| 52 | Trips list — loading | FAH-706 `states` loading | kit, awaiting approval |
| 53 | Planned trip editor — add | FAH-706 `form` | kit, awaiting approval |
| 54 | Planned trip editor — edit (“Edit Trip”) | FAH-706 `form` edit | kit, awaiting approval |
| 55 | Planned trip editor — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval |
| 56 | Planned trip editor — graduate card / confirm | none | needs frame |
| 57 | What-If — populated | FAH-707 What-If frame | companion issue |
| 58 | What-If — empty | FAH-707 What-If frame | companion issue |
| 59 | What-If — trip editor sheet, add | FAH-706 `sheet` | kit, awaiting approval |
| 60 | What-If — trip editor sheet, edit | FAH-706 `sheet` | kit, awaiting approval |
| 61 | What-If — conflict panel / remove-with-attachments confirm | none (conflict panel); FAH-706 `dialog` destructive for remove | needs frame |
| 62 | Statistics — full | FAH-658 `stats` | approved |
| 63 | Statistics — little data | FAH-658 `r2-stats-data` | approved |
| 64 | Statistics — empty | FAH-658 `stats` + FAH-706 `states` empty | approved |
| 65 | Statistics — loading | FAH-706 `states` loading | kit, awaiting approval |
| 66 | Settings | FAH-658 `settings`; FAH-707 Settings frame | approved; regroup in FAH-707 |
| 67 | Settings — Reminders and warnings | FAH-658 `reminders` | approved |
| 68 | Settings — NumericSelector sheet (warning leads) | styleguide numeric selector (variant A) | approved |
| 69 | Settings — app lock toggle / device-auth confirmation | none (system device-auth) | needs frame |
| 70 | Settings — re-lock timeout picker | FAH-706 `dialog` option | kit, awaiting approval |
| 71 | Lock screen / biometric unlock screen | none | needs frame |
| 72 | Settings — Delete all data confirm | FAH-706 `dialog` destructive (no type-to-confirm in the app) | kit, awaiting approval |
| 73 | Settings — Auto-backup toggle / interval NumericSelector / folder tree picker | none (kit: option, handoff) | needs frame |
| 74 | Settings — PDF export language sheet | FAH-706 `dialog` option | kit, awaiting approval |
| 75 | Settings — PDF/CSV system create-document picker | FAH-706 `dialog` handoff | kit, awaiting approval |
| 76 | Settings — Backup to ZIP system picker | FAH-706 `dialog` handoff | kit, awaiting approval |
| 77 | Settings — Check a backup system picker / dialog / errors | FAH-690 `summary`, `problem` | approved |
| 78 | Settings — Restore from backup system picker / confirm dialog | FAH-690 `summary`, `done` | approved |
| 79 | Settings — Backup-check in-progress / restore inspecting transient states | FAH-690 `summary` checking, restoring | approved |
| 80 | Settings — Tracking health | FAH-707 merged Tracking health frame | companion issue |
| 81 | Settings — Diagnostics / Recent pings (empty) | none | needs frame |
| 82 | Diagnostics — populated pings | none | needs frame |
| 83 | Settings — Share diagnostic logs | none (kit: handoff) | needs frame |
| 84 | Settings — About & legal / open-source licences | none | needs frame |
| 85 | Avatar menu dropdown | none (menu pattern in `header` pushed-menu is an overflow menu, not the avatar menu) | needs frame |
| 86 | Map | none (no entry point in the build) | not reachable |
| 87 | Share receiver — empty | none | needs frame |
| 88 | Share receiver — loading / ready / failed / no-documents states | none | needs frame |
