---
title: "ADR 0008: Local-first, no server"
summary: Everything NomadTrack records stays on the device; there is no account and no server; any sync is opt-in and needs its own ADR.
status: accepted
date: 2026-12-10
---

# ADR 0008: Local-first, no server

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
NomadTrack records where its user was, every day, which is sensitive personal data. The early plan included sync
through supabase-kt, but no sync code was ever written; Supabase and Ktor are only unused entries in the version
catalog. The README promises "no account, no server", and the one-time purchase
([ADR 0003](0003-one-time-purchase.md)) assumes no running service costs.

## Decision
- **Local-first, no server.** Location data, stays, evidence and documents never leave the device unless the user
  exports them (Backup, PDF, CSV, share).
- **No account.**
- Any sync is **opt-in** and needs its own ADR. supabase-kt is only a candidate.
- The unused Supabase and Ktor catalog entries are removed.
- **Backups are plaintext ZIP files today**, and the database is not encrypted. Passphrase-encrypted backups are a
  follow-up, not yet built.

## Consequences
- No backend to run, secure or pay for; no data processing agreement with a provider.
- A lost or wiped phone without a backup loses the record. The user is responsible for backups.
- Until backups are encrypted, wherever the user stores a backup file can read it. Release notes and store text
  must not claim encrypted backups.
- No network permission is needed for the core function.
