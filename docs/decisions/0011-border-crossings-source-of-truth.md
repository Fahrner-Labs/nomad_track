---
title: "ADR 0011: Border crossings are the recorded truth, stays are derived"
summary: The database records Border Crossings; every Stay is derived from consecutive crossings and never stored.
status: accepted
date: 2026-12-10
---

# ADR 0011: Border crossings are the recorded truth, stays are derived

## Status
Accepted – 2026-12-10. Recorded from plan 7 (border crossings) in Paperclip issue FAH-584.

## Context
Originally stays were stored rows and crossings hung off them as evidence. Corrections meant splitting and merging
stays and moving evidence between them, and evidence for a crossing day (a flight receipt) belonged to no stay
cleanly. A crossing is the event; presence is what lies between two events.

## Decision
- **Border Crossings are stored; Stays are derived** from consecutive crossings and never stored (the stays table
  was dropped in migration 11).
- The first crossing is the Baseline Crossing set in onboarding; an Exit-only Crossing closes a Stay without opening
  one.
- Evidence is anchored to a Country and a date range, or to one Border Crossing, never to a Stay row.
- A user correction edits a crossing (source `edited`) or adds one (`manual`).

## Consequences
- Corrections are one edit; evidence survives every re-derivation.
- Everything that shows stays re-derives them; the derivation must stay deterministic and tested.
- The old `country_stays` data was not migrated (no users at the time).
