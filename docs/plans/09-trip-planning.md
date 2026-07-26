# Plan 9 — Trip planning

**Goal:** let the user record *planned* (future) trips and reason about them —
forward-looking Schengen / 183-day projections, visa coverage, and a memory-first
what-if planner — without ever contaminating the evidentiary record of where the
user *actually* was.

## The wall (non-negotiable principle)

The app's purpose is evidence for banks and tax authorities. A planned trip is
**speculation**, not presence. The wall separates *day-counting*, not *documents*:

- Planned days **never** enter the historical counters, the CSV/PDF exports, the
  `border_crossings` source of truth, or the ping-integrity chain.
- Any figure that includes planned days is always **labelled "projected"** and shown
  *next to* — never *instead of* — the factual count.
- Planned trips live in their own table, are converted to *synthetic derived stays*
  only in-memory when feeding the (pure) projection engines, and are never persisted
  into `border_crossings` / derived `country_stays`.

Evidence (files) is explicitly **not** behind the wall — see "Evidence graduation".

## Why planned-trips-as-entity (not an ephemeral scratchpad)

The three engines are already pure functions over a `List<CountryStay>`
(`calculateSchengenDays`, `projectResidencyThreshold`, `Visa.covers`/`isActiveFor`),
so simulation is just `realStays + plannedTrips.map { it.toSyntheticStay() }`. Making
the planned trip a first-class record means four features become cheap layers on one
spine instead of separate builds:

- **What-if planning** = planned trips you haven't saved yet (memory-first; "Save"
  persists the draft).
- **Forward projections** = run the engines over real + planned.
- **Visa reminders for upcoming trips** = reuse the existing expiry-notification
  infrastructure (`VisaReminderTriggers`, `ScanForExpiryRemindersUseCase`).
- **Evidence pre-attachment** (booking confirmations) = reuse the evidence system.

An ephemeral-only planner is a dead end that grows into none of these.

## Data model (phase 1)

Current schema is at v15; this adds migration `15.sqm` → v16. Backup format bumps
6 → 7.

### `planned_trips` — new

```sql
CREATE TABLE planned_trips (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    country_code TEXT NOT NULL,                 -- ISO 3166-1 alpha-2
    start_date_epoch_days INTEGER NOT NULL,     -- LocalDate; plans are date-granular, no tz
    end_date_epoch_days INTEGER NOT NULL,
    status TEXT NOT NULL,                        -- 'tentative' | 'booked'
    notes TEXT,
    created_at INTEGER NOT NULL
);

CREATE INDEX idx_planned_trips_start ON planned_trips(start_date_epoch_days);
```

- **Dates are `LocalDate` (epoch-days), not `Instant`.** Plans are future and
  date-level; no timezone/ping subtlety applies.
- **`status`**: `tentative` (a maybe) vs `booked` (confirmed — typically because a
  booking confirmation is attached). Lets phase-2 projections offer "booked only".

### `planned_trip_evidence` — new (phase 1b)

Mirrors the existing `visa_evidence` / `personal_document_evidence` pattern, pointing
at the shared `EvidenceFileStore`. Kept as its own table (rather than reusing
`evidence`, which is anchored to date+country+crossing per plan 7) precisely so that
"graduate to a stay" later is a cheap re-parent into `evidence` over the same file.

```sql
CREATE TABLE planned_trip_evidence (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    planned_trip_id INTEGER NOT NULL REFERENCES planned_trips(id) ON DELETE CASCADE,
    type TEXT NOT NULL,                          -- reuse EvidenceType (LODGING, …)
    file_path TEXT NOT NULL,
    created_at INTEGER NOT NULL
);
```

## Evidence graduation (design; built in phase 2/3, door kept open in phase 1)

The wall is about days, not documents. A booking confirmation is **intent** while the
trip is future; once the tracker records real presence over matching dates, the same
file becomes **corroboration of presence** — exactly what a stay wants. So evidence
*may* move from a planned trip to a real stay. Guardrails:

- **Suggest, never auto-apply.** When a planned trip comes to overlap a recorded stay
  (same country, overlapping dates), offer: "move its N documents to the stay?" — the
  human confirms. Matches the share-receiver / informed-restore house style; preserves
  provenance of *why* a doc supports a presence.
- **Move, don't duplicate.** On confirm, re-parent the row from `planned_trip_evidence`
  into `evidence` (slots into the existing `LODGING` type); reuse the file on disk; mark
  the planned trip *realized* and offer to clear it.
- Depends on the **realized-trip lifecycle** (what happens when a plan's dates pass and
  reality catches up) — deferred to phase 2/3. Phase 1 only needs the table layout above
  so this stays a cheap re-parent, not a schema fight.

## Phases

1. **Foundation (this plan).** `PlannedTrip` domain model + `planned_trips` table +
   repository; a Planner/Trips screen listing upcoming trips with add/edit/delete;
   tentative/booked status. Backup v7 carries planned trips.
   - **1b.** `planned_trip_evidence` + attach booking confirmations (reuse evidence
     picker + file store).
2. **Projections + what-if.** `SimulateTrips` use case: `realStays + planned →
   toSyntheticStay() →` re-run Schengen / 183 engines, diff vs. baseline. A clearly
   "projected" result on the Planner screen. What-if = edit a draft (memory-first),
   watch projections move, "Save as planned trips" commits.
3. **Visa awareness.**
   - **3a (done).** Trip-visa reminders: a scanner (`ScanForTripVisaRemindersUseCase`,
     lead buckets 60/30/14 days, dedupe store) mirrors the visa/document reminder
     stack — worker + triggers + a `trip_visa` notification channel; the notification
     deep-links to the Planner. Reuses `tripVisaStatus` (a visa expiring mid-trip
     reads as "needs a visa"). Skipped for Schengen-exempt citizens.
   - **3b (done).** Realized-trip evidence graduation: `matchRealizedTrips` (pure,
     tested) flags a trip that has begun and overlaps a same-country recorded stay.
     The trip editor then offers to move its booking evidence onto the stay — the
     file is re-anchored to the stay's country+dates (plan-7 anchoring, so it shows
     on the stay automatically) via `EvidenceFileStore.copyExisting`, and the
     now-realized plan is removed. Suggest-and-confirm; the evidence graduates from
     intent to presence corroboration.
4. **Optimizer + recommendations.**
   - **Optimizer (done).** `suggestBreachFixes` — when a plan breaches Schengen 90/180 or a
     183 limit, binary-search the minimal shorten of each offending trip that clears it
     (Remove when only full removal works), verified against `simulateTrips`. Surfaced in
     the what-if projection card as one-tap "Ways to get under" suggestions that apply into
     the working copy; the freed window then shows as a tappable gap to slot a cheaper trip.
     Note: adding a new trip can't *reduce* a breach in the independent-trip model, so fixes
     only ever trim the trips causing it.
   - **Recommendations (deferred).** Proximity / visa-ease "where could I go" suggestions
     need an external visa-requirement dataset (which passports need visas where) + geography
     — skipped until a maintained data source is chosen.

## Cross-cutting

- `SimulateTrips` and `PlannedTrip.toSyntheticStay()` are pure `commonMain` + tested;
  free on iOS.
- The synthetic stay carries a marker/confidence that keeps it out of anything that
  could persist or export it — it exists only for the duration of an engine call.
- Placement: reached from Stats for now (a dedicated bottom-nav tab is a later call).
