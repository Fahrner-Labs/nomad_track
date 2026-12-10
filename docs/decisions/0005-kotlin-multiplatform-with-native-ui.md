---
title: "ADR 0005: Kotlin Multiplatform for shared logic, native UI per platform"
summary: Domain, database and use cases are shared Kotlin Multiplatform code; Android is built first with Compose, iOS comes later with SwiftUI.
status: accepted
date: 2026-12-10
---

# ADR 0005: Kotlin Multiplatform for shared logic, native UI per platform

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill rounds 1 and 2).

## Context
NomadTrack ships on Android first and on iOS later. The rules that make its record defensible (stay derivation, day
attribution, 183-day, Schengen 90/180, confidence, the ping chain) must give the same answer on both platforms, so
they cannot be written twice. The tracking itself (foreground service, geofencing, permissions) is platform code
either way.

The original plan was shared logic with native UI per platform (SwiftUI on iOS). When the repository was set up, the
Kotlin Multiplatform wizard added a Compose Multiplatform module, `sharedUI`, and screens and string resources moved
there. That was never a recorded decision; the 2026-07 codebase review called the half-way state the worst of both.
The alternative weighed now was Compose Multiplatform on iOS too, which would share the screens but give an iOS app
that does not look or behave like one.

## Decision
- **Kotlin Multiplatform** for everything below the UI: domain model, SQLDelight database
  ([ADR 0006](0006-sqldelight-local-source-of-truth.md)), repositories and use cases, in `sharedLogic`.
- **Native UI per platform.** Android uses Jetpack Compose. **iOS will use SwiftUI** against the shared module, not
  Compose Multiplatform.
- **`sharedUI` is folded back into `androidApp`.** Screens, view models and string resources live in the Android
  app, so the module layout says what the architecture is: `sharedLogic` is shared, UI is per platform.
- Dependency injection uses **Koin** (works in common code; Hilt is Android-only) and the map uses **MapLibre**
  (open source, no Google Maps key or lock-in, draws the bundled boundaries without tiles). Both are easy to swap and
  get no ADR of their own.

## Consequences
- Domain rules are written and tested once, in `sharedLogic/src/commonTest`.
- Every screen is built twice once iOS starts. Keep logic out of screens so the SwiftUI side only binds state.
- Android view models live in `androidApp`. Whether some move into `sharedLogic` for SwiftUI to reuse, and how
  iOS gets its strings, is decided when iOS work starts.
- A future move to Compose on iOS needs a new ADR.
