# AGENTS.md

For AI coding agents (any tool).

## Rule #1: where knowledge lives

Work runs through Paperclip ([ADR 0001](docs/decisions/0001-work-runs-through-paperclip.md)).

- **This repository** holds durable product knowledge: spec, glossary, architecture ADRs, research an ADR cites.
- **Paperclip** (project `NomadTrack`) holds work state: tasks, plans, discussion, review. Process rules live there too.
- **Agent memory** holds operational notes only, never product knowledge.
- Asked to "remember" something about the product: put it in `docs/` and say where.

## What NomadTrack is

An Android app (iOS later) that records which country its user was in on which day, automatically and offline,
as evidence for tax authorities and banks: 183-day rules, Schengen 90/180, visas, personal and travel documents.
Local-first: location data never leaves the device unless the user opts into sync. Treat everything it stores as
sensitive personal data.

## Where things are

Start at [docs/index.md](docs/index.md).

| Folder | Contents |
|---|---|
| `docs/spec/` | Architecture, modules, data model pointers, tracking pipeline |
| `docs/glossary.md` | Domain language |
| `docs/decisions/` | ADRs (`NNNN-title.md`, copy `template.md`) |
| `docs/research/` | Dated notes (`YYYY-MM-DD-topic.md`) that an ADR or the spec cites |
| `docs/agents/` | What agent skills read: issue tracker, domain docs, review, release, QA |

Modules: `sharedLogic` (KMP: domain, SQLDelight, use cases), `androidApp` (Android platform: Compose screens and
view models, tracking service, geofencing, permissions, notifications, Koin wiring, Android string resources).
The database schema lives in `sharedLogic/src/commonMain/sqldelight/` (`*.sq` tables, `N.sqm` migrations).

## Conventions

- English for everything written in the work: docs, code, commits, pull requests, issues, comments, grilling and
  question cards. German lives only in the product's German string resources.
- Markdown with YAML frontmatter (`title`, `summary`, `status`, `date`); relative links.
- ADRs only for decisions that are hard to reverse, surprising and a real trade-off; the discussion stays in the
  Paperclip issue and the ADR links to it. Don't re-litigate accepted ones without a new ADR.
- Kotlin: coroutines and Flow (no RxJava), repository pattern between UI and data, use cases for domain logic,
  `Result` for domain errors, an interface in `commonMain` with platform implementations before `expect`/`actual`.
- **Commits:** `Area: what changed (FAH-123)`, referencing the Paperclip issue. One ticket = one branch = one pull
  request. The owner reviews and merges; never merge or deploy yourself.
- **No AI attribution** in commits or pull requests: no `Co-Authored-By` trailers for AI tools, no "Generated with"
  lines.
- **Checks:** `./gradlew gate` before a commit (the pre-commit hook runs it; `scripts/agent-setup.sh` installs the
  hook). CI runs the same `./gradlew gate` on every pull request and is the gate. `gate` is the full
  `./gradlew check` of every module plus the debug build ([development.md](docs/development.md#the-gate)). Fix what
  Detekt and lint report; never grow a baseline or raise a threshold. A docs-only commit needs no check.
- The owner decides database migrations and schema (`**/*.sqm`, `**/*.sq`), `docs/decisions/**`, `LICENSE` and the
  release signing setup ([CODEOWNERS](.github/CODEOWNERS)); a task needing them without approval stops and hands
  back. Approval is the owner's review comment on the pull request.
- **License:** AGPL-3.0 ([LICENSE](LICENSE)); outside contributions need the CLA ([CLA.md](CLA.md)). The
  NomadTrack name and icon are not covered by the license.
- Keep this file short.

## Platform constraints (do not regress)

- `minSdk 34`: no version branching for permissions, foreground service types or the photo picker.
- Background location: foreground permission first, background permission requested separately with a rationale
  screen in between; the tracking service declares `FOREGROUND_SERVICE_LOCATION`.
- Permission timing: ask only at the moment the feature needs it, with the reason shown first; see
  [docs/agents/permissions.md](docs/agents/permissions.md).
- Battery: Significant Location Changes / geofencing and low-priority fused location, never continuous GPS. The
  battery-optimization exemption is explained in-app before it is requested.
- Reverse geocoding is offline (bundled Natural Earth boundaries). No network on the tracking path.

## Tests

- Tests first. Domain logic (stay derivation, day attribution, 183-day, Schengen, confidence) is tested in
  `sharedLogic/src/commonTest`; database and migration tests in `androidHostTest`.
- A new migration `N.sqm` comes with a passing `MigrationEquivalenceTest` (`verifyMigrations` is off because of a
  Windows bug).

## Agent skills

- Load the skills your task names and read their entry in [docs/skills.md](docs/skills.md#overrides) first; the stack
  skills are in the Paperclip company library, pinned to upstream commits.
- Issue tracker: Paperclip (specs as issue documents, tickets as child issues). See [docs/agents/issue-tracker.md](docs/agents/issue-tracker.md).
- Domain docs: single context, glossary `docs/glossary.md`, ADRs `docs/decisions/`. See [docs/agents/domain.md](docs/agents/domain.md).
- Review: standards and checklists a review checks against. See [docs/agents/review.md](docs/agents/review.md).
- Design review: how the Design Consultant gets the screenshot goldens. See [docs/agents/design.md](docs/agents/design.md).
- Roles: QA and the test device ([qa.md](docs/agents/qa.md)), releases and CI ([release.md](docs/agents/release.md)).

## Working with the owner

The owner knows TypeScript/Next.js/Supabase well and is newer to Kotlin and KMP: explain where Kotlin idioms differ
from TypeScript, skip beginner material. For a design decision with real trade-offs, present two options with a
recommendation instead of silently picking one.

## Working economically

- Search before reading; read parts, not whole files. `docs/index.md` and the glossary are searched, not read through.
- Keep long output out of the context: filter Gradle output or write it to a file.
- **Never saved on**: the checks before a commit or push, tests first, reading an ADR before changing it, reading the
  code around an edit.
