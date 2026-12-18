---
title: Mockup states
summary: Every state a mockup switch offers, with its status against the build (exists, new in this design, unverified).
status: living
date: 2026-12-15
---

# Mockup states

What each mockup switch offers, so nobody has to find out by trial and error which states the app really has. The
mockup HTML shows only the entries below; a state that is **new in this design** carries a visible NEW badge in the
toolbar and on the frame. Checked against the code on 2026-12-15 (branch of FAH-707, based on `main` after FAH-706).

**Statuses**

- `exists`: the build has this state. The source is the composable or route, and the debug scenario key from
  [qa.md](../agents/qa.md) when one reaches it.
- `new in this design`: the build does not have it. The line says why it is needed.
- `unreachable in the build`: the build has it, but no scenario or path reaches it (reason from the FAH-700 inventory).
  No switch entry has this status today; such states are left out of the mockup.
- `unverified`: not checked against the code; the line says what was looked at.

A "content case" (longest names, many documents) is a way to fill a screen, not a state; it is listed as `exists`.

**Not in the mockup, but in the build** (checked against the code, left out so the mockup does not grow):
Tracking health has a *Setup incomplete* status for missing permissions and an Evidence integrity section; Settings has
a Troubleshoot section (verbose logging, share logs) that the regrouped design does not place yet; App lock has an
*unavailable* state (`settings_app_lock_unavailable`). The Today (13 scenarios) and Stats states are in FAH-658 and the
FAH-700 inventory and are not repeated here.

**Removed from FAH-707 after this check** (they exist nowhere in the build and nobody proposed them): Visas *error*,
Visas *partial* (no end date: `validUntil` is required by the editor and the model), Backup *empty phone* (the build's
Restore replaces all data on the device, with a confirmation, so the row is always active).

## FAH-707

### `visas`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | Visas tab (sample: US passport, so the Schengen row shows): VisasScreen.kt, loud card and sections by type; debug scenario documents-all-levels. Category order (stay permission, residence, passport, other) is already the build order; Past group, inline Add button and missing FAB are the design, not states. |
| `schengen-citizen` | `new in this design` | Owner decision 2026-12-15: the Schengen 90/180 row shows only when Schengen applies to the user, so it is absent here. Citizenship is derived, never typed: `deriveCitizenships(documents, now)` in `Citizenships.kt` = issuing countries of valid passports and ID cards (a driver's licence or a residence permit proves nothing; an expired passport drops out). The row is hidden when `isSchengenExempt(citizenships)` is true, i.e. a valid passport or ID of an EU, EEA or Swiss state (the build's list, which includes EU states outside Schengen). Sample: German passport and ID. The build's Visas tab has no Schengen row at all today; the same value already gates the Today Schengen card (`OverviewViewModel`: `schengenApplies = !isSchengenExempt`) and the trip projections. |
| `schengen-unknown` | `new in this design` | No valid passport or ID card on file, so citizenship is unknown (empty set). The build treats that as Schengen applies (`schengenApplies = !isSchengenExempt(emptySet) = true`), so the row stays shown; the quiet line asking for a passport or ID card in Profile is new. The `default` frame is the third case: a non-exempt passport (sample: US), row shown, no note. |
| `past-open` | `new in this design` | Past group of FAH-701. The build has no Past group: VisasDocuments.kt has no expired/superseded rule. |
| `only-past` | `new in this design` | Follows from the Past group: every document is past, none active. |
| `expired-here` | `new in this design` | Owner rule 2026-12-15 (expired is a problem only in the country you are in, with no newer document). The build has no in-country rule. |
| `empty` | `exists` | EmptyState with Add visa action (VisasScreen.kt); debug scenario empty. |
| `loading` | `exists` | Skeleton while the flows have not emitted (VisasLoadingContent, isLoading). Transient: no scenario shows it. |
| `long` | `exists` | Content case, not a state: longest realistic names. The list is a LazyColumn. |
| `many` | `exists` | Content case, not a state: 10+ documents. The list is a LazyColumn. |

