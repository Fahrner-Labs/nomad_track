# Plan 6 — Evidence dates + taxonomy

**Goal:** make every piece of evidence carry the date(s) it actually pertains to (not just `createdAt`), and tighten the type taxonomy to 7 semantic categories so the scorer can reason about *what each piece proves and when*. Today a flight booking attached six weeks after the flight contributes nothing useful — the scorer has no way to tie it to the actual flight day.

## Decisions locked in

1. **No backfill** — existing evidence rows keep null dates. Scorer treats null-dated evidence as "uniform across the stay" (today's behavior — no regression).
2. **7 top-level categories**, no sub-types. A free-text notes field on the evidence row covers any detail the user wants to remember.
3. **Date *range* picker, not two date fields** — Material 3 has `rememberDateRangePickerState` + `DateRangePicker`. Single-date categories collapse to start == end (or a separate single-date dialog — TBD in implementation).
4. **Niche categories fold into the existing seven** — see mapping below.

## Categories

| Category | Examples | Date model | What it proves |
|---|---|---|---|
| **BORDER_CROSSING** | passport stamp, boarding pass, flight booking, immigration record | single date (the crossing day) | crossed in/out on this date |
| **LODGING** | hotel reservation, Airbnb, rental contract, couch-stay note | date range | "I had a roof here" for those days |
| **DAILY_ACTIVITY** | restaurant receipt, Grab/taxi, ATM withdrawal, shop purchase, public transport ride | single date | spent money / moved around that day |
| **COMMUNICATION** | SIM card receipt, mobile bill, internet contract, ISP statement | date range | continuous presence over a billing period |
| **IDENTITY** | visa, residence permit, work permit, travel insurance, medical record, timesheet | date range | legitimacy / right-to-be / employment ties |
| **VISUAL** | geotagged photo, video | single date | point-in-space-and-time (geotag matching from Phase 3b applies here) |
| **OTHER** | catch-all | single date | weak generic |

### Niche-category folding (from the previous discussion)

- Insurance / medical → **IDENTITY** (documents legal coverage / status)
- Banking / ATM → **DAILY_ACTIVITY** (point-in-time spending)
- Work / timesheets → **IDENTITY** (employment tie to the country)

### Mapping from today's flat `EvidenceType` strings

| Old string | New category |
|---|---|
| `passport_stamp` | BORDER_CROSSING |
| `boarding_pass` | BORDER_CROSSING |
| `flight_booking` | BORDER_CROSSING |
| `hotel_booking` | LODGING |
| `transport_ticket` | DAILY_ACTIVITY |
| `receipt` | DAILY_ACTIVITY |
| `photo` | VISUAL |
| `other` | OTHER |

Mapping happens on read in `EvidenceType.fromDbValue` (or in a new `EvidenceCategory.fromDbValue` if we rename); old data deserializes cleanly without a migration.

## Schema (migration `6.sqm`)

```sql
ALTER TABLE evidence ADD COLUMN start_date_epoch_days INTEGER;
ALTER TABLE evidence ADD COLUMN end_date_epoch_days INTEGER;
```

- Both nullable. Existing rows = NULL on both.
- `LocalDate.toEpochDays()` (Int) widened to Long for storage.
- For single-date evidence, `end_date_epoch_days == start_date_epoch_days` (or `end` null — TBD; either works, I lean toward `end == start` so the scorer can use one branch uniformly).

## Scorer changes (`calculateDayConfidence`)

Inside the per-day loop, instead of `contributions = evidence.map { ... }`, filter by date coverage first:

```kotlin
for (e in evidence) {
    val coversThisDay = when {
        e.startDate == null -> true            // legacy null-dated → uniform across stay
        e.endDate == null -> e.startDate == date
        else -> date in e.startDate..e.endDate
    }
    if (!coversThisDay) continue
    // existing contribution rules apply, keyed off category
}
```

### Compounding (stretch goal for the same commit)

Today the scorer is `docFactor = max(contribution)`. With dated daily-activity evidence, multiple receipts across many days of a stay should *also* lift a stay-level signal so days without direct evidence read a touch higher (separate from neighbor-smoothing). For a first pass we can keep the max-only rule — adding compounding is a follow-up that we'll know we want once we see real receipts in the wild.

## UI changes

### Attach flow (StayDetail + ShareReceiver)

- Category chip row (7 options, replaces the existing 6-chip row)
- **Date control** below the chips:
  - For BORDER_CROSSING / DAILY_ACTIVITY / VISUAL / OTHER → single date picker, default today (or EXIF datetime for photos)
  - For LODGING / COMMUNICATION / IDENTITY → date range picker, default today–today
- Optional notes field
- Attach button

### Existing screens

- Stay detail's evidence list rows show the date / range under the type label
- PDF export gets a new column or two (date / range) — natural fit alongside the existing source column

### New shared component

`EvidenceDateInput` — a single composable that renders either a date picker dialog or a date-range picker dialog based on category. Wraps `rememberDatePickerState` / `rememberDateRangePickerState`.

## Phases

**Phase 1 — dates (high-value, contained):** ✅ DONE
- Schema migration adds the two columns
- `Evidence` model gains `startDate`, `endDate`
- Backup format gains the two fields (default null for older manifests)
- Attach flows get the date control (single date only — defer range UI)
- Scorer becomes date-aware (`coversThisDay` filter)
- Tests for date-coverage scoring

**Phase 2 — taxonomy + range UI:** ✅ DONE
- `EvidenceCategory` enum (7 values) added, `EvidenceType` deprecated or kept as legacy DB string layer
- Category chip row in UI replaces existing types
- Date-range picker for LODGING / COMMUNICATION / IDENTITY
- Old-string → new-category mapping in `fromDbValue`
- Display tweaks for stay-detail evidence rows and PDF export

The two phases keep landings small. Phase 1 is the structural win; Phase 2 is mostly UI + a renaming pass.

## Open questions deferred to implementation time

- **Single-date vs end==start vs end=null** — pick one consistent representation. Lean: `end=null` means single-date; `end=start` means an explicit "one-day range". Easier to query.
- **Range picker UX for IDENTITY** — a visa might be valid for 90 days but the user is sharing a receipt for the visa fee. Two separate dates: visa validity range and the day they paid the fee. For v1 we treat the evidence as "covers the visa validity range" and ignore the payment-day distinction. Note in the doc.
- **Stacking / compounding** — deferred, see scorer section above.

## Out of scope

- OCR / auto-extraction of dates from PDF receipts. Manual entry only for v1.
- Multi-evidence batch attach (sharing 5 photos at once). Already deferred from share-receiver scope.
- "Per-leg" semantics for multi-leg flight bookings. The user just attaches the same PDF twice with different dates — pragmatic, no data-model change.
