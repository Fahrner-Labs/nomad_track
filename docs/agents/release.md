---
title: Releases and CI
summary: Where NomadTrack's release procedure and CI workflows are, and what a release agent may and may not do with them.
status: living
date: 2026-12-11
---

# Releases and CI

Project rules for cutting NomadTrack releases and changing its CI.

- **Procedure:** [docs/releases.md](../releases.md) is the runbook, modelled on DiveHub: tag `android-vX.Y.Z[-rcN]`
  on `main`, then dispatch `android-release.yml` with that tag. Signing comes from the `ANDROID_RELEASE_*` secrets
  and fails closed without them. Only the owner asks for a release, on a Paperclip issue that names the version.
- **Workflows:** `.github/workflows/` - `check.yml` (the PR gate), `cla.yml` (CLA signatures for outside
  contributors), `android-release.yml` (the dispatch-only app release lane).
- **Dry run:** before the first release candidate of a new release workflow, or after changing the workflow, run
  it once on a throwaway tag and check that every artifact path resolves.
- A release tag is never deleted or re-pushed; a failed run is repaired by dispatching the same tag again.
- **The end of a release:** a green publish run and the GitHub Release with the APK and AAB. Uploading to Google Play
  and announcing are the owner's steps.
- Release signing, `androidApp/build.gradle.kts` and `.github/workflows/` are owner-decided
  ([CODEOWNERS](../../.github/CODEOWNERS)); a change there ships by pull request and the owner's review is the
  approval.
