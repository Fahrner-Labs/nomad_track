---
title: Development
summary: Setting up a NomadTrack checkout, the check, hooks and CI.
status: living
date: 2026-12-10
---

# Development

## Setup

- JDK 21 and the Android SDK (`ANDROID_HOME`, or `sdk.dir` in `local.properties`).
- Run `sh scripts/agent-setup.sh` once per clone: it installs the git hooks and writes `local.properties` from
  `ANDROID_HOME` when it is missing. Paperclip agents run the same script when their workspace is created.

## UI strings

UI text lives in `androidApp/src/main/res/values` (English) and `androidApp/src/main/res/values-de` (German) as
plain Android string resources, read in Compose with `stringResource`/`pluralStringResource` from
`androidx.compose.ui.res`. A new string goes into both locale files; the device's app language selects the locale,
which is how the German wording is checked on a device.

## The gate

```sh
./gradlew gate
```

`gate` runs the full `./gradlew check` of every module plus the debug build: Detekt (`androidApp`, `sharedLogic`),
the host tests, the Kotlin/Native test compile of `sharedLogic`, Android lint, the Roborazzi screenshot verification
(`:androidApp:verifyRoborazziDebug`) and the debug build. The pre-commit hook (`.githooks/pre-commit`) runs it before
every commit; CI (`.github/workflows/check.yml`) runs it on every pull request and on `main`.

## Screenshot goldens

The main screens are rendered on the JVM with Roborazzi and Robolectric. The goldens live in
`androidApp/src/test/screenshots/` and are committed, so a UI change and its images travel in one pull request.
Record after an intentional UI change with:

```sh
./gradlew :androidApp:recordRoborazziDebug
```

Record and re-record on **Linux**, the platform CI runs on. Robolectric's native text rendering differs by
operating system, so a golden recorded on Windows or macOS can fail `verifyRoborazziDebug` even when the UI did not
change; a golden recorded elsewhere must not be committed. On Windows, hand the re-recording to a Paperclip agent,
whose workspace is Linux — the route verified in FAH-616. The full rule is in
[agents/design.md](agents/design.md#recording-platform).

`./gradlew gate` verifies them and fails on any pixel difference; `./gradlew :androidApp:compareRoborazziDebug`
writes before/after diff images and an HTML report under `androidApp/build/`. The first run downloads Robolectric's
Android runtime from Maven Central. How the Design Consultant uses the goldens is in
[agents/design.md](agents/design.md).

Migration verification (`verifyMigrations`) stays off because SQLDelight's verifier expects a committed v1 schema
snapshot and models the `DROP TABLE`/`CREATE INDEX` sequence in `9.sqm` and `11.sqm` as duplicate indexes. Both are
schema decisions for the schema owner. On Windows `verifyCommonMainNomadTrackDatabaseMigration` is skipped: it cannot
load sqlite's native library there (sqldelight#5312). Migration correctness is covered on every host by
`MigrationEquivalenceTest` in `sharedLogic/src/androidHostTest`.

On Windows inside some sandboxed shells Gradle fails with "Unable to establish loopback connection": point `TEMP`
and `TMP` at a short local directory (for example `D:\gtmp`) before running it.

Useful narrower runs while iterating:

- `./gradlew :sharedLogic:testAndroidHostTest --tests '*Schengen*'`
- `./gradlew :androidApp:recordRoborazziDebug --tests '*ScreenScreenshotTest*'`
- `./gradlew detekt`
- `./gradlew :androidApp:assembleDebug`

## Debug signing

`androidApp/debug.keystore` is committed on purpose (standard Android debug credentials), so every machine and
agent builds debug APKs with the same identity and installs over each other. Release signing is never committed: a
release build reads `ANDROID_RELEASE_*` from the environment and fails closed without it. A local release build uses a
throwaway keystore; see [releases.md](releases.md) for the recipe and the release procedure.

## Migrations

A new `N.sqm` moves the schema from version N to N+1. `MigrationEquivalenceTest` in `sharedLogic/src/androidHostTest`
checks that migrating equals a fresh schema. Migrations and `*.sq` files are owner-decided
([CODEOWNERS](../.github/CODEOWNERS)).

SQLDelight's own `verifyMigrations` stays off: its verifier expects a committed v1 schema snapshot and reports the
`DROP TABLE`/`CREATE INDEX` sequence in `9.sqm` and `11.sqm` as duplicate indexes. Changing that is a schema decision.
`verifyCommonMainNomadTrackDatabaseMigration` is skipped on Windows because it cannot load sqlite's native library
there (sqldelight#5312); it still runs on Linux as part of `check`.
