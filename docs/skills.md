---
title: Agent skills
summary: The stack skills in the Paperclip company library pinned to upstream commits, how to vet one, and the project rules that win over them.
status: living
date: 2026-12-18
---

# Agent skills

Rule (see [AGENTS.md](../AGENTS.md#agent-skills)): load the skills your task names. Before using one, read its entry
under [Overrides](#overrides). The stack skills live in the Paperclip company library, pinned to upstream commits,
not in this repository. Role-specific and generic engineering skills live there too (see
[Generic engineering skills](#generic-engineering-skills)).

## How to search, vet and install

- Search: `npx skills find <topic>`, or browse [skills.sh](https://skills.sh/).
- **Source bar:** install only a skill from the platform or library owner - Google's `android/skills`, Gradle, Koin,
  the Roborazzi author (`takahirom`) - or from `chrisbanes/skills`. Install counts are not a signal; a popular
  third-party skill is still a third party.
- Vet: the author and their affiliation, the repository's last activity, every bundled file (`SKILL.md` and
  `references/`), no scripts and no remote fetches, and the overlap with the skills we already have. A skill that
  fails is not installed; say why on the Paperclip issue.
- A new skill is vetted on a Paperclip issue and the CTO imports it into the library at a 40-character commit.
  Updating a skill means a new import at a new commit, vetted the same way.
- Never fork a library skill to change it; project adjustments go under [Overrides](#overrides).

## In the Paperclip library

| Skill | Source | Pin | Path | For | Since |
|---|---|---|---|---|---|
| koin | insertkoinio/koin-skills | 1366a31c1619af3b240e2e262d70f4c69dc99bc7 | `plugin/skills/koin` | dependency injection, modules and view-model wiring | 2026-12-11 |
| gradle-best-practices | gradle/gradle-skills | 6d30a9c0dcf863a421f4a0895e34c6a40c844fb1 | `skills/gradle-best-practices` | auditing and changing Gradle builds | 2026-12-11 |
| android-permissions-security | android/skills | 3b5552aefa4cdf0fe5996a002ff4dea7f0e14fe9 | `security/android-permissions-security` | permissions and exported-component security | 2026-12-11 |
| edge-to-edge | android/skills | 3b5552aefa4cdf0fe5996a002ff4dea7f0e14fe9 | `system/edge-to-edge` | system bars, insets and the IME | 2026-12-11 |
| jetpack-compose-performance | android/skills | 3b5552aefa4cdf0fe5996a002ff4dea7f0e14fe9 | `jetpack-compose/jetpack-compose-performance` | diagnosing Compose jank and recomposition | 2026-12-11 |
| compose-state-and-effects | chrisbanes/skills | 7e993ebc2ac3346271625037c856769bcd345dd8 | `skills/compose-state-and-effects` | state ownership, hoisting and effects | 2026-12-11 |
| kotlin-concurrency-and-flow | chrisbanes/skills | 7e993ebc2ac3346271625037c856769bcd345dd8 | `skills/kotlin-concurrency-and-flow` | coroutine scopes, Flow state and events | 2026-12-11 |
| compose-ui-testing-patterns | chrisbanes/skills | 7e993ebc2ac3346271625037c856769bcd345dd8 | `skills/compose-ui-testing-patterns` | Compose UI and screenshot tests | 2026-12-11 |
| roborazzi | takahirom/roborazzi | 561cc00d9c493ba0ec7e46dae667cac227dcf88d | `skills/roborazzi` | Roborazzi tasks, capture API, previews and troubleshooting | 2026-12-11 |

Run `python3 scripts/check-skill-pins.py` to check every Pin and `<Path>/SKILL.md` through the GitHub REST API (uses `GITHUB_TOKEN` if set; CI runs it on pull requests), and `python3 scripts/check-skill-pins.py --library` (with `PAPERCLIP_API_URL`, `PAPERCLIP_API_KEY` and `PAPERCLIP_COMPANY_ID`) in review whenever this table changes and after every pinned import to check the Paperclip company library.

## Areas without a skill

Don't search again for these without a reason. Their rules are in [AGENTS.md](../AGENTS.md) (platform constraints)
and [spec/architecture.md](spec/architecture.md).

- Kotlin Multiplatform
- SQLDelight (schema, queries, migrations)
- background location, foreground services and geofencing
- WorkManager
- MapLibre Android
- Android accessibility
- Robolectric

Not installed on purpose: `android/skills` `testing-setup`, which is built around Hilt and Android Studio preview
screenshots instead of our Koin and Roborazzi setup.

## Generic engineering skills

`domain-modeling`, `codebase-design` and `karpathy-guidelines` live in the Paperclip company library, not in this
repository. Their path overrides are in [agents/domain.md](agents/domain.md).

## Overrides

Where a skill and this project disagree, these rules win.

The post-FAH-604 layout ([spec/architecture.md](spec/architecture.md)): Compose screens in
`androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/screens/`, view models in
`androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/viewmodel/` and
`androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/viewmodel/`, Compose UI tests in
`androidApp/src/test/kotlin/com/fahrnerlabs/nomadtrack/screenshot/` with their goldens in
`androidApp/src/test/screenshots/`. `sharedLogic/src/commonMain/` is multiplatform: no Android types there; platform
code goes in `sharedLogic/src/androidMain/` or `iosMain/`.

A link inside an installed skill to a sibling skill that is not installed (`compose-performance`,
`compose-focus-navigation`, `kotlin-control-flow`, `gradle-run`) is not a rule and is not followed.

- **koin**: Koin 4.1 DSL modules (no Koin Annotations, no Hilt); constructor injection; view models through
  `koin-compose-viewmodel` and living in the two `viewmodel/` paths above. Its setup/migration advice does not
  apply. It is not a source of versions or runtime tooling here: Koin versions come from the version catalog, not a
  Maven lookup, and the app adds no Kotzilla instrumentation.
- **gradle-best-practices**: `./gradlew gate` is the check; never grow a Detekt or lint baseline or raise a
  threshold. Its build refactors (convention plugins, configuration cache and the like) are not done as a side
  effect of an unrelated ticket.
- **android-permissions-security**: `minSdk 34`, no version branching. Background location: foreground permission
  first, background separately with a rationale screen in between. Photo picker, no storage permission.
- **edge-to-edge**: applies as written; `enableEdgeToEdge()` is already called.
- **jetpack-compose-performance**: correctness and readability first; a performance change names the measured
  problem.
- **compose-state-and-effects**: UI state comes from view models through the repository pattern; no data access
  from composables. A screen lives in `ui/screens/` and takes its state from a view model, never from a repository or
  database directly.
- **kotlin-concurrency-and-flow**: coroutines and Flow only (no RxJava); `Result` for domain errors; tests with
  `kotlinx-coroutines-test` and Turbine.
- **compose-ui-testing-patterns**: tests first; Compose UI tests and their goldens live under
  `androidApp/src/test/` (paths above); test names use the glossary's terms ([glossary.md](glossary.md)).
- **roborazzi**: the tool reference for our screenshot setup, not a workflow of its own. `androidApp` applies the
  Roborazzi Gradle plugin and renders the main screens on the JVM with Robolectric. `./gradlew gate` (and CI) verifies
  them with `:androidApp:verifyRoborazziDebug`. A deliberate UI change re-records with
  `./gradlew :androidApp:recordRoborazziDebug` on Linux, the platform CI runs on, and commits the PNGs under
  `androidApp/src/test/screenshots/` in the same pull request; never record on Windows or macOS or commit those
  images, because the gate would then fail on an unchanged UI. The goldens are committed, not CI artifacts, so the
  GitHub Actions store/verify workflow does not apply. FAH-587 set up no Compose Multiplatform screenshot target and
  no AI image assertion, so those sections do not apply either. Test shape and recording evidence stay with
  **compose-ui-testing-patterns**.
