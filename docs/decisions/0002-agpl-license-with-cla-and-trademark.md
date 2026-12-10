---
title: "ADR 0002: AGPL-3.0 with a CLA and a trademark carve-out"
summary: NomadTrack's source is AGPL-3.0; contributors sign a CLA; the name and icon are not licensed. Deliberately not BUSL.
status: accepted
date: 2026-12-10
---

# ADR 0002: AGPL-3.0 with a CLA and a trademark carve-out

## Status
Accepted – 2026-12-10. Decided by the owner on 2026-12-10; recorded in
Paperclip issue FAH-584.

## Context
NomadTrack is a commercial app (see [ADR 0003](0003-one-time-purchase.md)) that records where its user was, day by
day, as evidence for tax authorities, banks and border officials. Its users have to trust that the app records
faithfully and that location data stays on the device. A source-available licence such as BUSL protects a commercial
product better against clones, but it does not let a user, an adviser or an authority verify and rebuild the app
under an open licence.

## Decision
- The source code is licensed under the **GNU Affero General Public License v3.0** ([LICENSE](../../LICENSE)).
- Outside contributions require the **Contributor License Agreement** ([CLA.md](../../CLA.md)), checked on every pull
  request by `.github/workflows/cla.yml`. It lets the maintainer distribute contributions under other terms too, for
  example an app store's terms, while they stay available under the AGPL wherever the source is published.
- **Trademark carve-out:** the name "NomadTrack", its logo and app icon are not licensed. Forks and redistributed
  builds must use a different name and icon.
- Deliberately **not BUSL** or another source-available licence: verifiable source is a selling point for an app that
  records location as evidence.

## Consequences
- Anyone can read, build and audit the code that produced a report; this supports the trust claim of the product.
- Competitors may fork the code; the trademark carve-out keeps them from passing a fork off as NomadTrack, and the
  paid store listing stays the convenient way to get it.
- The CLA keeps dual licensing and app-store distribution possible; without it, every contributor's AGPL code would
  bind the maintainer to the AGPL alone.
- Contributions need a signed CLA, which adds friction for outside contributors.
- Third-party dependencies must stay AGPL-compatible.
