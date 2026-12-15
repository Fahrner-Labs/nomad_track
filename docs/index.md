---
title: Documentation index
summary: Folder-level map of NomadTrack's durable knowledge.
status: living
date: 2026-12-10
---

# Documentation index

Durable product knowledge lives here; work state (tasks, plans, discussion) lives in Paperclip
([ADR 0001](decisions/0001-work-runs-through-paperclip.md)). Search a folder instead of reading it through.

- [../PRODUCT.md](../PRODUCT.md) and [../DESIGN.md](../DESIGN.md): the design contract (users and principles; tokens, direction, decisions with status).
- [design/components.md](design/components.md), [design/icons.md](design/icons.md), [design/screens.md](design/screens.md), [design/styleguide.html](design/styleguide.html): the component kit and its names, the Lucide icon mapping, the register of every screen with its mockup, the style guide.
- [spec/architecture.md](spec/architecture.md): modules, layers, the tracking pipeline and where the data model lives.
- [spec/schengen-forecast.md](spec/schengen-forecast.md): the Schengen forecast (Estimate · if you keep staying), its no-forecast cases and spec tests.
- [glossary.md](glossary.md): domain language. Tests and interfaces use its terms.
- [decisions/](decisions/template.md): ADRs, numbered `NNNN-title.md`, copied from `template.md`. Only decisions that
  are hard to reverse, surprising and a real trade-off.
- [research/](research/): dated notes (`YYYY-MM-DD-topic.md`) that an ADR or the spec cites.
  - [2026-07-23-codebase-review.md](research/2026-07-23-codebase-review.md): full codebase review (correctness,
    platform, performance, duplication, architecture, UX, feature ideas).
  - [2026-07-24-ui-modernization-brief.md](research/2026-07-24-ui-modernization-brief.md): the visual modernization
    brief (implemented).
- [development.md](development.md): setup, the check, hooks, CI.
- [releases.md](releases.md): cutting, signing and publishing an Android release.
- [skills.md](skills.md): the installed agent stack skills, the source bar and the project overrides that win over
  them.
- [agents/](agents/): what agent skills read here - [issue-tracker.md](agents/issue-tracker.md) (Paperclip),
  [domain.md](agents/domain.md) (glossary and ADRs), [review.md](agents/review.md),
  [design.md](agents/design.md) (screenshot goldens), [qa.md](agents/qa.md), [release.md](agents/release.md).
