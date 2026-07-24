# Plan 8 — Tamper-evident integrity: the ping hash chain

*Review §7.1. Started 2026-07-24.*

## What it proves, and what it deliberately doesn't

The chain converts "my app says I was in Germany on March 12" into "this GPS
record provably existed in this exact form when day X was sealed, and has not
been edited since." It covers the **automatic, objective record**: the
canonical ping subset per UTC day. It deliberately does **not** chain:

- **Crossings/stays** — they are *interpretations* and user-editable by design
  (merge, split, date edits rewrite crossing rows). Chaining them would break
  on every legitimate edit.
- **Evidence rows** — attaching/removing documents is the user's right.
  (Phase 2 idea: hash evidence *file bytes* at ingest and store the digest on
  the row — proves a file wasn't swapped later, without freezing the set.)

So the evidentiary story an auditor gets: *the raw location trace is
tamper-evident; stays and documents are interpretation and exhibits layered
on top of it.*

## Design

**Day granularity, UTC.** A day is sealable once it has ended in UTC
(`epochDay < todayUtc`). UTC keeps sealing zone-free and deterministic — the
same rule that makes `selectCanonicalPingIds` bucket in UTC.

**What's in a day's digest.** The canonical ping subset
(`selectCanonicalPingIds`, review §3.4) — NOT the raw set. This is the
load-bearing interplay with thinning: thinning only ever deletes pings that
were never part of a sealed digest, so sealed days remain verifiable forever.
The selection is idempotent (`canonical(canonical(x)) == canonical(x)`), so
sealing before or after thinning produces the identical digest.

**Serialization** is id-free and bit-stable: per ping
`timestampMs|latBits|lngBits|accBits|country|source|isMock|tz` (doubles via
`toBits()` hex — exact through SQLite REAL and backup JSON round-trips; ids
excluded because restore reassigns them), lines sorted lexicographically,
prefixed `v1|day=<epochDay>|n=<count>|`. Empty days seal too (digest over the
empty list) — the chain is *continuous*, so "no data that day" is itself a
sealed claim and a deleted day can't silently close the gap.

**Chain.** `chainHash = SHA-256("v1|" + prevChainHash + "|" + day + "|" + digest)`,
genesis prev = `"GENESIS"`. Stored in `ping_chain` (schema v15):
day_epoch PK, digest, prev_hash, chain_hash, ping_count, sealed_at.

**Sealing** runs in the tracking service alongside thinning (seal first),
self-throttled; each pass appends every unsealed day from
`max(lastSealed+1, firstPingDay)` through yesterday UTC in one transaction.

**Verification** recomputes everything from surviving pings: day continuity,
prev-link, digest, chain hash. First failure wins:
`GAP` (a sealed day is missing) · `LINK` (prev-hash mismatch — chain rows
edited) · `DATA` (digest mismatch — pings modified/inserted/deleted on a
sealed day) · `ROW` (chain hash doesn't match its own fields).

**Backup v6** carries the chain verbatim. Restore always wipes the chain with
the pings (a stale chain contradicting restored pings would be worse than no
chain); pre-v6 backups restore with an empty chain and history reseals from
the restored pings on the next pass — the new chain proves integrity from
that point on, which is the honest claim.

**Surfacing:** TrackingHealth row (sealed-through date + on-demand Verify) and
the PDF export footer prints the chain head (`day + first 16 hex of head`), so
a printed report binds to a verifiable chain state.

**Known limits** (documented, accepted): a device clock jumping backward
across UTC midnight can strand late pings on a sealed day (verify then flags
DATA — detection erring toward suspicion); sealing happens on-device, so the
chain proves *sequence and immutability since sealing*, not wall-clock time —
external anchoring (Supabase sync, or the chain head printed on periodic
PDF exports) upgrades that later.
