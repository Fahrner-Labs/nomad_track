---
title: Architecture
summary: NomadTrack's modules, layers, tracking pipeline and where the data model is defined.
status: living
date: 2026-12-10
---

# Architecture

Kotlin Multiplatform, Android first, iOS later. Domain logic is shared; the iOS app will use SwiftUI or Compose
Multiplatform against the same shared modules.

## Stack

| Concern | Choice |
|---|---|
| Shared logic | Kotlin Multiplatform (`sharedLogic`) |
| UI | Jetpack Compose + Material 3 (`androidApp`); SwiftUI planned for iOS |
| Database | SQLDelight, local source of truth |
| DI | Koin |
| HTTP / sync (planned) | Ktor client, supabase-kt; sync is opt-in |
| Maps | MapLibre |
| Location (Android) | `FusedLocationProviderClient` + Geofencing API |
| Reverse geocoding | Offline point-in-polygon against bundled Natural Earth 1:50m country boundaries (`androidApp/src/main/assets/ne_50m_admin_0_countries.geojson`) |
| Logging / lint | Kermit / Detekt |
| SDK levels | `minSdk 34`, `targetSdk 37`, `compileSdk 37` |

The retroactive ADRs for these choices come out of the ticket "Glossary and retroactive ADRs".

## Modules

- **`sharedLogic`** (`com.fahrnerlabs.nomadtrack`): `domain/model`, `domain/usecase` (stay derivation, day
  confidence, 183-day, Schengen, gaps, reminders, trip simulation), `domain/repository` (interfaces),
  `domain/integrity` (ping chain), `domain/backup`, `domain/export`, `data/database` (SQLDelight driver),
  `data/repository` (implementations), `data/geocoding`, `di`.
- **`androidApp`**: Compose UI (`ui/screens`, `ui/components`, `ui/viewmodel`, `ui/theme`), the tracking
  foreground service and geofence receiver (`tracking`), permissions flow, notifications, evidence capture (photo
  picker), backup, export, map, share target, Koin wiring, UI strings as Android resources (`res/values`,
  `res/values-de`).
- **`iosApp`**: Xcode project, not a Gradle module; a stub until the iOS port.

## Data model

The schema is defined in `sharedLogic/src/commonMain/sqldelight/com/fahrnerlabs/nomadtrack/data/database/`: one
`*.sq` file per table group and numbered migrations `N.sqm` (from version N to N+1). That directory is the source of
truth; this page does not duplicate columns.

Core structure:

- **Location pings** are the raw record, chained by a hash chain (`PingChain.sq`) for tamper evidence.
- **Border crossings** are the structural truth. **Stays are derived** from crossings, not stored.
- **Evidence** (photos, boarding passes, stamps, receipts) is anchored on a date and country or on a crossing.
- **Visas**, **personal documents** and **planned trips** carry their own evidence tables.

## Backup format

A backup is a ZIP with `manifest.json` (format version constant `BACKUP_FORMAT_VERSION`) and its evidence files.
Restore reads every older format and refuses a newer one. Format 9 adds an optional `settings` block carrying the
user's portable settings: warning leads, the four reminder switches, auto-backup on/off and interval, PDF export
language, the app language when set as a per-app locale, whether location tracking is enabled, home country,
tax-year start month and simplified projection. Unknown or invalid values in the block are ignored per key;
manifests 1–8 leave settings untouched. Device-bound state never
travels: auto-backup folder URI, app lock and its PIN/biometric state, notification-channel state, system
permissions and the onboarding-completed flag.

## Tracking pipeline

1. A foreground service (type `location`) requests low-priority fused location updates every 30–60 minutes; geofence
   exits near borders trigger extra pings.
2. Each ping is reverse-geocoded offline to an ISO 3166-1 alpha-2 country code and appended to the ping chain.
3. New pings are processed into border crossings; stays are derived from crossings.
4. Each day is attributed to a country in the timezone of record and gets a confidence from ping density and
   evidence; weak days and gaps are surfaced to the user.
5. Day attribution feeds the 183-day and Schengen 90/180 calculators, reminders and the CSV/PDF exports.
