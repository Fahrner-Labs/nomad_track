---
title: Schengen forecast
summary: How the dashed "Estimate · if you keep staying" line on the Schengen chart is computed, when it is not shown and why, the copy keys, edge cases and the spec tests.
status: accepted
date: 2026-12-14
---

# Schengen forecast

The Schengen chart on Today shows a dashed line to the day the 90/180 count is expected to reach 90 if the user
stays in the area. It is labelled **Estimate · if you keep staying**. The owner decided it on 2026-12-14
([DESIGN.md](../../DESIGN.md), "Mockup round 2"); this document specifies it. It was written in FAH-662 and is
built in FAH-671. The tests in `sharedLogic/src/commonTest/.../usecase/SchengenForecastTest.kt` are the
executable form of this document.

The forecast is a **projection**. It never enters the recorded history, the day counters, exports or reports
([ADR 0015](../decisions/0015-planned-trips-behind-the-wall.md)), and it never changes the card's status level.
Levels use recorded days only.

## What is law and what is the app's rule

| Rule | Source |
|---|---|
| At most 90 days of stay in any 180-day period; each day of stay is checked against the 180-day period that ends on it | **Law**: Schengen Borders Code, Regulation (EU) 2016/399, Art. 6(1) |
| Who is exempt (EU, EEA and Swiss citizens) | **Law**, as the app models it in `SCHENGEN_EXEMPT_CITIZENSHIPS` |
| Which countries are "the area" (29 members plus Monaco, San Marino, Vatican; not Andorra or Cyprus) | **App rule** following the law, in `SCHENGEN_COUNTRIES` |
| Any presence counts as a day, crossing days count, each day once, in the Stay's Timezone of Record | **App rule**, [ADR 0012](../decisions/0012-day-attribution-timezone-of-record.md) |
| Weak Days count like any other day | **App rule**, follows from ADR 0012 ("any presence counts") |
| Planned Trips never count | **App rule**, [ADR 0015](../decisions/0015-planned-trips-behind-the-wall.md) |
| The forecast itself: assume presence every day from today, replay the window | **App rule** (owner, 2026-12-14). The law has no forecast |
| 14 Recorded Days minimum, the horizon, the order of the no-forecast reasons | **App rule** (this document; owner decisions below) |

## Inputs and outputs

`forecastSchengenLimit(stays, today, schengenApplies, now, horizonDays, schengenCountries)` in `sharedLogic`
(`domain/usecase/SchengenForecast.kt`). It takes the same inputs as `calculateSchengenDays`, plus:

- `today`: the date the caller shows as today (Today uses the device zone, as `PeriodStats` does).
- `schengenApplies`: `!isSchengenExempt(citizenships)`, as the view models compute it now.
- `horizonDays`: defaults to `SCHENGEN_FORECAST_HORIZON_DAYS` (60).

It takes `CountryStay`s only. A Planned Trip is a different type, so it can't reach the forecast.

It returns one of:

- **`Estimate`**
  - `limitDate`: the first day on or after today whose 180-day window holds 90 presence days.
  - `usedToday`: the count today.
  - `straightLineDate`: `today + (90 - usedToday)`, where a straight line at one day per day would reach 90.
  - `projection`: one `(date, count)` point per day from today to `limitDate`, both included. This is the dashed
    line.
- **`Unavailable(reason, recordedDays)`**: the reason is used for the one-sentence copy, and `recordedDays` for
  "Today is day 9".

## The counting rule

1. **Recorded Schengen days.** The set `calculateSchengenDays` counts: every calendar day from a Stay's arrival
   day to its departure day (an open Stay runs to `now`), in the Stay's Timezone of Record, for Stays whose
   country is in the area. Days after `today` are cut off. A day counts once, however many Stays touch it.
   Confidence plays no part.
2. **Assumed days.** Every day from `today` onwards is a presence day. Today counts even if the current Stay's
   zone has not reached it yet (see Time zones).
3. **Count on day D** = the number of distinct days in (1) ∪ (2) that lie in `[D − 179, D]`. This is the existing
   window: 180 days, D included.
4. **Walk.** Start at D = today. If the count is 90 or more today, there is no forecast (`LIMIT_ALREADY_REACHED`).
   Otherwise step one day at a time: the new day adds one, and the day that leaves the window (D − 180) drops one
   if it was a presence day. The first D with count ≥ 90 is `limitDate`. If D passes `today + horizonDays` first,
   there is no forecast (`NOT_WITHIN_HORIZON`).

The count rises by one per day at most, so `limitDate` is the first day it equals 90, and `limitDate` is never
earlier than `straightLineDate`. Continuous presence reaches 90 within 90 days at the latest, so a horizon of 90
days or more would make `NOT_WITHIN_HORIZON` impossible. The horizon has to be below 90.

**What the date means.** On `limitDate` the user has stayed 90 days in the window, which the law still allows.
The next day is an overstay unless a day leaves the window that day. The copy therefore says the limit is
*reached* on that date. It doesn't say the user must leave by then (owner decision 3).