### `trips`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | Trips tab: PlannerScreen.kt, loud card + rows with projection lines; debug scenario planned-trip-visa-conflict. |
| `calm` | `exists` | Same screen when no projection is loud (state.loud is optional). No debug scenario seeds it. |
| `over` | `exists` | Schengen projection at danger level (TripProjection.Schengen, daysOver). No debug scenario; the mockup values are invented. |
| `overlap` | `new in this design` | Owner decision 2026-12-15: warn and allow saving; overlap visible in the list. The build has no overlap marker or line in the Trips list; it only adjusts overlapping trips in the What-If conflict panel. DAY RULE (confirmed by the owner 2026-12-15): a calendar day inside two trips counts once in every total, and for the country of the trip that starts later (in the What-If the edited trip takes the days). |
| `no-data` | `new in this design` | Wording is new. Checked 2026-12-16: `SimulateTrips` has no minimum number of recorded days; it counts whatever stays exist, so with none the projection is only the trip's own days. The 14-day rule (`TOO_FEW_RECORDED_DAYS`) belongs to the Today forecast (qa.md `little-data`), and `ResidencyProjection.NoData` (`Calculate183Days.kt`) applies only to the Today crossing-date forecast. So there is no "not enough data" block: the state says only this trip is counted. |
| `empty` | `exists` | TripsEmptyState (TripsComponents.kt); debug scenario empty. |
| `loading` | `exists` | TripsLoadingContent when state.isLoading. Transient: no scenario shows it. |

### `trip`

| State | Status | Source or reason |
|---|---|---|
| `default` | `new in this design` | Live projection inside the trip editor is new. Build: PlannedTripEditorScreen.kt has no projection; projections live in WhatIfScreen.kt / ProjectionCard.kt. Near-limit level exists in TripProjection (domain). |
| `ok` | `new in this design` | Same new editor, level normal (levels exist in TripProjection (domain)). |
| `over` | `new in this design` | Same new editor, level danger (levels exist in TripProjection (domain)). |
| `overlap` | `new in this design` | Owner decision 2026-12-15: warn and allow saving. Build: the What-If sheet adjusts overlapping trips (ConflictPanel); PlannedTripEditorScreen shows no overlap. Same day rule as Trips overlap: a day in two trips counts once, for the trip that starts later. |
| `no-data` | `new in this design` | Same as Trips `no-data`: no minimum of recorded days in `SimulateTrips`; the notice says only this trip is counted. |
| `draft` | `new in this design` | Editor before dates are chosen: the build validates on save (validatePlannedTrip) and shows no projection. |

### `settings`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | SettingsScreen.kt today is one long page; the grouped chevron layout is the design. |
| `attention` | `new in this design` | The build shows Tracking on/off with a permissions subtitle (settings_tracking_off_permissions) but no needs-attention row. |
| `delete-row` | `new in this design` | Owner decision 2026-12-15: the Delete all data row (it exists in `SettingsScreen.kt`) is the last row of Data and privacy, danger-toned tile and title; it opens the hold sheet (`delete-all`). |

### `rules`

| State | Status | Source or reason |
|---|---|---|
| `default` | `new in this design` | No Rules screen in the build: only the simplified-projection switch under a Rules section in SettingsScreen.kt; Home country and Tax-year start are in Profile today. |

### `backup`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | Backup, export, Restore and Check a backup rows exist inline in SettingsScreen.kt. The sub-screen and the Last check line are the design. |
| `check-warn` | `new in this design` | A last-check result line on the row does not exist; the build shows the result in a dialog after picking a file. |

### `restore`

Restore from a backup on a phone that has data: a bottom sheet over Backup and export, with a danger button held for 2 s
(component `HoldToConfirmButton`, see [components.md](components.md)). Build tickets: FAH-702 (restore flow) and the
Delete-all-data confirm in `SettingsScreen.kt`; this design changes neither.

