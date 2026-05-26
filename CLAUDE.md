# Country Tracker — Project Handover

## Project Goal

I'm building a **Country Tracker app** that automatically records which country I was in on which day. Primary purpose: providing proof for banks and tax authorities (I'm a perpetual traveler with no fixed tax residency, need to track 183-day rules, Schengen 90/180 counter, etc.). Personal tool first, with the option to evolve into a product later.

## Core Requirements

- **Auto-tracking is a must-have** — no manual trip entry
- **Battery-efficient** — Significant Location Changes / Geofencing, not continuous GPS
- **Offline-capable** — reverse geocoding must work without internet (flights, roaming)
- **Export for authorities/banks** — CSV and PDF
- **Evidence attachments** — optionally attach photos (passport stamps, boarding passes) to stays
- **Android-first**, iOS later (architecture must account for iOS from day one)

## Tech Stack Decisions (locked in)

- **Kotlin Multiplatform (KMP)** — shared logic, native UI per platform
- **UI Android**: Jetpack Compose + Material 3
- **UI iOS** (later): SwiftUI directly against the shared module
- **DB**: SQLDelight (local source of truth, type-safe SQL, KMP-native)
- **HTTP**: Ktor Client
- **Remote sync**: supabase-kt (official Supabase Kotlin Multiplatform SDK)
- **DI**: Koin (simpler than Hilt for KMP)
- **Maps**: MapLibre (open source, no Google Maps lock-in)
- **Location Android**: `FusedLocationProviderClient` + Geofencing API directly in `androidMain`
- **Location iOS** (later): `CLLocationManager` with Significant Location Changes in Swift
- **Offline reverse geocoding**: against a country boundary dataset (e.g. Natural Earth)
- **Build**: Gradle Kotlin DSL, Version Catalog (`libs.versions.toml`)
- **Linting**: Detekt
- **Logging**: Kermit (KMP-native logging)
- **Android SDK levels**: `minSdk = 34` (Android 14), `targetSdk = 36` (Android 16), `compileSdk = 36`

## Architecture Sketch

```
country-tracker/
├── shared/                          ← Kotlin Multiplatform
│   ├── commonMain/
│   │   ├── domain/
│   │   │   ├── model/               ← LocationPing, CountryStay, Country
│   │   │   ├── usecase/             ← Calculate183Days, SchengenCounter, DetectStays
│   │   │   └── repository/          ← Interfaces
│   │   ├── data/
│   │   │   ├── database/            ← SQLDelight schema + queries
│   │   │   ├── remote/              ← supabase-kt wrapper (sync, auth, backup)
│   │   │   ├── geocoding/           ← Offline reverse geocoding (lat/lng → ISO 3166-1)
│   │   │   └── repository/          ← Repository implementations
│   │   ├── export/                  ← CSV / PDF generator
│   │   └── di/                      ← Koin module (common)
│   ├── androidMain/                 ← Android platform specifics
│   └── iosMain/                     ← iOS platform specifics (stub for now)
│
├── androidApp/
│   ├── ui/
│   │   ├── screens/                 ← Compose screens (Overview, Stays, Stats, Export, Settings)
│   │   ├── components/              ← Reusable composables
│   │   └── theme/                   ← Material 3 theme
│   ├── service/
│   │   ├── LocationTrackingService.kt   ← Foreground service
│   │   └── GeofenceReceiver.kt
│   ├── di/                          ← Koin module (Android)
│   └── MainActivity.kt
│
└── iosApp/                          ← later
```

## Data Model (initial proposal)

```sql
-- location_pings: raw GPS pings from the tracking service
CREATE TABLE location_pings (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    timestamp INTEGER NOT NULL,         -- epoch millis, UTC
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    accuracy_meters REAL,
    country_code TEXT,                  -- ISO 3166-1 alpha-2, after reverse geocoding
    source TEXT NOT NULL                -- 'gps', 'geofence', 'manual'
);

-- country_stays: aggregated stays (derived from pings)
CREATE TABLE country_stays (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    country_code TEXT NOT NULL,
    entry_timestamp INTEGER NOT NULL,
    exit_timestamp INTEGER,             -- NULL = currently here
    entry_lat REAL,
    entry_lng REAL,
    exit_lat REAL,
    exit_lng REAL,
    confidence TEXT NOT NULL,           -- 'high', 'medium', 'low'
    notes TEXT
);

-- evidence: supporting documents (photos, stamps) for stays
CREATE TABLE evidence (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    stay_id INTEGER NOT NULL REFERENCES country_stays(id),
    type TEXT NOT NULL,                 -- 'passport_stamp', 'boarding_pass', 'receipt', 'photo'
    file_path TEXT NOT NULL,
    created_at INTEGER NOT NULL
);

CREATE INDEX idx_pings_timestamp ON location_pings(timestamp);
CREATE INDEX idx_stays_country_entry ON country_stays(country_code, entry_timestamp);
```