## When no forecast is shown

The checks run in this order, and the first that applies wins:

| # | Reason | Condition | What the user sees |
|---|---|---|---|
| 1 | `NOT_APPLICABLE` | `schengenApplies` is false | No Schengen card at all (the app's behaviour today, DESIGN.md "Is it fixed to Schengen?"). No sentence, no copy key |
| 2 | `TOO_FEW_RECORDED_DAYS` | Fewer than 14 Recorded Days | The little-data state: no chart, a progress bar and `schengen_forecast_none_little_data` |
| 3 | `NO_CURRENT_STAY` | No open Stay (no Stay with an empty departure) | `schengen_forecast_none_no_current_stay` |
| 4 | `OUTSIDE_AREA` | The current Stay is in a country outside the area | `schengen_forecast_none_outside` |
| 5 | `LIMIT_ALREADY_REACHED` | The count today is 90 or more | The card shows the limit itself (Limit reached or Overstay). `schengen_forecast_none_limit_reached` |
| 6 | `NOT_WITHIN_HORIZON` | 90 is not reached by `today + 60` days | `schengen_forecast_none_not_near` |

**Recorded Days** are the distinct calendar days on or before today that any Stay covers, in any country,
counted like (1) above. Days in a gap between Stays are not Recorded Days. The 14-day minimum is shared with the
charts (DESIGN.md "Little data"). The Today redesign (FAH-668) should use the same `recordedDays`, so the
progress bar and the forecast agree.

The current Stay is the open Stay with the latest arrival. Normally there is one.

Today shows the Schengen card (and with it the no-forecast sentence) only when Schengen applies and either the
current Stay is in the area or there are at least 14 Recorded Days. When the current Stay is outside the area or
there is no open Stay, that card is a calm (Normal) row, never the hero, and its `daysUsed` is still the recorded
Schengen count.

## Copy keys

These are Android string resources in the `strings` file of the Today screen. FAH-671 adds them in English and
German. The English below is the mockup's wording ([mockup](../design/FAH-658/mockup.html), sheet `r2-forecast`).

| Key | English | Used when |
|---|---|---|
| `schengen_forecast_label` | Estimate · if you keep staying | Label on the dashed line |
| `schengen_forecast_estimate` | **Estimate** · if you keep staying, the limit is reached about %1$s. | Estimate, `straightLineDate == limitDate` |
| `schengen_forecast_estimate_window` | **Estimate** · if you keep staying, the limit is reached about %1$s. Old days leave the window on the way, so that is later than a straight line from today (%2$s). | Estimate, `straightLineDate < limitDate` |
| `schengen_forecast_row` | %1$d days left · limit about %2$s (estimate) | Compact row when Schengen is not the hero |
| `schengen_forecast_none_little_data` | Charts and forecasts appear after 14 days of recording. Today is day %1$d. | `TOO_FEW_RECORDED_DAYS` |
| `schengen_forecast_none_no_current_stay` | **No forecast.** No current stay is recorded; a forecast needs one. | `NO_CURRENT_STAY` |
| `schengen_forecast_none_outside` | **No forecast.** You are outside the Schengen area now; a forecast needs a current stay. Planned trips are projected on Trips. | `OUTSIDE_AREA` |
| `schengen_forecast_none_limit_reached` | **No forecast.** All 90 days are used. | `LIMIT_ALREADY_REACHED` |
| `schengen_forecast_none_not_near` | No limit is near. A forecast appears when one gets close. | `NOT_WITHIN_HORIZON` |

Dates use the short day-month format of the locale ("11 Jan"), with the year when it differs from today's.
TalkBack reads the full date and the word "estimate" (FAH-671).

## Edge cases

- **Stay gaps.** Gap days are not presence. Only presence days leave the window, so the count stays flat only
  while recorded days are leaving (F6). Gaps are not Recorded Days either (N2).
- **Boundary day.** A day on `today − 179` is in today's window and leaves it tomorrow (F5). A crossing day counts
  once for the area, however many Schengen countries it touches. A crossing out of the area still counts on the
  crossing day (F7, ADR 0012).
- **Time zones.** Recorded days are dated in each Stay's Timezone of Record (ADR 0012). Assumed days are plain
  dates from `today`. If the current Stay's zone is still on yesterday while the device is on today (Canary
  Islands stay, device in Berlin after midnight), today is still counted (F10). In that case `usedToday` is one
  more than `calculateSchengenDays` for today. The chart starts the dashed line at `usedToday`. In every other case
  the two are equal (F1).
- **Retroactive edits.** The forecast is a pure function of the current Stays. It is recomputed whenever they
  change and never stored. Adding, editing or deleting a past Stay moves the date (F9).
- **Weak Days** count (F8). Excluding them would make the dashed line start below the card's own count.
- **Planned Trips** never count, and the forecast ignores them even when one leaves the area next week. The
  forecast is the "if you keep staying" case. Planned trips have their own projection on Trips (ADR 0015).
- **Limit exactly on the horizon** is shown (F4). One day beyond it is not (N6).