| State | Status | Source or reason |
|---|---|---|
| `default` | `new in this design` | Owner decision 2026-12-15: restore replaces local data with a strong warning. The build asks a plain `ConfirmDangerDialog`; the sheet with counts and the held button is new. Counts are sample data. |
| `default` (live) | `new in this design` | On the HTML page the `default` frame is interactive: press and hold fills linearly over N s (2, 3 or 4, default 2), early release runs back in about 250 ms, reduced motion gives one step per second. The snapshots below are stills of that run. See the page toolbar. |
| `hold-1` | `new in this design` | Button held, a third of the 2 s done (fill from left to right). |
| `hold-2` | `new in this design` | Two thirds done. |
| `hold-3` | `new in this design` | Almost complete. |
| `done` | `new in this design` | Hold completed: restore starts, button shows work in progress. |
| `cancelled` | `new in this design` | Released early: fill resets, nothing replaced, a status line says so. |
| `reduced` | `new in this design` | Reduced motion (animator duration scale 0): the fill steps once a second and a counted label replaces the smooth fill. |
| `a11y-confirm` | `new in this design` | TalkBack or switch access: the custom action "Replace all data" on the hold button opens an extra confirm dialog; no hold needed. |

### `delete-all`

Delete all data: the same hold sheet over Settings (the build has the row in `SettingsScreen.kt`, not yet placed in the regrouped
Settings). Component `HoldToConfirmButton`, 2 s. The sheet lists what is erased with sample counts (stays, pings, visas, documents,
attached files, the build's own list from `settings_delete_all_confirm_body`).

| State | Status | Source or reason |
|---|---|---|
| `default` (live) | `new in this design` | The build asks a plain `ConfirmDangerDialog` (`settings_delete_all_confirm_*`, CTA "Delete everything"); the bottom sheet with counts and a held button is new (owner decision 2026-12-15). Interactive on the HTML page like `restore`. |
| `hold-1` | `new in this design` | A third of the 2 s done. |
| `hold-2` | `new in this design` | Two thirds. |
| `hold-3` | `new in this design` | Almost complete. |
| `done` | `new in this design` | Hold completed: "Deleting …". |
| `cancelled` | `new in this design` | Released early: nothing deleted. |
| `reduced` | `new in this design` | Reduced motion: stepped fill and counted label. |
| `a11y-confirm` | `new in this design` | TalkBack or switch access: custom action "Delete all data" opens an extra confirm dialog. |
| `result` | `new in this design` | What the live hold shows about a second after it completes: the app empty (the Visas empty state stands in), with the build's snackbar text "All data deleted" (`settings_delete_all_done`). Illustrative: the build does not define which screen follows. Nothing is deleted in the mockup. |

Open the live page with `mockup.html?screen=delete-all&state=default` (`deleteall` also works); the live-hold strip covers both holds.

### `applock`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | App lock switch with re-lock row when on (settings_app_lock_on, relock row). The sub-screen is the design. |
| `off` | `exists` | App lock switch off (settings_app_lock_off). |

### `health`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | TrackingHealthScreen.kt status Healthy. Reached from Settings; scenarios have tracking off, so Healthy needs live tracking. |
| `attention` | `new in this design` | The build shows Setup incomplete for missing permissions (errorContainer); a battery-restricted status card is new (battery is only a row with Fix today). |
| `off` | `exists` | Status Tracking off (diag_status_tracking_off); every debug scenario runs with tracking off. The build colours it tertiary (warning); the mockup uses danger. |
| `no-pings` | `exists` | Status Waiting for first fix + No pings yet (diag_no_pings_yet); debug scenarios have 0 pings. |

### `stays`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | StaysScreen.kt list (debug sample data); the build has a FAB and no filter. Back arrow, no FAB and the All / Needs attention segmented control (kit component, 12 dp, 48 dp) are the design. |
| `attention` | `new in this design` | Needs-attention filter replaces the Weak days screen (WeakDaysScreen.kt, reached from the Today weak-days row). |
| `attention-empty` | `new in this design` | Empty result of the new filter. WeakDaysScreen.kt has its own empty branch (entries.isEmpty). |
| `empty` | `exists` | EmptyState (`stays_empty_title`) in `StaysScreen.kt`. Debug scenario `empty` (qa.md: it clears stays, pings, visas, documents, planned trips and crossings) leaves the Stays list empty, so it shows this state; also reached after deleting the only stay. |
| `loading` | `exists` | SkeletonList when ListPhase.LOADING (StaysScreen.kt). Transient: no scenario shows it. |
| `long` | `exists` | Content case, not a state: longest country names. |

## FAH-719 group 1 (dialogs and pickers, `docs/design/FAH-719/dialogs.html`)

Checked against the code on 2026-12-16 (branch of FAH-719, based on `main`). No state in this group is new in this design; the frames differ from the build only in look (see the pull request's list of deviations).

### `rangepicker`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | AppDateRangePickerDialog (DatePickerDialogs.kt), both ends chosen, confirm enabled. Skip replaces Cancel when the caller passes onSkip (Stay detail evidence, share receiver). |
| `empty` | `exists` | Nothing chosen: confirm disabled. |
| `start-only` | `exists` | One end chosen: confirm disabled. |

### `crossing`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | CrossingDatesDialog (CrossingsSection.kt), arrival on the departure day. |
| `multi-day` | `exists` | Arrival later than departure. |
| `error` | `exists` | Arrival before departure: inline error, Save disabled. |
| `unknown-country` | `exists` | No from or to country code: "from previous country" / "in next country". |

### `daybreak`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | DayBreakdownDialog (DayByDayEvidenceSection.kt), band HIGH. |
| `verified`, `medium`, `low` | `exists` | The other StayConfidence bands; Low adds the strengthen hint. The build shows the date as ISO text (`day.date.toString()`); the frame shows a formatted date. |

### `graduate`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | GraduationCard (PlannedTripEditorScreen.kt) with 3 confirmations. |
| `one` | `exists` | Plural "one". |
| `busy` | `exists` | GraduationCard(busy = evidenceBusy). The label while busy is not checked in the code; the frame keeps the label and shows a spinner (kit rule). |
| `confirm` | `exists` | Confirm dialog (planner_graduate_confirm_*). |

### `interval`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | NumericSelector, Ruler mode (90 values, SettingsScreen.kt), value 7. |
| `changed` | `exists` | Value changed; the Was row compares with the stored value. |

### `autofolder`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | Folder chosen with OpenDocumentTree (NomadTrackNavHost.kt). |
| `folder-none` | `exists` | Auto-backup on, no folder yet. |

## FAH-719 group 2 (lock and share, `docs/design/FAH-719/lock-share.html`)

Checked against the code on 2026-12-18 (branch of FAH-719, based on `main` after #66 and #69). No state is new in this design.

### `lock`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | LockScreen.kt: lock icon, "Locked", subtitle, Unlock button. |
| `prompt` | `exists` | Unlock opens the Android BiometricPrompt (`lock_prompt_title`, `lock_prompt_confirm_title`). System UI: the frame shows a marked placeholder with the two strings the app supplies. |

### `applocksetup`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | `settings_app_lock_unavailable`: no screen lock on the device, the switch stays off. |

### `logs`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | Troubleshoot rows of SettingsScreen.kt; Share diagnostic logs hands the file to the Android share sheet (DiagnosticLogSharing.kt). Where these rows sit in the regrouped Settings is not decided. |
| `no-logs` | `exists` | No log file: a system Toast with `diag_no_logs`. |

### `share`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | ShareReceiverState.Ready, target Stay, with suggestions (ShareReceiverScreen.kt). |
| `loading` | `exists` | ShareReceiverState.Loading. |
| `empty` | `exists` | ShareReceiverState.Empty. |
| `failed` | `exists` | ShareReceiverState.Failed (message only, no retry in the build). |
| `document` | `exists` | Ready, target Personal document, documents on file. |
| `no-documents` | `exists` | Ready, target Personal document, none on file (NoDocumentsState). |
| `busy` | `exists` | Ready with busy = true: Attach loads, the rest is disabled. |

## FAH-719 group 3 (About and avatar menu, `docs/design/FAH-719/about-menu.html`)

Checked against the code on 2026-12-18 (`AboutScreen.kt`, `LegalLinks.kt`, `AccountAvatarAction.kt`). No state is new in this design.

### `about`

| State | Status | Source or reason |
|---|---|---|
| `default` | `exists` | AboutScreen.kt: version, disclaimer, Legal links (privacy policy, legal notice), open-source list (`OPEN_SOURCE_COMPONENTS`) with the Lucide ISC and Feather MIT notice and the circle-flags MIT notice. The page scrolls; the frame is drawn at full length. The two legal URLs are placeholders in the build (example.com, release TODO). |

### `avatarmenu`

| State | Status | Source or reason |
|---|---|---|
| `default` | `new in this design` | Owner decision 2026-12-18 (option B): the 48 dp avatar opens a kit bottom sheet (name, home country, Profile and Settings rows with a one-line description) instead of the dropdown in AccountAvatarAction.kt. The build changes on RC3. The screen behind the scrim is a placeholder. |

## FAH-706 (component kit)

### `icons`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `mockup19` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `tile` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `status` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `button`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `icon` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `sizes` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `placement` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `placement-b` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `header`

| State | Status | Source or reason |
|---|---|---|
| `top` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `top-long` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `pushed` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `pushed-actions` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `pushed-long` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `pushed-menu` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `nav`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `trips` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `badge-warning` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `badge-danger` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `detail`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `warning` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `danger` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `loading` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `not-found` | `new in this design` | No not-found branch found in the detail screens (grep NotFound/not_found returned only NumericSelector). |
| `no-attachments` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `long` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `form`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `edit` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `errors` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `saving` | `exists` | PlannedTripEditorScreen.kt has SaveResult.Saving. |

### `sheet`

| State | Status | Source or reason |
|---|---|---|
| `default` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `still-here` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `errors` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `saving` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `dialog`

| State | Status | Source or reason |
|---|---|---|
| `confirm` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `destructive` | `exists` | ConfirmDangerDialog.kt. |
| `destructive-long` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `date` | `exists` | DatePickerDialogs.kt. |
| `country` | `exists` | CountrySearchSheet.kt. |
| `country-empty` | `exists` | CountrySearchSheet no-matches state, captured in FAH-700 (row 16). |
| `option` | `exists` | OptionsBottomSheet.kt and RadioOptionPickerDialog.kt. |
| `handoff` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `handoff-cancelled` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |

### `states`

| State | Status | Source or reason |
|---|---|---|
| `empty` | `exists` | EmptyState.kt component; used by Visas, Trips and Stays. |
| `empty-inline` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `loading` | `exists` | SkeletonList.kt and ListPhase.kt (skeleton with grace period). |
| `loading-job` | `unverified` | Kit pattern or component variant, not checked against the code in this pass. |
| `error` | `new in this design` | No error-state component in ui/components; StatusBanner is the nearest. Looked at the component list only. |
| `error-inline` | `new in this design` | No inline error component found in ui/components (StatusBanner is the nearest). Looked at the component list only. |


## FAH-719 group 4 (onboarding permission pages and baseline, `docs/design/FAH-719/onboarding.html`)

Checked against the code and strings on 2026-12-18 (`TrackingSetupScreen.kt`, `TrackingSetupFlow.kt`, `OnboardingBaselineScreen.kt`, `strings_onboarding.xml`). Draws only what FAH-703 decided (permission moments, brief approved, PR #64 merged): first launch asks nothing; location is requested only by Use my current location or by Turn on tracking; notifications at the end of the setup. No state is new in this design.

### `setup` (rows 2 to 5, guided tracking setup)

| State | Status | Source or reason |
|---|---|---|
| `intro` | `exists` | `TrackingSetupStep.Intro`: reason first, Turn on tracking, Not now. |
| `foreground-denied` | `exists` | `ForegroundDenied`, can ask again: Try again. |
| `foreground-blocked` | `exists` | `ForegroundDenied` with `foregroundPermanentlyDenied`: Open app settings. |
| `background` | `exists` | `Background`: rationale, Allow in background. |
| `background-denied` / `background-blocked` | `exists` | `BackgroundDenied`, retry or app settings. |
| `battery` / `battery-allowed` | `exists` | `Battery`, optional; already-exempt variant offers Continue only. |
| `notifications` | `exists` | `Notifications`, asked at the end. |
| `done` / `done-clean` | `exists` | `Done` with follow-up notes for battery on and notifications off, or without. |

### `baseline` (rows 6 and 7, starting country)

| State | Status | Source or reason |
|---|---|---|
| `idle`, `denied`, `blocked` | `exists` | `BaselineResolveState.Idle`; `blocked` adds Open app settings. |
| `resolving`, `resolved`, `confirmed`, `skipped` | `exists` | `BaselineResolveState` cases. |
| `error-location`, `error-country`, `error-save` | `exists` | `Failed` with the three message strings. |
