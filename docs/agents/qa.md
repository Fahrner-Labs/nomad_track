---
title: QA
summary: How NomadTrack is tested by hand on the Android test device.
status: living
date: 2026-12-10
---

# QA

Project rules for verifying NomadTrack on the Android test device.

- Package `com.fahrnerlabs.nomadtrack`. Install a build with `adb install -r`, clear its data with
  `adb shell pm clear com.fahrnerlabs.nomadtrack`.
- Debug builds seed sample data (`BuildConfig.SEED_SAMPLE_DATA`); release builds start empty.
- Logs: `adb logcat --pid=$(adb shell pidof com.fahrnerlabs.nomadtrack)`, filtered to the tags the issue names.
- Background tracking: walking a real border is not possible; verify the pipeline with the sample data, the
  diagnostics screen and mock locations (`adb shell cmd location providers ...`) rather than claiming a real
  crossing was observed.
- Never grant permissions with `adb` when the issue is about the permission flow: tap through it as a user would.
- Name the build in every report: the release tag, or the commit for a debug build.
- Test data only. Never put real personal documents, passport scans or real location history on the test device.
