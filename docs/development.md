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

## The gate

```sh
./gradlew gate
```

Detekt (`androidApp`), the host tests (`sharedLogic`, `sharedUI`), the Kotlin/Native compile of `sharedLogic`,
Android lint (against `androidApp/lint-baseline.xml`) and the debug build. The pre-commit hook
(`.githooks/pre-commit`) runs it before every commit; CI (`.github/workflows/check.yml`) runs it on every pull request
and on `main`.

`gate` is temporarily narrower than `./gradlew check`, which is not green yet:

- Kotlin/Native test compilation fails on test names containing commas.
- Detekt does not see the sources of the KMP modules (`sharedLogic`, `sharedUI` report NO-SOURCE).
- `verifyCommonMainNomadTrackDatabaseMigration` cannot load sqlite's native library on Windows.
- Six pre-existing lint errors are frozen in the lint baseline.

The Paperclip ticket "Make ./gradlew check green" fixes these, empties the lint baseline and points `gate` at `check`.

On Windows inside some sandboxed shells Gradle fails with "Unable to establish loopback connection": point `TEMP`
and `TMP` at a short local directory (for example `D:\gtmp`) before running it.

Useful narrower runs while iterating:

- `./gradlew :sharedLogic:testAndroidHostTest --tests '*Schengen*'`
- `./gradlew detekt`
- `./gradlew :androidApp:assembleDebug`

## Debug signing

`androidApp/debug.keystore` is committed on purpose (standard Android debug credentials), so every machine and
agent builds debug APKs with the same identity and installs over each other. Release signing is never committed.

## Migrations

A new `N.sqm` moves the schema from version N to N+1. SQLDelight's `verifyMigrations` is off (Windows tmpdir bug,
sqldelight#5312); `MigrationEquivalenceTest` in `sharedLogic/src/androidHostTest` checks that migrating equals a
fresh schema. Migrations and `*.sq` files are owner-decided ([CODEOWNERS](../.github/CODEOWNERS)).
