# Batch 2 — Predictive Math

**Goal:** turn the historical counters into forward-looking planning tools. The 90/180 and 183-day rules become useful when the app does the arithmetic.

## Items

### 5. Schengen next-safe-entry date ✅ DONE
Compute the earliest date the user could re-enter Schengen without breaching 90-in-180.

- **Algorithm**: from today, walk forward day-by-day; for each candidate entry date `D`, evaluate "how many Schengen days does a 180-day window ending at `D` contain (excluding `D` itself)?" The first `D` where that count is ≤ 89 is the answer for *1 day of headroom*; the first where ≤ 0 is "full 90 days available." Surface the more useful one — likely the latter, framed as "Next entry with full 90-day allowance: …" (or both).
- **Edge case**: user currently *inside* Schengen — the answer is "exit first; then…". Show as "Earliest re-entry after exit on YYYY-MM-DD".
- **Domain**: extend `CalculateSchengen.kt` with `nextSafeEntryDate(stays, referenceDate, allowance = 90)`. Pure + tests covering: fully outside Schengen, fully inside, hovering at threshold, multiple disjoint stays.
- **UI**: `SchengenCard` gains a second line — `Next 90 d available: 2026-04-15` (or hidden if user has plenty of headroom).
- **Files**: sharedLogic `CalculateSchengen.kt` + test, sharedUI `SchengenCard.kt` / `OverviewScreen.kt`.
- **Open Q**: cap the look-ahead — if the user is so deep into Schengen that the answer is 5 months out, surface `2026-09-12` or just `> 6 months`? Lean on actual date — precision matters.

### 6. Residency-risk projection ✅ DONE
"At your current cadence, you'll hit 183 days in DE around YYYY-MM-DD."

- **Algorithm**: cadence = days in country over the last `N` (e.g., 90) days, divided by `N`. Linear extrapolation from current count to threshold. Simple, transparent, easy to explain to a tax auditor.
- **Domain**: extend `Calculate183Days.kt` with `projectThresholdCrossing(stays, country, threshold, today, cadenceWindow)`. Pure + tests.
- **UI**: `Rule183Card` gains a sublabel — `Projected 183 d: 2026-08-12` (or hidden when cadence is zero / negative).
- **Files**: sharedLogic `Calculate183Days.kt` + test, sharedUI `Rule183Card.kt`.
- **Open Q**: cadence window — 90 d, 180 d, or year-to-date? Trade-off: shorter window reacts faster to recent travel but is noisier. Lean 90 d.

### 7. Tax-year boundaries ✅ DONE
Replace hardcoded `calendarYearWindow` with configurable tax-year start.

- **Domain**: replace `calendarYearWindow(year)` with `taxYearWindow(referenceDate, startMonth)`. Default startMonth = 1 (January). UK = 4, AU = 7, IN = 4, etc.
- **Preferences**: extend `UserPreferences` with `taxYearStartMonth: Int` (default 1).
- **UI**:
  - Settings: new row "Tax year starts in [Month]" — month picker.
  - `Rule183Ui.windowLabel` updates to "DE · home · tax year 2025/26" or "DE · home · 2026" depending on alignment with calendar.
- **Files**:
  - sharedLogic: `Calculate183Days.kt` (windowing helper), `UserPreferences.kt`.
  - androidApp: `AndroidUserPreferences.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt`.
- **Open Q**: month-only is enough for most countries; UK is April 6 specifically. Probably acceptable to round to April 1 for v1, with a footnote that it's the user's responsibility to interpret edge days correctly. Lean month-only.

## Recommended in-batch order

1. **#7 (tax-year config)** — foundation; #6's projection should respect this window. Cheap.
2. **#5 (Schengen next entry)** — high daily value, fully self-contained.
3. **#6 (183 projection)** — builds on #7; better once country-detail (Batch 3 #8) is the obvious home for it.

## Cross-cutting concerns

- All three are pure-function additions to existing use cases — no schema changes, no service layer changes.
- Each ships with tests in `commonTest`; no Android-specific work for the domain logic.
- Surface the new outputs cautiously: don't add three extra lines to every card. Where the answer is "you have lots of headroom," hide it.
