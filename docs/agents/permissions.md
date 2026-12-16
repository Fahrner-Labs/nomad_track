---
title: Permissions
summary: Ask for a permission only at the moment the feature needs it, never ahead of time.
status: living
date: 2026-12-16
---

# Permissions

The owner's rule: ask for a permission **only at the moment it is needed**, never ahead of time because it might be
needed later.

- First launch and restore request nothing. Onboarding offers **Use my current location** for the first stay; only
  that choice requests foreground location (coarse-only counts as granted), and picking a country manually or
  skipping stays permission-free.
- Guided tracking setup opens only when the user chooses to turn tracking on (Today banner, Settings switch/row,
  Restore done, Tracking health). It explains why before each system dialog: foreground location, then background
  location, then tracking starts. Battery optimization is optional and explained only while tracking is on.
- Notifications are requested when tracking turns on for the ongoing notice/prompts, or when the user turns on a
  reminder switch; denying them leaves the switch off and consumes no reminder buckets.
- Denials explain the fallback and offer retry or app settings; never re-request in a loop. Foreground/background
  denial leaves the app usable with manual stays.
- Restoring a backup never auto-starts tracking, and the boot receiver is enabled only while tracking is on.
- `POST_NOTIFICATIONS` is never requested at onboarding or first launch; `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and
  `ACCESS_BACKGROUND_LOCATION` only from their rationale screens.

Review checks the order and trigger of every new permission request against this rule.