## Tracking Algorithm (core logic in shared/)

- Foreground service triggers location updates (Android: every 30–60 min via FusedLocationProvider with low priority, plus geofence triggers on border crossings)
- Each ping → offline reverse geocoding → country_code
- Stay detection: algorithm that aggregates pings into stays
  - If N consecutive pings (e.g. >= 3 over >= 4 hours) are in the same country → new stay (or extend the existing one)
  - If country changes and the condition is met → close previous stay, open new one
  - Confidence is based on ping count/density within the stay

## Roadmap (in order)

**Phase 1 — Setup & Foundation**
1. Bootstrap KMP project via kmp.jetbrains.com (targets: Android + iOS, no UI sharing)
2. Set up Gradle Version Catalog (`gradle/libs.versions.toml`)
3. Integrate SQLDelight, create schema from above, write CRUD queries
4. Koin setup for common + android
5. Integrate Detekt + Kermit

**Phase 2 — Core Android App**
6. Compose UI skeleton (navigation, Overview screen with stay list)
7. Permissions handling (ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, ACCESS_BACKGROUND_LOCATION, POST_NOTIFICATIONS) — single codepath thanks to minSdk 34, no version branching needed
8. Foreground service with FusedLocationProviderClient
9. Stay detection algorithm in `commonMain/domain/usecase/`
10. Offline reverse geocoding (bundle country boundaries as asset, point-in-polygon lookup)

**Phase 3 — Stats & Export**
11. 183-day calculation per tax year/country
12. Schengen 90/180 counter
13. CSV export
14. PDF export with stay overview
15. Evidence photo attachments using native Photo Picker (`ActivityResultContracts.PickVisualMedia`) — no storage permissions required

**Phase 4 — Sync & Backup**
16. supabase-kt for auth (email/magic link)
17. Sync stays + evidence (R2-compatible storage via Supabase)
18. Conflict resolution for multi-device access

**Phase 5 — iOS Port**
19. Implement iosMain (CoreLocation wrapper via `expect`/`actual`)
20. Set up SwiftUI app in Xcode, embed shared framework
21. Build SwiftUI screens in parallel to Compose screens

## Important Technical Constraints

- **Min SDK 34 (Android 14)** — deliberately chosen to keep the codebase clean. This means:
  - `FOREGROUND_SERVICE_LOCATION` is mandatory as a service type — no fallback paths
  - `POST_NOTIFICATIONS` is a standard runtime permission, no version branching
  - Native Photo Picker for evidence attachments — no `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` workarounds
  - Partial Photo Access available (user can grant access to only selected photos)
  - Predictive Back Gesture is default behavior
  - Trade-off accepted: ~25% of active Android devices excluded; target audience (digital nomads, perpetual travelers) is on modern hardware anyway
- **Background location on Android 14+** requires `FOREGROUND_SERVICE_LOCATION` service type declared in manifest and runtime permission flow (step-by-step: foreground permission → background permission requested separately, with rationale UI between them)
- **Battery optimization** — Battery Optimization Exemption must be explicitly granted by the user, otherwise Doze Mode will kill the service. Show in-app explainer before requesting
- **Privacy** — all location data is local-first, sync is opt-in. Clearly communicate that this tool produces sensitive data
- **Evidentiary value** — app data alone is not bulletproof tax evidence. That's why the evidence feature (photos of stamps, boarding passes, etc.) is important

## Coding Style & Conventions

- **Kotlin Coroutines + Flow** throughout, no RxJava
- **Repository pattern** between UI and data layer
- **Use Cases** for more complex domain logic (183-day, Schengen, stay detection)
- **Result type** for error handling in the domain layer
- **expect/actual** only when necessary; prefer an interface in `commonMain` + implementation in `androidMain`/`iosMain`
- **Tests** in `commonTest/` for all domain logic (stay detection, 183-day calc, Schengen counter are critical algorithms)
- **Naming**: English in code, German strings supported via resources
- **Branch strategy**: trunk-based, short-lived feature branches

## My Background

I'm used to the Next.js / TypeScript / Supabase / Vercel / Cloudflare stack. Kotlin and KMP are new to me, but I know async/await (≈ coroutines), type inference, functional style. Feel free to explain where Kotlin idioms differ from TS, but skip beginner-level explanations.

## What I Need From You

For the current phase: concrete code, explanations where Kotlin/KMP patterns matter, and warnings about pitfalls (battery, permissions, background limits). When you see design decisions with trade-offs, present me 2 options instead of just picking one.

**First task:** Let's look at the freshly generated KMP project together. Confirm the directory structure, then we'll start with Phase 1 step 2 (Gradle Version Catalog) and work sequentially through the roadmap.
