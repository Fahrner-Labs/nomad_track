---
title: Icon mapping, Material to Lucide
summary: The one icon set (Lucide) and the mapping from every Material icon the app uses today; near substitutes are for the owner to confirm.
status: proposed
date: 2026-12-15
---

# Icon mapping, Material to Lucide

Owner decision (2026-12-15): **one icon set, Lucide** (ISC licence, https://lucide.dev; the mockup uses lucide-static 1.92.0), no mix with other sets or hand-drawn icons. Open: stroke width **2** (Lucide default) or **1.75** (the weight of the first mockup); both are shown side by side on the mapping sheet in `docs/design/FAH-706/mockup.html` and the owner decides on the device. **Status marks** (circle with check, triangle, octagon) stay as drawn for Dive Hub and are not Lucide.

Source of the list: `Icons.*` call sites in `androidApp/src/main` (69 name variants, 60 distinct glyphs once Filled and Outlined of the same name and `Place`/`LocationOn` are merged). The code name of the Lucide icon is its file name in lucide-static; the Compose vector is generated from that SVG (`NomadIcons`).

**Near** = the Lucide glyph means the same thing but looks different: the owner confirms each one.

| Material (today) | Lucide | Match | Where it is used |
|---|---|---|---|
| ArrowBack | arrow-left | exact | Back, every pushed header |
| Close | x | exact | Close sheet or editor |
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
| back | arrow-left |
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

## IconTile and sizes

`IconTile`: 36 dp square, radius 10 dp, track colour, icon 20 dp in muted colour; a status tint (good, warning, danger) only where a level is shown. Icon sizes: 16 inline in text, 20 in a tile or field, 24 in headers and the navigation bar, 26 in the empty-state tile.
