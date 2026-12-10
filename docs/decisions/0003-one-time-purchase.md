---
title: "ADR 0003: Monetization by one-time purchase"
summary: NomadTrack is sold once in Google Play and the App Store; no subscription, no in-app purchases, no feature gating.
status: accepted
date: 2026-12-10
---

# ADR 0003: Monetization by one-time purchase

## Status
Accepted – 2026-12-10. Decided by the owner on 2026-12-10; recorded in
Paperclip issue FAH-584.

## Context
NomadTrack is local-first: it runs no server for its core function and its data stays on the device. A subscription
pays for ongoing service costs that this app does not have, and in-app purchases or feature gating need a billing
library, entitlement checks and a free tier to design and maintain.

## Decision
- NomadTrack is a **paid app with a one-time purchase price** in Google Play and, later, the App Store.
- **No subscription, no in-app purchases, no billing library, no feature gating.** Every feature is available to
  every buyer.

## Consequences
- No billing code, no entitlement state and no licence check in the app; nothing that can lock a user out of their
  own evidence.
- The Play listing needs a Google Payments merchant account (a release prerequisite).
- Revenue comes only from new buyers. A future paid service (for example opt-in sync, which would have running
  costs) needs a new decision and a new ADR.
- Because the source is public under the AGPL ([ADR 0002](0002-agpl-license-with-cla-and-trademark.md)), people can
  build the app themselves; the store purchase sells convenience, updates and the NomadTrack name.
