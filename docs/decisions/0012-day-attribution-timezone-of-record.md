---
title: "ADR 0012: Day attribution in the timezone of record"
summary: Every day with presence in a Country counts for it, crossing days for both sides, in a fixed timezone of record per Stay.
status: accepted
date: 2026-12-10
---

# ADR 0012: Day attribution in the timezone of record

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
Tax authorities and border rules count calendar days, but a day has different boundaries in different time zones,
and the device's zone changes as the user travels. If counts depended on the zone of the device that makes the
report, the same history would give different numbers in different places.

## Decision
- **Any presence counts as a day.** A Stay counts every calendar day from its arrival day to its departure day,
  both included. A **crossing day counts for both Countries**. Schengen 90/180 counts each day once, however many
  Schengen countries it touches.
- **Transit Days** (strictly between a crossing's departure and a later arrival) count for no Country.
- Days are counted in each Stay's **Timezone of Record**: the device's zone at the arrival for detected Stays; for
  manual and edited Stays, the Country's capital-city zone; UTC if neither is known.

## Consequences
- Reports are reproducible: the same history gives the same counts anywhere and at any time.
- Counting crossing days for both sides is conservative for limits (it never under-counts presence) and matches how
  many authorities count.
- In countries with several zones (US, Russia, Australia), a manual Stay near midnight can shift by a day. The error
  is limited to the hours around midnight; accepted for determinism.
