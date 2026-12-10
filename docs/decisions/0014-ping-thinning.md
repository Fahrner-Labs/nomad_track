---
title: "ADR 0014: Ping thinning after 180 days"
summary: Pings older than 180 days are thinned to the best ping per Country per 3-hour UTC window; the rest is deleted for good.
status: accepted
date: 2026-12-10
---

# ADR 0014: Ping thinning after 180 days

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
Raw pings were never pruned, so the table, backups, restores and health scans kept growing. Aggregates would shrink
it but are not raw evidence, and the ping chain ([ADR 0013](0013-tamper-evident-ping-chain.md)) must stay
verifiable.

## Decision
- Pings older than **180 days** are thinned to the **canonical subset**: per Country and 3-hour UTC window, the ping
  with the highest weight (then the earlier time, then the lower id). All others are **deleted permanently**.
- The surviving pings are untouched raw records, not aggregates.
- The ping chain seals exactly this canonical subset, so thinning never deletes a sealed ping.

## Consequences
- Storage and backup size stay bounded.
- Thinning is irreversible: old days keep fewer pings, and their ping counts shrink by design.
- Day Confidence for old days stays the same, except in rare cases in zones with :30 or :45 offsets, bounded at one
  6-hour bucket of one day.
- Changing the canonical rule later would break verification of already sealed days.
