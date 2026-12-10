---
title: "ADR 0013: Tamper-evident ping chain"
summary: Each finished UTC day's canonical pings are hashed and linked to the previous day, proving sealed pings are unchanged; nothing more is claimed.
status: accepted
date: 2026-12-10
---

# ADR 0013: Tamper-evident ping chain

## Status
Accepted – 2026-12-10. Recorded from plan 8 (integrity chain); the claim confirmed by the owner in Paperclip issue
FAH-584 (grill round 1).

## Context
A record kept on the user's own phone can be edited by the user. An authority may ask whether the location history
was changed afterwards. Full protection (trusted timestamps, a server notary) would break local-first
([ADR 0008](0008-local-first-no-server.md)).

## Decision
- Each finished UTC day is a **Sealed Day**: a SHA-256 hash over that day's canonical Location Pings (the ones that
  survive thinning, [ADR 0014](0014-ping-thinning.md)), linked to the previous day's hash. Days without pings are
  sealed too.
- **The claim is exactly this:** the pings of a sealed day are unchanged since it was sealed. It does not prove the
  wall-clock time of a ping and does not cover Border Crossings, Stays or Evidence.
- The PDF report prints the chain head. **No external anchoring** is planned.
- Backups from format version 6 restore the chain verbatim; restoring an older backup re-seals from the restore on.

## Consequences
- Editing or deleting a sealed ping breaks the chain visibly.
- Someone controlling the device could rebuild the whole chain from forged pings; only a chain head shared earlier
  (a sent PDF) limits that.
- Store text and reports must not claim more than this.
