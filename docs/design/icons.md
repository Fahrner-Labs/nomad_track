---
title: Icon mapping, Material to Lucide
summary: The one icon set (Lucide) and the mapping from every Material icon the app uses today; near substitutes are for the owner to confirm.
status: proposed
date: 2026-12-15
---

# Icon mapping, Material to Lucide

Owner decision (2026-12-15): **one icon set, Lucide** (ISC licence, https://lucide.dev; the mockup uses lucide-static 1.92.0), no mix with other sets or hand-drawn icons. Owner decision (2026-12-18): **stroke width 2** (Lucide default), chosen on the device (FAH-717). **Status marks** (circle with check, triangle, octagon) stay as drawn for Dive Hub and are not Lucide.

Source of the list: `Icons.*` call sites in `androidApp/src/main` (69 name variants, 60 distinct glyphs once Filled and Outlined of the same name and `Place`/`LocationOn` are merged). The code name of the Lucide icon is its file name in lucide-static; the Compose vector is generated from that SVG (`NomadIcons`).

**Exact** = same meaning as the Material icon **and** the same shape as the first mockup's drawing where the mockup draws one (checked 2026-12-15, see [Before and after](#before-and-after-the-first-mockups-drawings)). Before this check, *exact* meant only "same as the Material icon".

**Build (FAH-711, 2026-12-16):** `NomadIcons` is generated from the Lucide 1.92.0 SVGs checked in at
`androidApp/src/main/icons/lucide/` with Valkyrie CLI 1.2.1 (Apache-2.0), through
`scripts/generate_nomad_icons.py`. Every Lucide icon shares the one stroke constant
`NomadIcons.StrokeWidth`, fixed at 2f by the owner's decision of 2026-12-18 (FAH-717). The three status
marks keep their Dive Hub stroke (2 and 2.2). `briefcase`, `play` and `circle-play` are included with the
accepted alternatives above. The licences (Lucide ISC and the Feather MIT notice) are on the About
licences list and in `THIRD_PARTY_NOTICES.md`.

**Near** = the Lucide glyph means the same thing but looks different: the owner confirms each one.

| Material (today) | Lucide | Match | Where it is used |
|---|---|---|---|
| ArrowBack | chevron-left | exact | Back, every pushed header (the first mockup draws a chevron, FAH-658; the Material arrow has a shaft) |
| Close | x | exact | Close sheet or editor |
| More | ellipsis-vertical | exact | Overflow menu in a pushed header |
| Add | plus | exact | Add |
| Remove | minus | exact | Stepper minus |
| Check | check | exact | Selected row, done |
| Delete | trash-2 | exact | Delete |
| DeleteForever | trash-2 | **near, confirm** | Delete all data (same glyph, the red button says it) |
| Edit | pencil | exact | Edit |
| CallSplit | split | exact | Split a stay |
| ContentCopy | copy | exact | Copy technical details |
| IosShare | share | exact | Share logs |
| OpenInNew | external-link | exact | Open a licence link |
| KeyboardArrowRight | chevron-right | exact | Row chevron |
| Home | house | exact | Today tab |
| Luggage | luggage | **near, confirm** | Trips tab (the mockup drew a briefcase; alternative: briefcase) |
| Badge | id-card | exact | Visas tab, visa empty state |
| CardMembership | id-card | exact | Visas tab, filled (merged with Badge) |
| Person | user | exact | Avatar fallback, profile |
| Settings | settings | exact | Settings |
| Info | info | exact | Info notice |
| WarningAmber | status mark warn (Dive Hub) | status | Warning level mark (Dive Hub, kept) |
| Dangerous | status mark danger (Dive Hub) | status | Danger level mark (Dive Hub, kept) |
| CheckCircle | status mark good (Dive Hub) | status | Good level mark (Dive Hub, kept) |
| TaskAlt | circle-check-big | **near, confirm** | Weak days: resolved |
| GppBad | shield-x | exact | Integrity chain broken |
| VerifiedUser | shield-check | exact | Integrity chain verified |
| Shield | shield | exact | Integrity chain, nothing to verify |
| Description | file-text | exact | Document row, notes |
| PictureAsPdf | file-down | **near, confirm** | PDF export |
| ContactPage | contact-round | **near, confirm** | Residence permit |
| FolderOpen | folder-open | exact | Backup folder |
| Archive | archive | exact | Backup, archive |
| FactCheck | clipboard-check | **near, confirm** | Check a backup |
| Restore | history | **near, confirm** | Restore from a backup |
| AttachFile | paperclip | exact | Attachment |
| PhotoLibrary | images | exact | Attach a photo |
| PhotoCamera | camera | exact | Take a photo |
| Public | globe | exact | Country, Schengen, language |
| Place / LocationOn | map-pin | exact | A place |
| MyLocation | locate-fixed | exact | Current location |
| Map | map | exact | Stays empty state |
| SwapHoriz | arrow-left-right | exact | Border crossings |
| CalendarMonth | calendar-days | exact | Dates |
| — | search | exact | Country search field (FAH-721) |
| — | chevron-down | exact | Picker fields (FAH-723) |
| — | layers | exact | Overlap marker and line (FAH-723) |
| — | gauge | exact | Settings: 183-day estimate row (FAH-724) |
| — | file-clock | exact | Settings: Document reminders row (FAH-724) |
| — | database-backup | exact | Settings: Backup and export row (FAH-724) |
| Timer | timer | exact | Lead time |
| Schedule | clock | exact | Time |
| Autorenew | refresh-cw | exact | Retry, auto |
| Calculate | calculator | exact | What-If |
| Insights | chart-no-axes-combined | **near, confirm** | Statistics row |
| MonitorHeart | activity | **near, confirm** | Tracking health |
| Radar | radar | exact | Pings, diagnostics |
| BugReport | bug | exact | Diagnostic logs |
| AutoFixHigh | wand-sparkles | **near, confirm** | Suggested fix in What-If |
| Lock | lock | exact | App lock |
| Fingerprint | fingerprint | exact | Biometric unlock |
| Notifications | bell | exact | Notifications |
| NotificationsActive | bell-ring | exact | Reminders on |
| BatteryAlert | battery-warning | exact | Battery optimisation |
| BatteryFull | battery-full | exact | Battery |
| PauseCircle | circle-pause | exact | Tracking paused |
| Circle | circle | exact | Bullet (filled) |

## The first mockup's icons

The 19 hand-drawn icons of `docs/design/FAH-658/mockup.html` and `FAH-690` and their Lucide counterparts.

| Mockup name | Lucide |
|---|---|
| home | house |
| trips | luggage |
| visas | id-card |
| stats | chart-no-axes-column |
| back | chevron-left |
| chev | chevron-right |
| loc | map-pin |
| batt | battery-full |
| cal | calendar-days |
| eu | globe |
| save | download |
| lock | lock |
| info | info |
| doc | file-text |
| warn | status mark warn |
| lang | languages |
| gear | settings |
| restore | history |
| file | file-text |

## Before and after: the first mockups' drawings

Picture: `docs/design/FAH-707/icons-compare.html` (also attached to FAH-707 as `FAH-707-icons-compare.png`), every
drawing of FAH-658 (stroke 1.75) and FAH-690 (stroke 2) next to its Lucide icon. Judged by eye at 56 px.

**Same shape (or only a stroke-detail difference), 20:** FAH-658 `back` (chevron-left), `chev`, `loc`, `lock`, `info`,
`warn`, `plus`, `good`, `danger`, `home`, `stats` (three bars, other heights); FAH-690 `home`, `list`, `more`,
`chev`, `globe`, `check`, `restore`, `warning`, `danger`.

**Different shape, 11: accepted by the owner, 2026-12-15** ("they fit so far"). The Lucide shape as drawn on the comparison picture is the decision; FAH-690's `back` stays the chevron of FAH-658. "Exact" in the mapping above means exact against the mockup drawing; these 11 are `accepted`, not exact:

| Mockup | Name | Mockup drawing | Lucide now | Difference |
|---|---|---|---|---|
| FAH-658 | trips | plain briefcase | luggage | trolley case with wheels (already marked near) |
| FAH-658 | visas | card with three text marks | id-card | card with a portrait and lines |
| FAH-658 | batt | empty battery outline | battery-full | four filled cells inside |
| FAH-658 | cal | calendar with a header line | calendar-days | adds a grid of dots |
| FAH-658 | eu | circle with a cross | globe | globe with meridians |
| FAH-658 | save | arrow down onto a line | download | arrow down into a tray |
| FAH-658 | doc | page with folded corner, empty | file-text | same page with text lines |
| FAH-658 | lang | globe with meridians | languages | two letters (Chinese character and A) |
| FAH-690 | back | arrow with a shaft | chevron-left | the FAH-690 mockup differs from FAH-658; the chevron of FAH-658 is the decided one |
| FAH-690 | file | page with text lines | file-text | same idea, different line layout |
| FAH-690 | play | circle with a triangle | play | bare triangle (`circle-play` is the closer Lucide icon) |

`gear` of the 19 has no drawing in either mockup, so there is nothing to compare.

**Icon for the Home country row in Settings:** Lucide `flag` (affordance: you can choose a country here), see the flag rule in [components.md](components.md).

## IconTile and sizes

`IconTile`: 36 dp square, radius 10 dp, track colour, icon 20 dp in muted colour; a status tint (good, warning, danger) only where a level is shown. Icon sizes: 16 inline in text, 20 in a tile or field, 24 in headers and the navigation bar, 26 in the empty-state tile.
