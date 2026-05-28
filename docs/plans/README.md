# UX/UI Improvement Plan

Four batches, ordered by leverage. Implement one batch at a time. Each batch file specs its items individually with open questions and a recommended in-batch order.

## Status

- [x] **Batch 1 — [Evidence quality](01-evidence-quality.md)** (items 1–4) — manual correction, gap warnings, confidence display, evidence chips. Item 4 was skipped as it was subsumed by item 3 once confidence became fully calculated from evidence.
- [x] **Batch 2 — [Predictive math](02-predictive-math.md)** (items 5–7) — Schengen next entry, residency projection, tax-year config
- [x] **Batch 3 — [Information architecture](03-information-architecture.md)** (items 8–10) — country detail, map view, tracking health
- [x] **Batch 4 — [Reliability & trust](04-reliability-trust.md)** (items 11–12) — backup status, auto-backup
- [x] **Plan 5 — [Day-level confidence](05-day-confidence.md)** — per-day evidence scoring, replacing the 3-band per-stay chip with a derived 4-band scheme
- [x] **Plan 6 — [Evidence dates + taxonomy](06-evidence-taxonomy.md)** — dates on evidence rows + 7-category taxonomy so the scorer can tie a flight booking to the actual flight day
- [ ] **Plan 7 — [Crossings as source of truth](07-border-crossings.md)** — `border_crossings` becomes the structural truth; `country_stays` deleted, stays derived; evidence anchored on (date, country) or on a crossing. Re-architecture (no legacy data to migrate)

## Working agreement

- Re-spec each item just before implementing — these files are starting points, not contracts.
- One batch in flight at a time.
- Each item gets its own commit (or a small group when it spans domain + UI).
- Tick the checkbox above when a batch is complete; take stock before starting the next.
