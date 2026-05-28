# Plan 7 — Crossings as source of truth

**Goal:** make `border_crossings` the structural source of truth for the user's whereabouts, with stays *derived* from consecutive crossings. Deletes `country_stays` entirely. Re-anchors evidence onto dates + countries (and optionally a crossing) so it survives any future re-derivation without needing a stay-FK fix-up.

> **No legacy data.** The user wipes app data before installing the new build. No translation code, no `country_stays` → `border_crossings` migration. Migration `7.sqm` just drops the old tables and creates the new ones.

## Why

The current model treats stays as records and crossings as evidence attachments. Reality is the other way around: a border crossing is the *event*, presence is the *continuation* between events. Today's model produces several painful edge cases — the Mar-25-flight-receipt that no scorer can use, the merge/split dance whenever the user corrects a stay, the awkward "which stay does this receipt belong to" decision in the share flow.

Going crossings-first solves all of them: a crossing has two adjacent periods naturally, evidence belongs to a date + country rather than a stay row, manual corrections become "edit a crossing" instead of "split, merge, retag evidence".

## Data model

### `border_crossings` — new

```sql
CREATE TABLE border_crossings (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    crossing_date_epoch_days INTEGER NOT NULL,
    from_country_code TEXT,              -- NULL for BASELINE (first-ever crossing)
    to_country_code TEXT NOT NULL,
    notes TEXT,
    source TEXT NOT NULL,                -- 'auto', 'manual', 'edited', 'baseline'
    created_at INTEGER NOT NULL
);

CREATE INDEX idx_crossings_date ON border_crossings(crossing_date_epoch_days);
```

### `evidence` — restructured

```sql
DROP TABLE evidence;
CREATE TABLE evidence (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    type TEXT NOT NULL,                  -- VISUAL / LODGING / DAILY_ACTIVITY / etc.
    file_path TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    latitude REAL,
    longitude REAL,
    geotag_country_code TEXT,
    start_date_epoch_days INTEGER,
    end_date_epoch_days INTEGER,
    -- Anchor model: every row sets exactly one of these two so the scorer can
    -- attribute it to the right derived stay.
    country_code TEXT,                   -- non-crossing evidence: "this proves I was in X on Y"
    crossing_id INTEGER REFERENCES border_crossings(id) ON DELETE CASCADE
);
CREATE INDEX idx_evidence_country_date ON evidence(country_code, start_date_epoch_days);
CREATE INDEX idx_evidence_crossing ON evidence(crossing_id);
```

