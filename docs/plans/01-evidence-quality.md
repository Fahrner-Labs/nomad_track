# Batch 1 — Evidence Quality

**Goal:** make NomadTrack trustworthy for legal/tax evidence by letting the user repair imperfect data and see weak entries at a glance.

## Items

### 1. Manual stay correction ✅ DONE
Add, edit, delete, split, merge stays. Shipped across six commits (e918b86…dae06e9). Source column distinguishes auto/manual/edited; the detector only mutates auto rows. Edit, split, merge promote auto → edited.

- **Domain**: extend `CountryStayRepository` with `update()`, `delete()`, `splitAt(stayId, instant)` (closes existing at instant, opens new from instant), `merge(idA, idB)` (idA's exit = idB's exit; deletes idB).
- **Schema migration**: add `source TEXT NOT NULL DEFAULT 'auto'` column to `country_stays` — values `auto | manual | edited`. Visible in PDF/CSV exports for evidentiary transparency.
- **UI**:
  - `StayDetailScreen` gains an Edit mode (entry date, exit date, country, notes, confidence).
  - New `AddStaySheet` reachable from a "+" FAB on `StaysScreen`.
  - Long-press / overflow on a stay → Split, Merge with next.
- **Files**:
  - sharedLogic: `CountryStay.kt` (add `source`), `CountryStayRepository.kt`, `SqlDelightCountryStayRepository.kt`, `CountryStays.sq`, migration sql.
  - sharedUI: `StaysScreen.kt`, new `AddStaySheet.kt`, new edit flow in `StayDetailScreen.kt`.
- **Open Q**: source values — keep it `auto | manual | edited` (simple), or fine-grained `auto | manual_create | manual_edit | manual_split | manual_merge`? Lean simple.
- **Open Q**: for manual stays, derive lat/lng from a country centroid (already have GeoJSON), or leave null? Lean centroid — clean data for maps later.

### 2. Gap warnings / unfilled days
Detect days with no covering stay AND no pings; offer to fill them.

- **Domain**: new pure function `detectGaps(stays, pingDates, range)` → `List<Gap(start, end)>`. A gap is a contiguous range of dates that is (a) inside `range`, (b) not covered by any stay, (c) has no geocoded ping. Pure + tested.
- **UI**: a "Gaps" section on `OverviewScreen` (or its own screen if many) — `"3 unfilled days · Mar 5–Mar 8"` rows that tap into the add-stay flow with prefilled dates.
- **Files**:
  - sharedLogic: `domain/usecase/DetectGaps.kt` + test.
  - sharedUI: `OverviewScreen.kt` new section, or a new `GapsScreen.kt` if list grows.
- **Open Q**: lookback window — last 30 days, last 90 days, or current tax year? Probably tax year so this powers compliance.

### 3. Stay confidence display ✅ DONE
Surface the existing `StayConfidence` field. (Override was the original plan but
was dropped during item 1 — confidence is now fully calculated from evidence;
ping density for AUTO stays, evidence types for MANUAL/EDITED stays.)

- **UI**:
  - `StayRow` and `StayDetailScreen` show a small chip: `HIGH ✓` / `MEDIUM` / `LOW ⚠`.
  - In edit mode (depends on #1), confidence is editable.
  - LOW stays get subtle tonal background on the list to draw the eye.
- **Files**: sharedUI `StayRow.kt`, `StayDetailScreen.kt`.
- **Open Q**: should the user be able to override confidence directly, or should it auto-promote when evidence is attached? Lean: both — explicit override available, but attaching evidence also bumps it.

### 4. Evidence completeness chip per stay — SKIPPED
Subsumed by item 3. Confidence is already a deterministic function of evidence:
`0 evidence → LOW`, `1 → MEDIUM`, `≥2 or any strong type (passport stamp /
boarding pass) → HIGH`. The High/Med/Low chip on each StayRow therefore
already communicates evidence completeness; a separate chip would be redundant.

A separate "1 photo / 2 docs" count chip could be revisited later if the user
needs to distinguish "1 evidence MEDIUM" from "1 evidence MEDIUM with a stamp
that pushes to HIGH", but that's a nuance the current chip already handles.

Skipped at item 3's commit (see git log).

- **Domain**: extend `CountryStayRepository` (or add a small joiner use case) returning `Stay + evidenceCount`. Already have `EvidenceRepository`.
- **UI**: `StayRow` gains a trailing chip: `0 evidence` (muted) or `2 photos` (accent).
- **Files**: sharedLogic repository tweak, sharedUI `StayRow.kt`.
- **Open Q**: combine with #3 into a single "quality" indicator (e.g., LOW + 0 evidence → red dot), or keep separate?

## Recommended in-batch order

1. **#1 (manual correction)** — biggest unlock; other items lean on it for the "tap to fix" CTA.
2. **#3 (confidence display)** — surfaces the vocabulary of "this entry is weak"; reuses #1's edit UI.
3. **#4 (evidence chip)** — trivial once #3's chip pattern is established.
4. **#2 (gap warnings)** — closes the loop by routing weak coverage into #1.

## Cross-cutting concerns

- **SQLDelight migrations**: currently at v1. Adding the `source` column → v2 with `migrations/1.sqm` (`ALTER TABLE country_stays ADD COLUMN source TEXT NOT NULL DEFAULT 'auto';`). Verify SchemaSmokeTest still passes.
- **Detector interaction**: when a user manually inserts a stay, the auto-detector shouldn't "fix" it. Either mark manual rows as locked, or have the detector only mutate `source = 'auto'` rows. Lean: detector filters by source.
- **CSV/PDF exports** should include the `source` column so authorities/banks can see what's auto vs human-entered.
