---
title: QA
summary: How NomadTrack is tested by hand on the Android test device.
status: living
date: 2026-12-10
---

# QA

Project rules for verifying NomadTrack on the Android test device.

- Package `com.fahrnerlabs.nomadtrack`. Install a build with `adb install -r`, clear its data with
  `adb shell pm clear com.fahrnerlabs.nomadtrack`.
- Debug builds seed sample data (`BuildConfig.SEED_SAMPLE_DATA`); release builds start empty.
- Logs: `adb logcat --pid=$(adb shell pidof com.fahrnerlabs.nomadtrack)`, filtered to the tags the issue names.
- Background tracking: walking a real border is not possible; verify the pipeline with the sample data, the
  diagnostics screen and mock locations (`adb shell cmd location providers ...`) rather than claiming a real
  crossing was observed.
- Never grant permissions with `adb` when the issue is about the permission flow: tap through it as a user would.
- Name the build in every report: the release tag, or the commit for a debug build.
- Restore tests include a real backup file in each older supported format (for example V7) and check that the
  restore result says what did not come back.
- Test data only. Never put real personal documents, passport scans or real location history on the test device.

## Debug sample-data scenarios

Debug builds only (release builds contain neither the receiver nor the scenario classes) can replace the local
database with a named scenario. The scenario data lives in `ScenarioSampleData` next to `OverviewSampleData`; while a
scenario is active the debug build uses the pinned golden "today" (`OverviewSampleData.now`, 26 May 2024 UTC) so
counts and forecast dates are reproducible. Reset to the normal sample data returns to the real clock.

Seed a scenario, or reset to the normal sample data, without touching the UI:

```sh
adb shell am broadcast \
  -a com.fahrnerlabs.nomadtrack.debug.SET_SCENARIO \
  -n com.fahrnerlabs.nomadtrack/.debug.scenario.DebugScenarioReceiver \
  --es scenario <key>
```

The receiver is protected with `android:permission="android.permission.DUMP"`. `adb shell` holds that permission, so
the commands here still work; ordinary apps do not, so another installed app cannot trigger the wipe.

The seeder only replaces disposable data: an empty database, the normal debug sample data, or an active scenario. If
the database holds real tracking data or any user record (a stay, ping, evidence, visa, document or trip), it refuses
and logs `Debug scenario not applied: <key>` under tag `DebugScenario`, leaving the data and the active scenario
untouched.

The command clears stays, pings, visas, personal documents, planned trips and crossings, seeds the scenario, disables
tracking, and marks onboarding complete so the app opens on Today. The receiver logs the result under tag
`DebugScenario` (`Debug scenario seeded: <key>`). A scenario switch on a running app updates the screens when its
flows emit; kill and reopen the app if a screen was already open on old data.

| Key | What to check |
|---|---|
| `inside-schengen-warning` | Today: Schengen warning hero, 78 of 90 used, forecast estimate. |
| `inside-schengen-danger` | Today: Schengen danger hero, 86 of 90 used, 4 days left. |
| `outside-visa-on-arrival` | Today: Thailand current stay, stay permission warning (25 of 30, 5 left) as hero; calm Schengen row with the outside no-forecast sentence (`OUTSIDE_AREA`). |
| `all-clear` | Today: calm Schengen hero, All clear row, no loud item; forecast reason `NOT_WITHIN_HORIZON`. |
| `little-data` | Today: day 9 little-data state, no chart, "Charts and forecasts appear after 14 days" (`TOO_FEW_RECORDED_DAYS`). |
| `empty` | Today: "Nothing recorded yet" empty state. |
| `forecast-shown` | Today: Schengen warning, dashed forecast estimate where old days leave the window (straight line 7 Jun, limit 23 Jun 2024). |
| `forecast-not-applicable` | Valid German passport: no Schengen card, Today shows the 183-day rule only (`NOT_APPLICABLE`). |
| `forecast-too-few-recorded-days` | Same data as `little-data` under an explicit reason name (`TOO_FEW_RECORDED_DAYS`). |
| `forecast-no-current-stay` | 21 recorded days in a closed Germany stay, no open stay; Today shows the calm Schengen card with the no-current-stay sentence (`NO_CURRENT_STAY`). |
| `forecast-outside-area` | Current stay in Thailand outside Schengen, 46 recorded days; Today shows the calm Schengen card with the outside no-forecast sentence (`OUTSIDE_AREA`). |
| `forecast-limit-already-reached` | Today: Schengen danger hero, 90 of 90 used; forecast reason `LIMIT_ALREADY_REACHED`. |
| `forecast-not-within-horizon` | Current Germany stay, 28 recorded days and 13 Schengen days, all quiet; forecast reason `NOT_WITHIN_HORIZON`. |
| `documents-all-levels` | Visas: every document type (passport, residence permit/long-term visa, stay permission, other) at normal, warning, danger and expired; loud expired/danger card plus quiet warning rows (16 entries, includes every personal document type). |
| `planned-trip-visa-conflict` | Trips: Japan visa-expires-before-trip danger loud card and Spain trip warning line with 85 of 90 Schengen days, 5 left; Planned label and "never count" footer. |

Reset to the normal store sample data (clears the active scenario, seeds the default sample stays, real clock):

```sh
adb shell am broadcast \
  -a com.fahrnerlabs.nomadtrack.debug.SET_SCENARIO \
  -n com.fahrnerlabs.nomadtrack/.debug.scenario.DebugScenarioReceiver \
  --es scenario normal
```

`pm clear` also removes the active scenario and returns the app to its default debug sample data on next launch.
