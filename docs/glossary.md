---
title: Glossary
summary: NomadTrack's domain language. Definitions follow the code and were settled with the owner in Paperclip issue FAH-584.
status: living
date: 2026-12-10
---

# Glossary

NomadTrack records which country its user was in on which day, as evidence for tax authorities, banks and border
officials. These are the words for that record and the rules computed from it. Tests, interfaces, issues and pull
requests use these terms.

Settled with the owner in Paperclip issue FAH-584. The decisions behind these terms are in [decisions/](decisions/).

## Recording presence

**Location Ping**:
One location fix the device recorded: a moment, a position with its accuracy, the **Country** it falls in and the
time zone the device was in.
_Avoid_: location, fix, point, sample

**Country**:
A country or territory identified by its ISO 3166-1 alpha-2 code, resolved offline from bundled boundaries. A
**Location Ping** at sea or in a disputed area without a code has no Country.
_Avoid_: jurisdiction, nation, region

**Border Crossing**:
The event of leaving one **Country** and arriving in another, with a departure moment and an arrival moment. The
recorded truth from which every **Stay** is derived.
_Avoid_: entry, exit, transition, border event

**Baseline Crossing**:
The first **Border Crossing**, set during onboarding: it has an arrival **Country** but no departure **Country**.
_Avoid_: initial stay, seed

**Exit-only Crossing**:
A **Border Crossing** with no arrival **Country**; it closes a **Stay** without opening the next one.

**Transit Day**:
A day strictly between the departure and the arrival of a **Border Crossing**; it counts for no **Country**.
_Avoid_: travel day, in-flight day

**Stay**:
Continuous presence in one **Country** from the arrival of one **Border Crossing** to the departure of the next. Always
derived from **Border Crossings**, never recorded on its own.
_Avoid_: trip, visit, journey, segment

**Open Stay**:
The current **Stay**: it has no next **Border Crossing** yet. There is at most one.
_Avoid_: current trip, active stay

**Pending Stay**:
Recent **Location Pings** in a **Country** other than the **Open Stay**'s that are not yet enough to record a
**Border Crossing**.
_Avoid_: pending crossing, candidate stay

**Stay Source**:
Whether a **Stay** was detected automatically, entered manually, or detected and then edited by the user.

**Ping Chain**:
The tamper-evident seal over the **Location Pings**: each finished day's pings are hashed and linked to the previous
day's seal, so a later edit to a sealed day is detectable. It seals the raw pings only, not **Border Crossings**,
**Stays** or **Evidence**. Verification reports every **Verified Range** and every **Chain Break**; a break does not
end verification of later sealed days, but it is never repaired or hidden.
_Avoid_: hash chain, blockchain, integrity log

**Sealed Day**:
One link of the **Ping Chain**: a finished day whose **Location Pings** have been hashed and chained.

**Verified Range**:
A contiguous run of **Sealed Days** whose pings still match their seals and whose links agree. A **Chain Break** ends
one range and the next present **Sealed Day** may start another; it proves only ADR 0013's per-day claim, not
continuity across the break.
_Avoid_: trusted chain, repaired chain

**Chain Break**:
A **Sealed Day** that cannot be verified — a missing sealed day between two present rows (`GAP`), a link that does not
match the previous row (`LINK`), pings that no longer match the seal (`DATA`), or a row whose own hash does not match
its fields (`ROW`). Broken days stay not verified forever.
_Avoid_: integrity error, corrupt chain

## Counting days

**Day Attribution**:
The rule for which **Country** a calendar day counts for: every day from a **Stay**'s arrival day to its departure
day, both included, counts for that **Stay**'s **Country**. Any presence counts, so a crossing day counts for both
**Countries**; **Schengen 90/180** counts each day once. **Transit Days** count for no **Country**.
_Avoid_: day count, presence day

**Timezone of Record**:
The time zone in which a **Stay**'s calendar days are counted: the zone the device was in at the arrival for detected
**Stays**, otherwise the **Country**'s capital-city zone. It makes the same history give the same day counts wherever
and whenever a report is made.
_Avoid_: local time, device time zone

**Gap**:
A run of consecutive days covered by no **Stay** and no **Location Ping**. Shown to the user as "unfilled days".
_Avoid_: missing days, hole

## Evidence and confidence

**Evidence**:
A document or photo the user attaches as proof of presence, anchored either to a **Country** and a date range or to
one **Border Crossing**. Categories: Lodging, Daily Activity, Communication, Identity, Visual, Other.
Files on a **Visa** or a **Personal Document** are **Attachments**, not Evidence.
_Avoid_: proof, document, receipt

**Day Confidence**:
How defensibly a single day of presence in a **Country** is backed, from **Location Pings** spread over the day and
the strongest **Evidence** covering it. Banded Verified, High, Medium or Low.
_Avoid_: day score, evidence score

**Stay Confidence**:
The band for a whole **Stay**: the average of its days' **Day Confidence**.
_Avoid_: stay score

**Weak Day**:
A day of presence whose **Day Confidence** is Low.
_Avoid_: bad day, low day

**Recorded Day**:
A calendar day on or before today that a recorded **Stay** covers, in any **Country**; days in a gap between
**Stays** are not Recorded Days. Charts and forecasts need 14 of them.
_Avoid_: tracked day, day of recording

