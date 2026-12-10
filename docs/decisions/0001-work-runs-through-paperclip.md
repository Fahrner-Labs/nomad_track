---
title: "ADR 0001: Work runs through Paperclip"
summary: Work state, process and review live in Paperclip; the repository keeps durable product knowledge only.
status: accepted
date: 2026-12-10
---

# ADR 0001: Work runs through Paperclip

## Status
Accepted – 2026-12-10

## Context
NomadTrack started as a solo project driven from local Claude Code sessions: the handover lived in `CLAUDE.md`,
feature plans in `docs/plans/`, and progress as checkboxes in those plans. The repository moved to the Fahrner-Labs
organisation to be worked on by the same Paperclip agent team as DiveHub, which already runs this way.

## Decision
- Work state (tasks, specs, grilling, plans, discussion, review) lives in the Paperclip project `NomadTrack`. Process
  rules live in Paperclip (agent instructions, company skill library, review gate).
- The repository keeps durable product knowledge: `docs/spec/`, `docs/glossary.md`, `docs/decisions/`, and research a
  decision or the spec cites.
- `docs/plans/` was moved into Paperclip issues and removed from the repository; the former handover in `CLAUDE.md`
  became `AGENTS.md` (rules) and `docs/spec/architecture.md` (architecture).
- The owner reviews and merges every pull request; schema, migrations, ADRs, `LICENSE` and release signing are
  owner-decided paths enforced by `.github/CODEOWNERS`.

## Consequences
- Agents find rules in `AGENTS.md` and `docs/agents/`, work in Paperclip, and never keep product knowledge in memory.
- History of past plans stays reachable in git history (`docs/plans/` before this ADR).
- The same layout as DiveHub, which makes a shared project template possible later.
