---
title: "ADR 0009: Offline reverse geocoding against bundled Natural Earth boundaries"
summary: The country of a location is found on the device by point-in-polygon against bundled Natural Earth 1:50m boundaries; known limits are accepted.
status: accepted
date: 2026-12-10
---

# ADR 0009: Offline reverse geocoding against bundled Natural Earth boundaries

## Status
Accepted – 2026-12-10. Decided by the owner in Paperclip issue FAH-584 (grill round 1).

## Context
Every Location Ping needs a Country. An online geocoder would send the user's position to a third party on every
ping and fail without network, which breaks local-first ([ADR 0008](0008-local-first-no-server.md)) and tracking
at borders, at sea and abroad without data.

## Decision
- Countries are resolved **offline** by point-in-polygon against **Natural Earth 1:50m** admin-0 boundaries bundled
  with the app (about 3 MB).
- 1:50m was chosen over 1:110m because 1:110m drops microstates (Monaco, Liechtenstein, Andorra and others).
- The same boundary file draws the map; the map uses no tiles and no network.
- **Accepted limits:**
  - pings at sea, or just off a generalised coastline, resolve to no Country;
  - disputed areas without an ISO 3166-1 code resolve to no Country;
  - polygons crossing the antimeridian (date line) are not handled specially.

## Consequences
- No network on the tracking path; works anywhere.
- Coastal and island users may get pings without a Country. Coastal snapping and the date line are a follow-up.
- Border changes reach users only with an app update that ships new boundaries.