## Rules and limits

**Tax Year**:
The twelve months for which residency days are counted, starting on the first day of a month the user chooses
(January means the calendar year). Month-granular: a tax year starting mid-month, such as the UK's 6 April, is
approximated by the 1st of that month.
_Avoid_: fiscal year, calendar year

<a id="183-day-rule"></a>
**183-day Rule**:
The common tax-residency threshold: 183 or more days in one **Country** within a **Tax Year**. On Today, the 183-day
card and hero count the current **Country** ([DESIGN.md](../DESIGN.md#today-the-hero-block-decided-round-6)).
Reaching 183 days is **Limit reached** at Warning, not an **Overstay**.
_Avoid_: residency rule, half-year rule

**Schengen 90/180**:
The Schengen short-stay limit: at most 90 days of presence in the Schengen area within any rolling 180 days. Does not
apply to EU, EEA or Swiss citizens.
_Avoid_: Schengen rule, 90-day rule

<a id="overstay"></a>
**Overstay**:
A stay beyond what a visa, permit or the Schengen rule allows (recorded days over the permitted stay). Shown at
Danger with the days over, for example "Overstay · 5 days over". See
[DESIGN.md](../DESIGN.md#status-levels-colours-and-thresholds-palette-fixed).
_Avoid_: breach, violation

<a id="limit-reached"></a>
**Limit reached**:
A threshold such as the 183-day tax rule, where reaching it is not a violation but the point from which something
applies. Shown at Warning; tax-type limits are capped at Warning. For example "Limit reached · 183 days in Germany".
See [DESIGN.md](../DESIGN.md#status-levels-colours-and-thresholds-palette-fixed).
_Avoid_: breach, overstay, violation

<a id="breach"></a>
**Breach**:
A projected violation of a limit; only **Planned Trips** can produce one
([ADR 0015](decisions/0015-planned-trips-behind-the-wall.md)). The term stays for planned trips, for example
"Breach · 3 days over (projection)". See
[DESIGN.md](../DESIGN.md#status-levels-colours-and-thresholds-palette-fixed).
_Avoid_: overstay, violation

<a id="home-country"></a>
**Home Country**:
The **Country** the user names as their base; it suppresses visa prompts. The 183-day card and hero on Today use the
current **Country** instead ([DESIGN.md](../DESIGN.md#today-the-hero-block-decided-round-6)). NomadTrack does not
determine tax residence.
_Avoid_: tax residence, residence country

**Citizenship**:
A **Country** whose valid passport or ID card the user holds, derived from their **Personal Documents**.
_Avoid_: nationality

## Documents

**Visa**:
A permission to enter and stay in a **Country** or the Schengen area for a validity window, optionally with a
maximum stay and single or multiple entry.
_Avoid_: permit, entry permission

**Personal Document**:
An identity or travel document the user holds, such as a passport, ID card, driving licence or residence permit,
with its expiry date.
_Avoid_: ID, travel document

<a id="expired-documents"></a>
**Needs attention (expired document)**:
An expired **Visa** or **Personal Document** with no newer document for the same country or area and derived type,
where the user is now in that country or has a **Planned Trip** there that has not ended. A Schengen-scope **Visa**
covers every Schengen country; a passport or ID card needs attention anywhere. Shown at Danger as before.

**Quiet history**:
An expired **Visa** or **Personal Document** that is not needs attention: replaced by a newer document, or for a
country the user is not in and has no planned trip to. Not red, not on Today, no expiry reminder; shown only in the
collapsed **Past** group on Visas with its expiry date and reason. The expiry date itself stays Danger and quiet
starts the next day.

**Newer document**:
For an expired item, the group's latest-expiring item in the same country or area and derived type with a strictly
later expiry date. It supersedes the expired item when it has started: a **Visa** has started once its `validFrom`
date has arrived, and **Personal Documents** have no start date, so they are started at once. A newer valid item
replaces the expired one; in a chain the latest-expiring item, even if it is itself expired, replaces the older ones
and is the only one that can need attention. A newer item that starts in the future does not supersede yet, and
equal expiry dates mean neither is newer.

**Attachment**:
A file (scan, photo, PDF) stored on a **Visa** or a **Personal Document**. It proves the document, not presence.
_Avoid_: evidence, scan

## Planning

**Planned Trip**:
A future stay in a **Country** the user intends, tentative or booked, with start and end dates. It never enters the
recorded history, day counts or reports; it only feeds projections.
_Avoid_: plan segment, future stay, itinerary

**Realized Trip**:
A **Planned Trip** whose dates have started and which overlaps a recorded **Stay** in the same **Country**; its
booking **Evidence** can then move onto that **Stay**.
_Avoid_: completed trip, past trip

**Projection**:
The day counts and **Breaches** that recorded **Stays** plus **Planned Trips** would produce.
_Avoid_: simulation, what-if, forecast

## Data

**Backup**:
A self-contained export of NomadTrack's records and portable user settings (including home country, tax-year start
month and simplified projection, which change how the same data is counted), which a restore replaces the device's
data with. Device-bound state (permissions, app lock, backup folder) stays on the device. Not encrypted today.
_Avoid_: export, sync, snapshot

**Backup Format Version**:
The version number of a **Backup**'s layout; a restore reads every older version and refuses a newer one.
