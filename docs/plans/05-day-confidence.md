# Plan 5 — Day-level confidence

**Goal:** replace the per-stay LOW/MEDIUM/HIGH chip with a per-day evidence score, then derive each stay's badge as the average of its days. The question the score answers is *"can we defensibly claim presence on this day?"*, not *"is this day documented to the second?"* — a perpetual traveler won't have 100% coverage on most days, and that should still read as Strong.

## Bands (4-level)

Extend the existing `StayConfidence` enum from three values to four:

```
LOW       0.00–0.39   weak — would not survive scrutiny
MEDIUM    0.40–0.59   moderate — defensible with some gaps
HIGH      0.60–0.79   strong — well-evidenced
VERIFIED  0.80–1.00   stamps + bookings + pings line up
```

Bands are absolute thresholds (not percentiles) — the user is "happy" at HIGH and aiming for VERIFIED where it matters, not chasing a moving target.

## Scoring inputs (per-day, computed pure)

Each factor contributes a 0..1 weighted partial. Weights are starting points; tune after phone testing.

### Direct evidence (signals tied to the day itself)

1. **Ping coverage** (w = 0.40)
   Split day into 4 buckets (00–06, 06–12, 12–18, 18–24). Score = fraction of buckets containing ≥ 1 geocoded ping in the target country. Even spread > clustered. The 6h poll cadence makes 3–4 buckets the "honest" baseline.

2. **Document overlap** (w = 0.40)
   - **Passport stamp** (entry or exit): contributes 1.0 on the stamp day only — it's a boundary signal, not a day-range signal.
   - **Hotel / rental booking**: covers every day in its range, contributes 0.8.
   - **Boarding pass / flight ticket**: covers the travel day, contributes 0.8 (and *negatively* covers the destination side until that ticket date).
   - **Photo with geotag in-country**: contributes 0.6 for that day.
   - **Photo without geotag**: contributes 0.2 (still presence-evidence, weakly).
   - Take the max of all overlapping documents for the day, not the sum.

### Smoothing (cross-day)

3. **Neighbor inference** (w = 0.20, asymmetric)
   Pass 2 over the computed raw scores. A day with raw < 0.5 gets pulled up toward the average of its neighbors when the neighbors are ≥ HIGH **and same country**. A high day surrounded by lows is *not* pulled down — that masks real anomalies.

### Source-quality multiplier (≤ 1.0, multiplies the final score)

4. **Mock-location detection**: any ping on the day flagged `Location.isFromMockProvider` → multiplier × 0.5 on the ping-coverage contribution. Tracked via a new `is_mock INTEGER NOT NULL DEFAULT 0` column on `location_pings`.
5. **GPS accuracy floor**: pings with `accuracy > 1000m` contribute half-weight; pings without an accuracy field contribute three-quarter weight.
6. **Cross-border travel evidence**: a flight ticket / passport stamp on day X *raises* its own day's score even if pings are sparse — the document explains the discontinuity.

## Per-stay confidence = average of day scores

The per-stay chip becomes a mechanical average of the stay's day scores, mapped onto a band. No more user override, no more `calculateManualStayConfidence` evidence-count rule — the day calculator subsumes it. The existing `StayConfidence` column on the table stays, but it's derived on read now; we don't write to it from the manual-edit flows.

> Migration concern: the stored confidence on existing rows reflects the old rules. The first time the day calculator runs over a stay, the displayed band may change. We accept this drift — the new computation is more defensible.

## Storage model

**Phase 1**: on-the-fly compute. `calculateDayConfidence(stay, pings, evidence, daysAround)` is pure; cache results inside the VM combine. No new tables.

**Phase 4** (only if needed): persisted `day_confidence(date, country_code, score, factors_json)` for PDF appendix + cross-stay aggregation.

## Schema change today (per decision #4)

Add `is_mock INTEGER NOT NULL DEFAULT 0` to `location_pings` via `4.sqm`. Wire `Location.isFromMockProvider` into `LocationTrackingService.handleLocation` so new pings get the flag. Don't *use* the flag yet — but the column is populated when we start.

## UI surface area (phased)

**Phase 1** ✅ DONE
- `StayDetailScreen` adds a "Day-by-day evidence" section: a small heatmap or list of day rows showing each day's band color. Tap a day → modal/dialog with the per-factor breakdown.
- StayDetail hero shows the derived (avg-of-days) band. Stay-list chips still use the legacy column value — chip migration deferred until the new scoring is validated on the phone.

**Phase 2** ✅ DONE
- Neighbor smoothing inside `calculateDayConfidence`.
- `OverviewScreen` gets a "N weak days in last 90 d" row (count of days with band == LOW).
- Tap → dedicated WeakDays screen + route. Tap a day → opens its stay in StayDetail.

**Phase 3** ✅ DONE (3a + 3b)
- 3a: per-ping accuracy ladder + mock-location halving inside the scorer.
- 3b: photo EXIF extraction + offline geocode at insert time, geotag_country_code on the evidence row, scorer boosts matching photos to 0.60.
- Weight tuning based on phone-testing feedback is still pending and naturally lives outside the phase commits.

**Phase 4** (optional)
- Persisted `day_confidence` table.
- PDF appendix: a per-day breakdown table for the export period.

## Open questions deferred to implementation time

- How to render a 30-day heatmap on a phone screen (single row × 30 cells with band-color squares is probably fine).
- Whether stays without any pings AND no documents should show as LOW or be flagged as a different state entirely (e.g., "Unevidenced"). For now: LOW.
- Whether to show *raw scores* (0..1) anywhere in the UI or only bands. My lean: bands only in UI, raw available in per-day breakdown for the data-curious.

## Out of scope for this plan

- Actually validating document contents (e.g., OCR'ing stamps to verify the date). The user is trusted; we score how *defensible* their attestation is, not whether it's true.
- Cross-user / cloud comparison. Local-only.