## Test cases

Today is 2026-12-14, `now` is 12:00 UTC, and the horizon is 60 days unless stated. Stays run from arrival day to
departure day, both included. "Open" means a current Stay.

| Id | Stays | Expected |
|---|---|---|
| F1 | DE 27 Jun–12 Jul 2026; FR open since 14 Oct (the DESIGN.md sample) | Used 78; straight line **26 Dec**; limit **11 Jan 2027**; 29 points; 87 on 23 Dec, flat to 8 Jan, 88 on 9 Jan; `usedToday` equals `calculateSchengenDays` |
| F2 | DE open since 26 Oct | Used 50; limit 23 Jan 2027 = straight line |
| F3 | DE open since 17 Sep | Used 89; limit 15 Dec |
| F4 | DE open since 15 Nov | Used 30; limit 12 Feb 2027 (exactly today + 60) |
| F5 | IT 18–27 Jun; DE open since 11 Oct | Used 75; 75 on 15 Dec (18 Jun has left); 76 on 25 Dec; straight line 29 Dec; limit 8 Jan 2027 |
| F6 | ES 1–5 Jul; ES 20–24 Jul; DE open since 11 Oct | Used 75; 88 on 27 Dec and 1 Jan; limit 3 Jan 2027 |
| F7 | F1 with GB 12 Jul–14 Oct between | Limit 11 Jan 2027 (unchanged) |
| F8 | F1 with every Stay Low confidence | Limit 11 Jan 2027 (unchanged) |
| F9 | F1 plus a manual IT 1–10 Aug | Used 88; limit 16 Dec |
| F10 | ES open since 1 Dec, zone Atlantic/Canary; today 15 Dec; now 14 Dec 23:30 UTC; horizon 90 | Used 15 (today counted); limit 28 Feb 2027 |
| F11 | DE open since 1 Dec (14 Recorded Days) | No forecast, `NOT_WITHIN_HORIZON`; with horizon 90, limit 28 Feb 2027 |
| N1 | F1 with `schengenApplies = false`; also a single GB day | `NOT_APPLICABLE`, which wins over everything |
| N2 | DE open since 2 Dec | `TOO_FEW_RECORDED_DAYS`, 13 days |
| N2 | GB 22 Nov–1 Dec; DE open since 12 Dec | `TOO_FEW_RECORDED_DAYS`, 13 days (gap not counted) |
| N2 | GB 1 Nov–10 Dec; DE open since 10 Dec | `NOT_WITHIN_HORIZON`, 44 Recorded Days (days outside the area count) |
| N3 | DE 1 Oct–10 Dec, nothing open | `NO_CURRENT_STAY` |
| N4 | DE 1 Oct–10 Dec; GB open since 10 Dec. Also AD open, CY open | `OUTSIDE_AREA` |
| N5 | DE open since 16 Sep | Used 90: `LIMIT_ALREADY_REACHED` |
| N6 | DE open since 16 Nov | Used 29, 90 on 13 Feb: `NOT_WITHIN_HORIZON` |

The tests were checked twice: against a throwaway reference implementation, where all 23 passed (it was not
committed), and against the stub, where all 23 failed.

**How the gate stays green.** The test class carries `@Ignore` (kotlin.test), so `./gradlew gate` skips it while
the stub throws `NotImplementedError`. FAH-671 implements `forecastSchengenLimit`, removes the `@Ignore` line and
the stub's `@Suppress("UnusedParameter")`, and changes nothing else in the tests unless this document changes
first.

## The 183-day rule: no forecast

The forecast should not apply to the 183-day rule, and nothing here builds it.

- The 183-day rule counts days in a **Tax Year**, a fixed window ([glossary](../glossary.md)). No day leaves it
  during the year, so "if you keep staying" is exactly a straight line, `today + (183 − used)`, when that falls
  inside the Tax Year. The problem the window replay solves doesn't exist there.
- Reaching 183 days is **Limit reached**, not a violation (DESIGN.md, owner's terms). NomadTrack does not decide
  tax residence ([glossary](../glossary.md), Home Country). A dated estimate of when someone "becomes resident"
  would read as tax advice.
- Some treaties count 183 days in *any* 12-month period, which is a rolling window. The app models the simplified
  Tax Year only. A rolling variant would need this algorithm, but it would also be a new counting rule, which is
  the owner's decision and an ADR. It is not part of this spec.

If the owner wants a hint later, it is one line of copy on the 183-day card ("at this pace, 183 days about
3 Jun"), a separate issue, and none of the code here.

## Owner decisions

Decided by the owner on FAH-662, 2026-12-14. Each answer took the recommended option.

1. **Horizon: 60 days.** The forecast appears when the limit is at most 60 days away. Beyond that, the card says
   "No limit is near."
2. **Recorded Days: distinct days covered by recorded Stays**, in any country, gap days excluded (glossary,
   Recorded Day).
3. **Wording: "the limit is reached about <date>".** It states a count, not advice. The copy never says "your last
   day".
