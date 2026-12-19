---
title: Review
summary: What a review of a NomadTrack change checks against, on top of the code-review skill's smell baseline, and where the review goes.
status: living
date: 2026-12-10
---

# Review

What a review of a change checks against, on top of the `code-review` skill's smell baseline. A documented rule here
always wins over the baseline.

## Standards sources

- [AGENTS.md](../../AGENTS.md): tests first, Kotlin conventions, platform constraints (permissions, foreground
  service, battery, offline geocoding), owner-decided paths.
- The ADRs the diff touches ([docs/decisions/](../decisions/)).
- [docs/spec/architecture.md](../spec/architecture.md): module boundaries - domain logic in `sharedLogic`, no
  Android types in `commonMain`, UI state in `androidApp` view models.
- [docs/glossary.md](../glossary.md): names, test names and visible text use the glossary's terms (rules in
  [domain.md](domain.md)); a drifted or invented term is a finding.

## What deserves extra scrutiny here

- **Evidentiary correctness:** day attribution, timezone of record, stay derivation, 183-day and Schengen counts.
  An off-by-one here is a wrong tax answer. Look for the test that pins the boundary.
- **Data integrity:** migrations (with `MigrationEquivalenceTest`), the ping chain, backup format versions and
  restore of older formats.
- **Privacy:** no location or document data leaves the device outside opt-in sync; no personal data in logs.
- **Battery and background limits:** no new wake-ups, continuous GPS or exact alarms without a reason.
- **UI changes:** the pull request re-records the screenshots in `androidApp/src/test/screenshots` when what a person
  sees changes, follows the [kit rule](design.md#kit-rule) (kit components are the only way to draw a button, header,
  icon, dialog or navigation item), and the Design Consultant reviews the light and dark pair (see
  [design.md](design.md)).

## Architecture review

The reviewer runs the read-only checklist in
[`.claude/agents/architecture-review.md`](../../.claude/agents/architecture-review.md) once per branch, after
`./gradlew gate` is green and before writing the verdict. It starts from a fresh context, reads the diff against
`main` and returns findings only; it changes nothing. Its seven checks, in order: module boundaries, evidentiary
correctness, privacy, battery, owner-only paths, shrinking baselines and the ADRs the diff touches.

## Checks the reviewer does not repeat

The pre-commit hook and CI (`./gradlew gate`) already enforce Detekt, lint, the tests and the screenshot goldens.
A review reads the result, it does not rerun or restate them.

## Draft pull requests

Pull requests open as drafts. The last agent review stage marks them ready for the owner
(`pc-implement`, `pc-code-review`, `pc-design-review`). If the issue has no agent review stage after yours, mark the
pull request ready yourself (`gh pr ready <number>`) before you hand the issue to the owner, and say so in your
comment.

## Where the review goes

The full review goes on the Paperclip issue; the pull request gets one short comment with the verdict, the number of
findings per axis and a link to the issue.
