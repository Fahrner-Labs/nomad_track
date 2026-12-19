---
title: Issue tracker
summary: Where agent skills find and publish work for NomadTrack - Paperclip, not GitHub Issues - and its conventions for specs, tickets and labels.
status: living
date: 2026-12-10
---

# Issue tracker: Paperclip

Work for NomadTrack is tracked in the Paperclip project `NomadTrack`
([ADR 0001](../decisions/0001-work-runs-through-paperclip.md)), not in GitHub Issues.

## Conventions

- A feature or epic is one Paperclip issue. Its spec is that issue's document `spec`; the grilling notes are its
  document `grill`, the ticket breakdown its document `tickets`.
- Tickets are child issues of that issue, with Paperclip's native blocking links (`blockedByIssueIds`). One ticket =
  one branch = one pull request.
- Each ticket is a vertical slice: once merged, a person can use what it adds, or it stays hidden until the ticket
  that completes it. Its tests are part of the same ticket (tests first).
- **Shared components (the kit):** when one issue builds a shared component, every other issue that uses it names
  that issue and the component, so nobody builds a second one.
- Language: English for everything written in the work. German lives only in the app's German string resources.
- Labels describe the kind of work, nothing else: `ui` (changes what a person sees in the app), `no-code` (no code
  change). Review stages are set by the review gate, never by hand or by a skill.
- No triage labels.

## Bugs

- **Clear bug** (what is wrong and what should happen instead fit in two sentences, no product decision): one issue,
  assigned to the Software Engineer, fixed with `pc-diagnose`. The issue says what happens, what is expected, which
  screen, and how to trigger it if known, and carries `ui` when the fix changes what a person sees.
- **Open questions** (maybe intended behaviour, several possible fixes, or more than one ticket of work): the issue
  goes to the Product Manager, who either cuts it straight into one ticket or grills first.
- Tracking and day-attribution bugs touch the app's evidentiary value: when in doubt, it is an open question.

## When a skill says "publish to the issue tracker"

Write the issue document or create the child issues through the Paperclip API (the `paperclip` skill). In a local
session without Paperclip access, write the text to a file and say where it is, so it can be added to the issue.

## When a skill says "fetch the relevant ticket"

Read the Paperclip issue (description, comments) and, for a ticket, its parent's `spec` document.