`stay_id` is gone. EvidenceType keeps the 7-category model from Plan 6, minus BORDER_CROSSING (the crossing IS the structural thing; the file's type describes the file).

### `country_stays` — deleted

Goes away in the same migration. All read paths shift to the derivation layer.

## Derivation

New pure use case `deriveStays(crossings, now) → List<DerivedStay>`:

- Sort crossings by date
- Walk pairs: stay N is `(entryCrossing=N, exitCrossing=N+1, country=N.to_country_code)`
- The last crossing's tail (no successor) becomes the open stay
- A `DerivedStay`'s `id` is its entry-crossing id — stable identity that survives anywhere the entry crossing survives, so `StayDetail(stayId)` deep links keep working as long as no one deletes the entry crossing

```kotlin
data class DerivedStay(
    val id: Long,                  // = entryCrossing.id
    val countryCode: String,
    val entryAt: Instant,          // computed from entry crossing's date at start-of-day local
    val exitAt: Instant?,          // null when this is the open stay
    val entryCrossingId: Long,
    val exitCrossingId: Long?,
    val source: StaySource,        // derived from entry crossing's source
    val notes: String?,            // pulled from entry crossing
)
```

`CountryStayRepository.observeAll()` switches its implementation to `crossingsRepository.observeAll().map(::deriveStays)`. The repository becomes the in-memory cache layer — no derived stays go to disk, the derivation is O(N) on a flow-emit.

## Detection

`DetectStays` becomes `DetectCrossings`. Same pure-function shape, different output:

- Walks geocoded pings in time order
- When N pings (existing threshold) land in country B after consecutive same-country pings in A, emits a single crossing insert with `from=A, to=B, date=first B-ping's local date, source=auto`
- The pending-stay banner becomes pending-crossing — "Confirming crossing into VN, 2/2 pings, 4h/4h"

## Day-confidence scoring

`calculateDayConfidence` now queries evidence two ways:

1. By crossing — evidence where `crossing_id` matches either the entry or exit crossing of this derived stay → boost the boundary day(s)
2. By date + country — evidence where `crossing_id IS NULL` AND `country_code` matches the stay AND the date overlap rules from Plan 6 Phase 1

Both rule sets feed the existing `docFactor` max-across-evidence machinery. Nothing else about the scorer changes.

## Onboarding

The existing `PermissionOnboardingScreen` gains a final step:

- Resolve current location (we already have the permissions)
- Reverse-geocode to a country code
- Show "You appear to be in 🇩🇪 Germany. Is that right?" with a yes/pick-another flow
- Insert a `BASELINE` crossing (`from_country=null`, `to_country=confirmed code`, date=today, source=`baseline`)

Onboarding is now gating: until the baseline exists, the app can't derive any stay. New users complete it before reaching Today; first launch on existing devices (this user) goes through it once.

## UI shifts

- **AddStaySheet stays.** Internally emits two crossings on save: an entry crossing on the picked entry date + an exit crossing on the picked exit date (or none for an open stay). User-facing concept stays "I'm adding a trip to Vietnam".
- **StayDetailScreen header** gets two small entry/exit rows that attach evidence to the corresponding crossing — `crossing_id` set, `country_code` null. Tapping a row opens an attach flow with no chip-row picker (it's implicitly a crossing).
- **In-app "Add evidence" chip-row picker** drops BORDER_CROSSING — anything BORDER_CROSSING-related now goes through the header rows.
- **ShareReceiver** picks BORDER_CROSSING from the chips → routes to the new crossing-attach path (auto-suggests the date from EXIF and the crossing-pair from the date-adjacent stays). Other categories continue as today, with the existing date controls.
- **PDF export** gains a "Border crossings log" section above the existing stays section.

## What's NOT here

- Auto-detected crossings from pings beyond the existing threshold logic (no fancier detection)
- Visa-as-implicit-IDENTITY-evidence (separate idea, deferred)
- Stay-level stacking / compounding (Plan 5 stretch goal, still deferred)
- Direction inference from PDF text / boarding-pass OCR (out of scope)

## Order of commits ✅ ALL DONE

1. ✅ **Foundation** — schema, BorderCrossing model + repo, DeriveStays use case + tests (additive only)
2. ✅ **Seed crossings on stay insert** — country_stays + border_crossings stay in lock-step on insert
3. ✅ **Sync writes + exit-only crossings** — closeStay/updateStay/deleteById mirror to crossings; to_country becomes nullable
4. ✅ **Reads via derivation + merge/split sync** — CountryStayRepository reads now derive from crossings
5. ✅ **Stop country_stays writes + drop evidence FK** — vestige table only
6. ✅ **Evidence anchor switch (country, date)** — non-crossing evidence anchored by (country_code, start_date_epoch_days, end_date_epoch_days)
7. ✅ **Drop country_stays + stay_id + BORDER_CROSSING** — cleanup capstone
8. ✅ **Onboarding baseline crossing seed** — fresh installs land with a starting country
9. ✅ **Entry/exit crossing rows + crossing-attach** — StayDetail surfaces border events as their own section
10. ✅ **Edit crossing dates** — long-haul support via the new EditCrossingDates dialog
11. ✅ **PDF crossings log section** — chronological entries/exits in the export

Each commit lands a green build + tests; nothing depends on the next step. If the user's testing reveals issues we pause between commits without leaving things half-shipped.

## Open question deferred to implementation time

- **Stay manual-edit UX flow** — when the user edits the entry date of a derived stay via StayDetailScreen's edit card, that translates to "move the entry crossing's date". Splitting / merging stays maps to "insert / delete crossings". The translation is mechanical but the UI affordances might want a once-over to confirm they still feel natural after the underlying-model swap. Address inside commit 2 or 5.
