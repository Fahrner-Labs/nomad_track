---
title: "ADR 0004: Releases follow DiveHub's model"
summary: Releases are cut from a tag on main by a dispatch-only GitHub Actions lane with environment-only signing, the same model as DiveHub.
status: accepted
date: 2026-12-10
---

# ADR 0004: Releases follow DiveHub's model

## Status
Accepted – 2026-12-10. Decided by the owner on 2026-12-10; recorded in
Paperclip issue FAH-584. Implemented by Paperclip issue FAH-585.

## Context
NomadTrack had no release procedure: the version was hard-coded and release builds fell back silently to the debug
key when `keystore.properties` was missing. Fahrner Labs already runs DiveHub's Android releases with a tested model
(DiveHub ADRs 0068, 0077 and 0081), and both apps are worked on by the same agent team.

## Decision
Adopt DiveHub's release model unchanged where it applies:
- **Versioning:** the version comes from the tag `android-vX.Y.Z[-rcN]` on `main`;
  `versionCode = major*100000 + minor*1000 + patch*10 + (rc ? rcN : 9)`, computed in Gradle (no Node in this
  repository).
- **Signing:** release builds read `ANDROID_RELEASE_KEYSTORE_PATH`, `_KEYSTORE_PASSWORD`, `_KEY_ALIAS` and
  `_KEY_PASSWORD` from the environment and fail closed without them. NomadTrack has its own upload key, not shared
  with DiveHub; the owner generates and holds it.
- **Release lane:** `android-release.yml`, dispatch-only with the tag as input; it verifies the tag, builds and
  verifies APK and AAB, and publishes a GitHub Release. A tag is never deleted or re-pushed.
- Uploading to Google Play and announcing a release stay the owner's manual steps.

## Consequences
- One release procedure for both apps: agents and the owner learn it once, and a shared project template becomes
  possible.
- A release cannot be built with the wrong key by accident.
- The versionCode jumps from the old scheme to the new formula once; Play only requires it to increase.
- No automatic Play upload until a later decision.
