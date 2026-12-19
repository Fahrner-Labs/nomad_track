---
title: Screen register
summary: Every screen of the RC build (FAH-700 inventory), its approved mockup or "none", and where it stands.
status: living
date: 2026-12-16
---

# Screen register

One row per screen of the FAH-700 inventory (rows 1 to 88; many are states or sub-flows of a screen), plus rows 89 to 93 for screens the redesign adds. A screen without
an approved mockup cannot reach design review as "built to the design": it is built from the kit
([components.md](components.md)) and its own frame is made first. Keep this file current in the pull request that adds,
removes or redesigns a screen.

**Status values:** `approved` (an owner-approved mockup exists), `kit, awaiting approval` (the pattern is drawn in the
FAH-706 kit mockup, `docs/design/FAH-706/mockup.html`; approval is open), `companion issue` (the frame is made in FAH-707),
`needs frame` (no mockup yet), `not reachable`.
FAH-707 added three: `drawn, awaiting merge` (the frame is in pull request #56 with the owner's decisions applied; it becomes `approved` when the pull request is merged), `merged into <screen>` (the screen no longer exists: its content moved) and `removed` (the screen is gone).

**Navigation:** the bottom tab bar belongs only to the Home pager tabs (Today, Trips, Visas). Every pushed screen hides it, including Statistics, Country detail, Profile and Reminders and warnings, whose older FAH-658 frames still draw the bar (Design Consultant decision, FAH-744). The older FAH-658 `settings` frame is superseded by FAH-707 `settings` (no bar).

Mockups: FAH-658 (`docs/design/FAH-658/mockup.html`), FAH-690 (`docs/design/FAH-690/mockup.html`), FAH-706 (the kit),
FAH-707 (`docs/design/FAH-707/mockup.html`, screens `visas`, `trips`, `trip`, `settings`, `rules`, `backup`, `restore`, `delete-all`, `applock`, `health`, `stays`; states in [states.md](states.md)).

| # | Screen | Mockup | Status |
|---|---|---|---|
| 1 | Onboarding: Welcome | FAH-690 `welcome` | approved |
| 2 | Onboarding: Location while app is open (permission page) | FAH-719 `onboarding.html` `setup` states `intro`, `foreground-denied`, `foreground-blocked` | approved |
| 3 | Onboarding: Location in background (permission page) | FAH-719 `onboarding.html` `setup` states `background`, `background-denied`, `background-blocked` | approved |
| 4 | Onboarding: Notifications (permission page) | FAH-719 `onboarding.html` `setup` state `notifications` | approved |
| 5 | Onboarding: Battery optimization (recommended page) | FAH-719 `onboarding.html` `setup` states `battery`, `battery-allowed` | approved |
| 6 | Onboarding: Starting country / baseline — waiting state | FAH-719 `onboarding.html` `baseline` states `idle`, `denied`, `blocked` | approved |
| 7 | Onboarding baseline — Resolving / Resolved / Confirmed / Failed / Skipped | FAH-719 `onboarding.html` `baseline` states `resolving`, `resolved`, `confirmed`, `skipped`, `error-*` | approved |
| 8 | Today / Overview — all scenario states | FAH-658 `today`, `r7-*`, forecast sheets | approved; built on the kit |
| 9 | Today — loading skeleton | FAH-706 `states` loading | kit, awaiting approval; built on the kit |
| 10 | Today — Add stay sheet | FAH-706 `sheet` | kit, awaiting approval; built on the kit |
| 11 | Today — gap rows / recent stays / documents / visa prompt / backup notice / weak-days row (the row opens the Stays "Needs attention" filter) | FAH-658 `today` | approved; built on the kit |
| 12 | Stays list | FAH-707 `stays` (default, attention, empty, loading, long) | approved; built in FAH-721 |
| 13 | Stays list — loading skeleton | FAH-707 `stays` loading | approved; built in FAH-721 |
| 14 | Add stay sheet (from the Stays header action "Add stay" / Country detail; the FAB is removed) | FAH-706 `sheet` | kit, awaiting approval; built on the kit |
| 15 | CountrySearchSheet (incl. search, selected check) | FAH-706 `dialog` country | kit, awaiting approval; built in FAH-721 |
| 16 | CountrySearchSheet — no matches | FAH-706 `dialog` country-empty | kit, awaiting approval; built in FAH-721 |
| 17 | DatePickerDialog (single) | FAH-706 `dialog` date | kit, awaiting approval; built in FAH-721 |
| 18 | DatePickerDialog (range) | FAH-719 `dialogs.html` `rangepicker` (default, empty, start-only) | approved |
| 19 | OptionsBottomSheet (generic single-choice) | FAH-706 `dialog` option | kit, awaiting approval; built in FAH-721 |
| 20 | Stay detail | FAH-706 `detail` (stay content in the build ticket) | kit, awaiting approval; built in FAH-721 |
| 21 | Stay detail — edit mode | FAH-706 `form` | kit, awaiting approval; built in FAH-721 |
| 22 | Stay detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval; built in FAH-721 |
| 23 | Stay detail — split-stay date dialog | FAH-706 `dialog` date | kit, awaiting approval; built in FAH-721 |
| 24 | Stay detail — Crossing dates dialog | FAH-719 `dialogs.html` `crossing` (default, multi-day, error, unknown-country) | approved; built in FAH-721 |
| 25 | Stay detail — Day-by-day breakdown dialog | FAH-719 `dialogs.html` `daybreak` (default, verified, medium, low) | approved; built in FAH-721 |
| 26 | Stay detail — Merge confirmation dialog | FAH-706 `dialog` confirm | kit, awaiting approval; built in FAH-721 |
| 27 | Stay detail — evidence kind picker (`RadioOptionPickerDialog`) | FAH-706 `dialog` option | kit, awaiting approval; built in FAH-721 |
| 28 | Stay detail — evidence delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval; built in FAH-721 |
| 29 | Country detail | FAH-658 `country` | approved; built on the kit |
| 30 | Country detail — empty/loading states | FAH-706 `states` | kit, awaiting approval; built on the kit |
| 31 | Weak days (screen) | merged into the Stays list as the "Needs attention" filter: FAH-707 `stays` attention, attention-empty | merged into Stays; built in FAH-721 |
| 32 | Visas list — populated | FAH-707 `visas` default, past-open, only-past, expired-here, long, many; Schengen row: schengen-citizen, schengen-unknown | approved; categories, Schengen row, inline Add and collapsed Past group; built in FAH-722 |
| 33 | Visas list — empty | FAH-707 `visas` empty | approved; built in FAH-722 |
| 34 | Visas list — loading skeleton | FAH-707 `visas` loading | approved; built in FAH-722 |
| 35 | Single visa detail | FAH-706 `detail` | kit, awaiting approval; built in FAH-722 |
| 36 | Single visa detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval; built in FAH-722 |
| 37 | Single visa detail — attachment kind picker | FAH-706 `dialog` option | kit, awaiting approval; built in FAH-722 |
| 38 | Visa editor — add | FAH-706 `form` | kit, awaiting approval; built in FAH-722 |
| 39 | Visa editor — edit | FAH-706 `form` edit | kit, awaiting approval; built in FAH-722 |
| 40 | Visa editor — validation error | FAH-706 `form` errors | kit, awaiting approval; built in FAH-722 |
| 41 | Profile | FAH-658 `profile` (keeps the card and "Your proof"; Home country and Tax-year start moved to Rules, FAH-707 `rules`) | approved; Home country and Tax-year start moved; built in FAH-722 |
| 42 | Profile — loading skeleton | FAH-706 `states` loading | kit, awaiting approval; built in FAH-722 |
| 43 | Profile — home-country picker (now from Rules) | FAH-706 `dialog` country; row in FAH-707 `rules` | kit, awaiting approval; opened from Rules |
| 44 | Profile — tax-year-start picker (now from Rules) | FAH-706 `dialog` option; row in FAH-707 `rules` | kit, awaiting approval; opened from Rules |
| 45 | Personal document detail | FAH-706 `detail` | kit, awaiting approval; built in FAH-722 |
| 46 | Personal document detail — delete confirm | FAH-706 `dialog` destructive | kit, awaiting approval; built in FAH-722 |
| 47 | Personal document editor — add | FAH-706 `form` | kit, awaiting approval; built in FAH-722 |
| 48 | Personal document editor — edit | FAH-706 `form` edit | kit, awaiting approval; built in FAH-722 |
| 49 | Personal document editor — type/country pickers | FAH-706 `dialog` option, country | kit, awaiting approval; built in FAH-722 |
| 50 | Trips list — populated | FAH-707 `trips` (default, calm, over, overlap, no-data) | approved; overlap marker, add button under the header; built in FAH-723 |
| 51 | Trips list — empty | FAH-707 `trips` empty | approved; built in FAH-723 |
| 52 | Trips list — loading | FAH-707 `trips` loading | approved; built in FAH-723 |
| 53 | Planned trip editor — add | FAH-707 `trip` (live projection: default, ok, over, overlap, no-data, draft) | approved; replaces the FAH-706 form for this screen; built in FAH-723 |
| 54 | Planned trip editor — edit (“Edit Trip”) | FAH-707 `trip` (same editor, filled) | approved; built in FAH-723 |
| 55 | Planned trip editor — delete confirm | FAH-706 `dialog` destructive | approved; built in FAH-723 |
| 56 | Planned trip editor — graduate card / confirm | FAH-719 `dialogs.html` `graduate` (default, one, busy, confirm) | approved |
| 57 | What-If — populated (screen) | none: the projection is live in the trip editor, FAH-707 `trip`; planned trips in `trips` | merged into Trips; screen, route and entry point removed in FAH-723 |
| 58 | What-If — empty (screen) | none: Trips empty, FAH-707 `trips` empty | merged into Trips; screen, route and entry point removed in FAH-723 |
| 59 | What-If — trip editor sheet, add | FAH-707 `trip` (draft state is the unsaved "what if") | merged into Trips; sheet removed in FAH-723 |
| 60 | What-If — trip editor sheet, edit | FAH-707 `trip` | merged into Trips; sheet removed in FAH-723 |
| 61 | What-If — conflict panel / remove-with-attachments confirm | Overlap is shown in the Trips list and the editor (FAH-707 `trips` overlap, `trip` overlap); conflict panel gone; remove confirm: FAH-706 `dialog` destructive | merged into Trips; conflict panel removed, overlap shown in list and editor, delete confirm in FAH-723 |
| 62 | Statistics — full | FAH-658 `stats` | approved; built on the kit |
| 63 | Statistics — little data | FAH-658 `r2-stats-data` | approved; built on the kit |
| 64 | Statistics — empty | FAH-658 `stats` + FAH-706 `states` empty | approved; built on the kit |
| 65 | Statistics — loading | FAH-706 `states` loading | kit, awaiting approval; built on the kit |
| 66 | Settings | FAH-658 `settings`; FAH-707 `settings` (default, attention, delete-row) | approved; built in FAH-724 |
| 67 | Settings — Reminders and warnings | FAH-658 `reminders` | approved; built in FAH-724 |
| 68 | Settings — NumericSelector sheet (warning leads) | styleguide numeric selector (variant A) | approved; built in FAH-724 |
| 69 | Settings — app lock toggle / device-auth confirmation | App lock sub-screen: FAH-707 `applock` (default, off); FAH-719 `lock-share.html` `applocksetup` (screen lock missing). The device-auth step is the Android BiometricPrompt (system UI, the app supplies only the two strings); it is shown as a marked placeholder in `lock` state `prompt` | approved |
| 70 | Settings — re-lock timeout picker | FAH-706 `dialog` option | kit, awaiting approval; built in FAH-724 |
| 71 | Lock screen / biometric unlock screen | FAH-719 `lock-share.html` `lock` (default, prompt) | approved |
| 72 | Settings — Delete all data confirm | FAH-707 `delete-all` (hold sheet: default live, hold-1..3, done, cancelled, reduced, a11y-confirm, result); row: `settings` delete-row | drawn, awaiting merge; replaces the plain confirm |
| 73 | Settings — Auto-backup toggle / interval NumericSelector / folder tree picker | FAH-707 `backup` (Auto-backup row); FAH-719 `dialogs.html` `interval` (default, changed) and `autofolder` (default, folder-none); the folder picker itself is the Android system screen, not drawn | approved |
| 74 | Settings — PDF export language sheet | FAH-706 `dialog` option | kit, awaiting approval; built in FAH-724 |
| 75 | Settings — PDF/CSV system create-document picker | FAH-706 `dialog` handoff | kit, awaiting approval; built in FAH-724 |
| 76 | Settings — Backup to ZIP system picker | FAH-706 `dialog` handoff | kit, awaiting approval; built in FAH-724 |
| 77 | Settings — Check a backup system picker / dialog / errors | FAH-690 `summary`, `problem`; FAH-707 `backup` (Backup check row, check-warn) | approved; row in drawn, awaiting merge |
| 78 | Settings — Restore from backup system picker / confirm dialog | FAH-690 `summary`, `done`; FAH-707 `restore` (hold sheet on every phone: default live, hold-1..3, done, cancelled, reduced, a11y-confirm) | approved; hold sheet drawn, awaiting merge |
| 79 | Settings — Backup-check in-progress / restore inspecting transient states | FAH-690 `summary` checking, restoring | approved |
| 80 | Settings — Tracking health | FAH-707 `health` (default, attention, off, no-pings) | drawn, awaiting merge; Recent pings and Stays that need attention moved in |
| 81 | Settings — Diagnostics / Recent pings (empty) | FAH-707 `health` no-pings (Recent pings is a section of Tracking health) | merged into Tracking health |
| 82 | Diagnostics — populated pings | FAH-707 `health` default (Recent pings section, last) | merged into Tracking health |
| 83 | Settings — Share diagnostic logs | FAH-719 `lock-share.html` `logs` (default, no-logs); the Android share sheet is system UI, not drawn | approved |
| 84 | Settings — About & legal / open-source licences | FAH-719 `about-menu.html` `about` (default; carries the Lucide ISC, Feather MIT and circle-flags MIT notices) | approved |
| 85 | Avatar menu (bottom sheet, owner choice 2026-12-18) | FAH-719 `about-menu.html` `avatarmenu` (default; kit sheet from the avatar, replaces the dropdown) | approved |
| 86 | Map | none: no entry point in the build; no Map or What-If icon in the mockup set | removed; Map screen, route, view model and MapLibre dependency removed in FAH-723 |
| 87 | Share receiver — empty | FAH-719 `lock-share.html` `share` (empty) | approved |
| 88 | Share receiver — loading / ready / failed / no-documents states | FAH-719 `lock-share.html` `share` (loading, default, document, no-documents, busy, failed) | approved |
| 89 | Settings — Rules sub-screen (Home country, Tax-year start, 183-day estimate, Schengen) | FAH-707 `rules` | approved; built in FAH-724 |
| 90 | Settings — Backup and export sub-screen (Back up, Check and restore, Export) | FAH-707 `backup` | drawn, awaiting merge; new |
| 91 | Settings — App lock sub-screen | FAH-707 `applock` | approved; built in FAH-724 |
| 92 | Restore with data — hold-to-confirm sheet | FAH-707 `restore` | drawn, awaiting merge; new component `HoldToConfirmButton` |
| 93 | Delete all data — hold-to-confirm sheet and result | FAH-707 `delete-all` | drawn, awaiting merge; new |
