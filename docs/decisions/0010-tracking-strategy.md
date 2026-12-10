---
title: "ADR 0010: Tracking by geofence and slow polling, never continuous GPS"
summary: A 100 km follow-the-user geofence plus a balanced-power fused location poll every 6 h; no continuous GPS and no network on the tracking path.
status: accepted
date: 2026-12-10
---

# ADR 0010: Tracking by geofence and slow polling, never continuous GPS

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
NomadTrack must know the Country for every day, for months, without the user noticing the battery cost. Country
resolution needs kilometres, not metres. Continuous GPS gives precision nobody needs and drains the battery, and
Android kills or throttles apps that do it.

## Decision
- A single **100 km "follow the user" geofence**, re-centred when the user has drifted far enough from its centre, wakes the tracking service on large moves.
- A foreground service (`FOREGROUND_SERVICE_LOCATION`) requests **balanced-power fused location every 6 h**
  (at most every 30 min, at least 50 m displacement).
- **Never continuous GPS.** The battery-optimisation exemption is explained in the app before it is requested.
- **No network on the tracking path** (see [ADR 0009](0009-offline-reverse-geocoding.md)).

## Consequences
- Low battery use; tracking survives Doze and long trips.
- Short trips across a border (a few hours, less than 100 km) can be missed or show up only as a Pending Stay. Manual
  crossings and Evidence cover them.
- A crossing's moment is known only to within the poll interval, which is why days are counted, not hours.
