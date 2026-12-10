---
title: Releases and CI
summary: Where NomadTrack's release procedure and CI workflows are, and what a release agent may and may not do with them.
status: living
date: 2026-12-10
---

# Releases and CI

Project rules for cutting NomadTrack releases and changing its CI.

- **Procedure:** not built yet. The Paperclip ticket "Release signing, versioning and release lane" adds
  `docs/releases.md` and `android-release.yml`, modelled on DiveHub: tag `android-vX.Y.Z[-rcN]` on `main`, then
  dispatch the lane with that tag; signing from `ANDROID_RELEASE_*` secrets, failing closed without them. Until
  then there are no releases.
- **Workflows:** `.github/workflows/` - `check.yml` (the PR gate), `cla.yml` (CLA signatures for outside
  contributors).
- A release tag is never deleted or re-pushed; a failed run is repaired by dispatching the same tag again.
- **The end of a release:** a green publish run and the GitHub Release. Uploading to Google Play and announcing are
  the owner's steps.
