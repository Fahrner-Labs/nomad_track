---
title: "ADR 0015: Planned trips never enter the recorded history"
summary: Planned Trips feed only projections; they never enter day counts, exports or reports, though their files can move onto a recorded Stay.
status: accepted
date: 2026-12-10
---

# ADR 0015: Planned trips never enter the recorded history

## Status
Accepted – 2026-12-10. Recorded from plan 9 (trip planning); confirmed by the owner in Paperclip issue FAH-584
(grill round 1).

## Context
Planning helps the user avoid a Breach. But NomadTrack's value is that its record is fact. If intended days could
leak into the counts or reports, a report could show presence that never happened.

## Decision
- **The wall:** Planned Trips never enter the recorded history, the day counters, the CSV/PDF exports or the
  reports. Projections show planned days next to the factual count, never instead of it.
- The wall is about days, not documents: when a Planned Trip becomes a Realized Trip, NomadTrack suggests moving its
  booking Evidence onto the recorded Stay; it never applies that by itself.

## Consequences
- Reports stay pure fact; projections are clearly marked as such.
- The planner and the recorded history are two models that must not share counting code paths that persist planned
  days.
