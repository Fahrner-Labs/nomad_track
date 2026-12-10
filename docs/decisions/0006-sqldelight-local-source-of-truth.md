---
title: "ADR 0006: SQLDelight as the local source of truth"
summary: The on-device SQLDelight database is the only source of truth; schema and migrations are plain SQL files.
status: accepted
date: 2026-12-10
---

# ADR 0006: SQLDelight as the local source of truth

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
NomadTrack's record is evidence, so its storage must be predictable, reviewable and the same on Android and iOS.
Room was not weighed in writing at the time; in 2026 Room has KMP support too, but SQLDelight had it from the start.

## Decision
- The on-device **SQLDelight** database is the single source of truth. There is no server copy
  ([ADR 0008](0008-local-first-no-server.md)).
- Schema (`*.sq`) and migrations (`N.sqm`) are plain SQL files in `sharedLogic/src/commonMain/sqldelight/`, reviewed
  like code; Kotlin APIs are generated from them.

## Consequences
- Every schema change is a visible SQL diff that the owner approves (CODEOWNERS), with a `MigrationEquivalenceTest`.
- The same database code runs on Android and iOS.
- Queries are written by hand in SQL; there is no ORM-style object mapping.
- Moving to another database library would mean rewriting every query and the migration history.
