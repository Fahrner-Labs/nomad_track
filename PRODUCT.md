# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin Multiplatform for shared logic (`sharedLogic`), native UI per platform ([ADR 0005](docs/decisions/0005-kotlin-multiplatform-with-native-ui.md)). Android is built first with Jetpack Compose and Material 3; iOS (SwiftUI) comes later. `minSdk 34`. UI strings are Android string resources in English and German.

## Users

People whose tax residence, visa status or banking depends on proving where they were: digital nomads, long-term travellers and expats who move between countries. They open the app to check a limit (183 days, Schengen 90/180, a visa end date), to correct a stay, or to export evidence for a tax authority, a bank or a border official. Most visits are short and answer one question; the stakes of a wrong answer are high.

_Inferred from AGENTS.md and the glossary; the owner confirms on the issue._

## Product Purpose

NomadTrack records which country its user was in on which day, automatically and offline, and turns that record into evidence: stays, day counts per Country, and rules computed from them (183-day, Schengen 90/180, visas), plus personal and travel documents. Success is a record the user can hand to a third party and defend, and a limit the user sees coming before it is exceeded.

## Positioning

Local-first, no account, no server ([ADR 0008](docs/decisions/0008-local-first-no-server.md)): location data never leaves the device unless the user opts into sync. Tracking is automatic and battery-light, and every figure carries how sure the app is about it (confidence). A travel app that tracks for the user's benefit, not for a service's.

## Operating Context

- Runs in the background on the phone; the user opens it occasionally, often one-handed, often offline, often abroad.
- The screens a user reads are Today (Overview), Trips (Planner), Visas, Stays, Stats, Profile and Settings. Profile and Settings sit behind the account avatar.
- Output leaves the app as exports and reports that other people read: tax advisers, banks, officials.
- Day attribution follows the timezone of record per Stay ([ADR 0012](docs/decisions/0012-day-attribution-timezone-of-record.md)); planned trips never enter the recorded history ([ADR 0015](docs/decisions/0015-planned-trips-behind-the-wall.md)).
- Domain terms are in [docs/glossary.md](docs/glossary.md); tests, code and UI use them.

## Capabilities and Constraints

- Automatic tracking: Significant Location Changes / geofencing and low-priority fused location, never continuous GPS. Foreground location permission first, background separately with a rationale screen in between.
- Reverse geocoding is offline (bundled Natural Earth boundaries); no network on the tracking path.
- Everything stored is sensitive personal data. One-time purchase ([ADR 0003](docs/decisions/0003-one-time-purchase.md)).
- Planned Trips feed projections only, never day counts, exports or reports.
- Dynamic colour (Material You) is deliberately not offered; see DESIGN.md, Decisions.
- Light and dark follow the system setting and are equal. The owner uses dark.
- Open product facts: iOS timing; whether and how opt-in sync ships (needs its own ADR).

## Brand Commitments

The name NomadTrack and its icon are not covered by the AGPL-3.0 licence ([LICENSE](LICENSE)). No other voice or asset commitments are recorded; the owner states any on the issue.

## Evidence on Hand

- Screenshot goldens of six screens in light and dark: `androidApp/src/test/screenshots/` (see [docs/agents/design.md](docs/agents/design.md)).
- Prior design record: [docs/research/2026-07-24-ui-modernization-brief.md](docs/research/2026-07-24-ui-modernization-brief.md) (implemented) and the codebase review that preceded it.
- Absent: usage data (how often each screen is opened), user research, store reviews. Future work must not invent them.

## Product Principles

1. **Evidence before comfort.** A number the user may show a third party is exact, labelled with its confidence, and never softened.
2. **Local and private by default.** Nothing leaves the device without an explicit opt-in; the UI never hints at a server that is not there.
3. **Warn early, alarm rarely.** Approaching a limit is information the user acts on; exceeding one is critical. The two are never presented alike.
4. **Quiet in the background.** The app tracks without asking for attention and costs no noticeable battery; when it does ask, the reason is clear.
5. **One question per visit.** Each screen answers the question that brings the user there before it offers anything else.

## Accessibility & Inclusion

Targets WCAG 2.2 AA contrast in light and dark. Touch targets are at least 48 dp. Status is never conveyed by colour alone. English and German; text must survive German string length and system font scaling.

_The WCAG target and the scaling requirement are proposed here; the owner confirms._
