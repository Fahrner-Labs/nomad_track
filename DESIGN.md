---
name: NomadTrack
description: Quiet Ledger, a calm tonal-surface system for a travel-evidence app.
colors:
  primary: "#4653C7"
  primary-dark: "#A9B4FF"
  primary-container: "#E0E2FF"
  primary-container-dark: "#333FA6"
  secondary-verified: "#00695B"
  secondary-verified-dark: "#5BD6C5"
  tertiary-warning: "#7C5800"
  tertiary-warning-dark: "#F0C05A"
  tertiary-container: "#FFDF9F"
  tertiary-container-dark: "#5D4200"
  error-critical: "#BA1A1A"
  error-critical-dark: "#FFB4AB"
  error-container: "#FFDAD6"
  error-container-dark: "#93000A"
  surface: "#F9F9FC"
  surface-dark: "#0F1218"
  surface-container-low: "#F3F3F8"
  surface-container-low-dark: "#171B23"
  surface-container: "#EDEEF4"
  surface-container-dark: "#1B202A"
  surface-container-high: "#E7E8EF"
  surface-container-high-dark: "#252B37"
  surface-container-highest: "#E1E3EA"
  surface-container-highest-dark: "#303644"
  on-surface: "#1A1C22"
  on-surface-dark: "#E3E5EC"
  on-surface-variant: "#454753"
  on-surface-variant-dark: "#A8AEBE"
  outline: "#767986"
  outline-variant: "#C6C6D2"
  outline-variant-dark: "#333947"
typography:
  display-small:
    fontFamily: "Roboto"
    fontSize: "36px"
    fontWeight: 600
    lineHeight: "44px"
    letterSpacing: "-0.25px"
    fontFeature: "tnum"
  headline-medium:
    fontFamily: "Roboto"
    fontSize: "28px"
    fontWeight: 600
    lineHeight: "36px"
    fontFeature: "tnum"
  title-medium:
    fontFamily: "Roboto"
    fontSize: "16px"
    fontWeight: 500
    lineHeight: "24px"
  body-medium:
    fontFamily: "Roboto"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: "20px"
  label-small:
    fontFamily: "Roboto"
    fontSize: "11px"
    fontWeight: 500
    lineHeight: "16px"
    letterSpacing: "0.4px"
rounded:
  extra-small: "8px"
  small: "12px"
  medium: "16px"
  large: "20px"
  extra-large: "28px"
components:
  hero-card:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.large}"
    padding: "20px"
  stat-card:
    backgroundColor: "{colors.surface-container-low}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.medium}"
  stat-card-warning:
    backgroundColor: "{colors.tertiary-container}"
  stat-card-critical:
    backgroundColor: "{colors.error-container}"
  status-banner:
    backgroundColor: "{colors.surface-container-low}"
    rounded: "{rounded.medium}"
    padding: "12px 16px"
  confidence-chip:
    rounded: "{rounded.extra-small}"
    typography: "{typography.label-small}"
---

# Design System: NomadTrack

> **Status of this file's token and component sections: incumbent, not a constraint.** They record what the code does today (scanned, 2026-12-13). The owner's direction of 2026-12-13 is that tokens, typeface, components, navigation and screens are **open**: UI work is planned as if from zero, reuse must not close off a decision, and mockups in light and dark (dark first) compare options before any build. Where this file's incumbent description conflicts with the Direction and Rules below, the Direction wins.

Scanned from `androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/theme/` (`Color.kt`, `Type.kt`, `NomadTrackTheme.kt`), `res/values*/colors.xml`, `themes.xml`, and the shared components in `ui/components/`. Compose has no CSS custom properties: the Material 3 `ColorScheme`, `Typography` and `Shapes` objects are the tokens, and the values above mirror them. The frontmatter lists the roles the app actually uses (the scheme has more; `Color.kt` is the full source). Dark values carry a `-dark` suffix.

## Overview

**Creative North Star: "The Quiet Ledger"**

A near-monochrome slate surface system with one indigo accent for everything interactive, teal for what is verified, amber for what needs attention and red only for what is critical or destructive. Depth is tonal, not shadowed. Figures are set in tabular numerals so a column of day counts reads like a bank statement. The screen should look like something that could be printed and handed to a bank. The name and the palette come from the 2026-07-24 modernization brief ([research note](docs/research/2026-07-24-ui-modernization-brief.md)), which is implemented.

Operate mode: the user is completing a task, so scanability and consistency outrank expression.

**Key Characteristics:**
- Flat tonal elevation; hierarchy from the `surfaceContainer` ladder.
- Tabular numerals on display and headline roles.
- Colour is semantic, never decorative (see Colors and Decisions).
- Nothing rounder than 8 dp except the shape scale below; system Roboto, no bundled font.
- Same design in light and dark; the system theme decides.

## Colors

Cool slate neutrals with an indigo accent. All values are hex in `Color.kt`; light and dark are separate hand-tuned schemes (not derived), and dynamic colour is not offered today (not an ADR; open in Decisions).

### Primary
- **Ledger Indigo** (`#4653C7` light, `#A9B4FF` dark): interactive and identity: buttons, selected states, links, the navigation indicator. Container `#E0E2FF` / `#333FA6`.

### Secondary
- **Verified Teal** (`#00695B` / `#5BD6C5`): verified and healthy states only.

### Tertiary
- **Attention Amber** (`#7C5800` / `#F0C05A`; container `#FFDF9F` / `#5D4200`): warning and attention: approaching limits, weak days, expiring documents. Never red.

### Error
- **Critical Red** (`#BA1A1A` / `#FFB4AB`; container `#FFDAD6` / `#93000A`): critical and destructive only: deletes, hard failures, exceeded limits.

### Neutral
- **Paper** (`#F9F9FC`, dark `#0F1218`): background and surface. The splash resource `splash_background` repeats it.
- **Surface ladder**: `surfaceContainerLowest` `#FFFFFF`/`#0A0D12`, Low `#F3F3F8`/`#171B23`, container `#EDEEF4`/`#1B202A`, High `#E7E8EF`/`#252B37`, Highest `#E1E3EA`/`#303644`.
- **Ink** (`#1A1C22` / `#E3E5EC`) text; `onSurfaceVariant` (`#454753` / `#A8AEBE`) secondary text; `outline` and `outlineVariant` for borders and dividers.

### Named Rules
**The One Meaning Rule.** Primary = interactive, secondary = verified, tertiary = warning, error = critical. A colour is never used outside its meaning.
**The No Blend Rule.** Do not use `.copy(alpha = …)` blends for surfaces or text: they produce off-token colours with unchecked contrast. Use a token.

## Typography

**Font:** system Roboto (no bundled font, KMP-trivial, fintech-neutral).

**Character:** neutral and exact; the numerals do the work.

### Hierarchy
- **Display** (SemiBold, 57/45/36 sp; `displaySmall` 36/44, −0.25 sp): the hero figure, for example "106 / 183". Tabular numerals.
- **Headline** (SemiBold, 32/28/24 sp): stat card values. Tabular numerals.
- **Title** (Medium, 22/16/14 sp): screen and card titles.
- **Body** (Regular, 16/14/12 sp): content; 14 sp is the working size.
- **Label** (Medium, 14/12/11 sp; `labelSmall` +0.4 sp): chips and section labels. Section labels (`SectionLabel`) use `labelMedium` in `onSurfaceVariant`, not primary.

### Named Rules
**The Statement Rule.** Every figure the user may show someone is in a `tnum` role, so columns align.

## Layout

Single-column phone layout inside `Scaffold`, one swipeable `Home` pager with three bottom destinations: Today, Trips, Visas. Profile and Settings sit behind the account avatar; Stats is reached from Profile. Goldens are checked at 411 × 891 dp. Spacing is on a 4 dp grid in practice (observed values 2, 8, 10, 12, 16, 20 dp); there is no spacing token object yet. Screens scroll; the primary action stays visible at the top.

## Elevation & Depth

Flat, tonal. Zero shadow elevation. Hierarchy is the surface ladder: background → list cards `surfaceContainerLow` → interactive `surfaceContainerHigh` → chips and tracks `surfaceContainerHighest`. In light theme, white cards may carry a 1 dp `outlineVariant` hairline; in dark theme tone difference is enough.

One exception, chrome only: the bottom navigation bar is frosted (Haze `ultraThin`) and blurs the tab content scrolling beneath it. Top bars are not frosted (Scaffold lays content out below them). Content layers are never glass.

## Shapes

`extraSmall` 8 dp (chips), `small` 12 dp (inner cards), `medium` 16 dp (stat cards, banners), `large` 20 dp (hero cards), `extraLarge` 28 dp (sheets). No shape smaller than 8 dp.

## Components

- **HeroCard**: the primary figure on a screen; takes a container colour, with urgency states passing the tertiary or error container.
- **StatCard**: value, label and ratio track. Tint shifts to `tertiaryContainer` at ratio ≥ 0.8 and `errorContainer` at ≥ 0.95 (`StatCard.kt`, constants `STAT_CARD_WARNING`, `STAT_CARD_CRITICAL`). See Decisions.
- **StatusBanner**: `BannerSeverity` INFO, WARNING, CRITICAL.
- **ConfidenceChip**: how sure the app is about a stay (HIGH, MEDIUM, LOW). 8 dp shape.
- **IconLeadRow, StayRow, SectionLabel, EmptyState, SkeletonList, OptionsBottomSheet, ConfirmDangerDialog**: list rows, empty and loading states, sheets and the destructive-confirmation dialog.
- **Navigation bar**: three items, frosted, transparent over content.

## Do's and Don'ts

**Do**
- Use scheme roles (`MaterialTheme.colorScheme.*`), never raw hex in a screen.
- Pair colour with text or an icon; status is never colour alone.
- Check every UI change in light and dark goldens.

**Don't**
- Don't use red for warnings, or amber for destructive actions.
- Don't add shadows, gradients or glass to content cards.
- Don't use emoji as iconography.

## Direction

Owner direction of 2026-12-13 (relayed on FAH-658). The references, anti-references, tone and rules below are the owner's; the signature move is the Design Consultant's proposal and is **not approved yet**.

**Tone:** calm, clear, modern, trustworthy. Colour only for meaning. Light and dark are equal and follow the system setting; every mockup is made in both, dark checked first.

### References (what to take)

| App | Take | Not wanted |
|---|---|---|
| Strava | Two-column figure grid (small label, big number); one accent for actions plus a second colour for meaning; charts with axes and a dashed average line; map with a pull-up sheet; simple outline icons, one stroke weight | Upsell button, locked section |
| Apple Health | Cards with large radii on a light grey ground; coloured icon and title per card on a white surface; big number with small unit and a mini chart; hierarchy and simplicity | Saturated colours (a bit harsh), floating pill navigation, gradient header |
| byAir | The profile summary card (four figures, small-caps labels) as the model for a Today summary; grouped settings cards; green for good, one accent for actions; old value struck through next to the new one; a photo behind a readable surface only as atmosphere | Floating pill navigation, ads at the top of the profile, the loud yellow block as a general style |
| Oceanic+ (feel, not content) | Tiles with one big number and a small label, soft corners, muted palette | n/a |

### Anti-references

- **Country Tracker:** everything equally bold; every element in a border or pill (even each calendar day); the accent on arrows, icons and navigation; settings in one flat list; a permanent promo banner; an empty state without an action. Its country list with day counts answers the same question as NomadTrack and is laid out acceptably; the surroundings are what is loud.
- **SSI:** red as brand, category and status at once; hard black and white; a poster-wall start page; a floating bar over content.
- The floating pill navigation in any app.

### Adjectives

Calm, clear, modern, trustworthy.

### Rules

1. One background per screen; no gradient or background change.
2. One accent colour, only for actions. Category colours muted, on icon and title only. Red only for danger.
3. At most one loud element per screen, and it is what the user needs in that moment: a limit that is near, a document about to expire. Everything else stays calm. This rule is about **signal colour**: warning, danger, and the figure the user needs now. Loud means warning or danger, never category or brand. Content imagery (rule 8) is not signal colour and is not counted here, but it is bound by the test in rule 8.
4. Weight as a gradient: big number, medium title, small light label. Not everything bold.
5. Borders and pills only for things you tap, not for displays.
6. Navigation is fixed at the bottom edge: it does not float and overlays nothing. At most five destinations.
7. No advertising or upgrade banners in content. Empty states name the next action.
8. Images only when they carry information, and behind a readable surface. **Content imagery** (an image that identifies something, such as a country flag) may use colour, but it must never outweigh the loud element: if on any screen the loud element is no longer the first thing seen (squint test on the mockup: blur it until text is unreadable and see what stands out), the imagery is reduced to its neutral variant on that screen.
9. Settings in groups with a heading: one card per group, rows with icon, title, subtitle, chevron.
10. Charts have axes and a reference line. A change shows the old value struck through next to the new one.
11. A short summary on top: three to four key figures in one card, one small-caps label each (Today: days per country in the current period).

### Signature move (owner's choice, 2026-12-14)

**The one loud figure.** Every screen is calm and tonal. When a limit is near (183-day, Schengen 90/180) or a document is about to expire, that single figure is the only warm element: it states the remaining days plainly ("12 days left"), carries the warning tone, and sits at the top with a chart that has a dashed limit line. When nothing is near, nothing is loud. Chosen over "summary card first" in mockup round 1 (`docs/design/FAH-658/mockup.html`); the days-per-country summary stays directly below it on Today.

### Mockup round 2 (little data, forecast and country badge decided)

- **Little data.** Numbers from day 1; charts and forecasts only after **14 recorded days** (a 180-day window with fewer points is noise). Before that: no chart, a progress bar and one sentence ("Charts and forecasts appear after 14 days of recording. Today is day 9."). With nothing recorded, an empty state names the next action ("Add a past stay", "Check tracking").
- **Forecast (decided by the owner, 2026-12-14; to be specified and built in separate issues).** Schengen counts days present in a rolling 180-day window, so a straight line at today's pace is wrong: days leaving the window on the way lower the count. The estimate replays the window forward one day at a time, assuming the user stays in the area every day from today, and drops the days that age out of the 180-day window as it goes. The first day the count reaches 90 is the forecast date. It is labelled **Estimate** and says "if you keep staying". In the sample, a straight line from today says 26 Dec; the window says 11 Jan, because older days leave from 24 Dec. No forecast is shown when the user is outside the area, when there are fewer than 14 recorded days, or when the limit is never reached in the horizon; then one sentence says why.
- **Country badge (decided by the owner, 2026-12-14): real flags, round, no code caption.** Artwork drawn for a circle, not a 4:3 flag cropped round. Minimum **40 dp** for a flag; below that, the neutral code badge (ISO code on one calm neutral tint, no colour per country). Name or code always stays as text next to the flag (accessibility; the flag is decorative). Sizes in the mockup: 56 dp country detail header, 40 dp Statistics rows, 44 dp current stay on Today. The code caption under the flag is rejected (taller, uneven rows); colour per country is rejected.
- **Statistics page.** With the badges the page reads as a ledger: figures, badges, bars. The quiet look is intended; colour appears on Statistics only if a figure becomes a warning.
- **Flag artwork and licence.** The mockup embeds **circle-flags by HatScripts** (MIT, copyright 2026 HatScripts, https://github.com/HatScripts/circle-flags, files read from its `gh-pages` branch) for every badge. **flag-icons by lipis** (MIT, https://github.com/lipis/flag-icons) is embedded only in the crop-comparison sheet (`?sheet=r3-flag-crop`), to show what a plain 4:3 flag looks like cropped round (Portugal's shield cut, Nepal's pennant garbled); it is not the artwork the app would ship. **Attribution:** the MIT licence requires the copyright notice and licence text in copies or substantial portions, so the app's licences screen lists circle-flags with its notice. **Legal:** the MIT licence covers the files as files; a few national flags have statutory use rules in some countries, so a legal read comes before release. Not used: Twemoji flags (CC-BY 4.0, attribution), OpenMoji (CC BY-SA 4.0, share-alike), Noto Emoji (font OFL 1.1, images Apache 2.0, flag artwork from region-flags with its own licence).
- **Squint test on the flag badge (2026-12-14, repeated in round 4).** Light themes: the tinted loud card is first on every screen. Dark themes: bright flag discs (Spain, Portugal, Japan, Germany) pulled the eye ahead of the dim tinted card on Today and Trips, and the Portugal flag was close on Visas. Applying the rule from rule 8: **on any screen that has a loud element, badges use the neutral code badge; flags appear on screens without one** (Statistics, country detail, and the all-clear state of Today, Visas and Trips). Flags also contain red and green, the danger and good colours, which is one more reason to keep them away from status rows. The mockup applies this automatically.

### Palette proposal (round 2, open)

A neutral cool-grey ground, one accent for actions, one warning tone for the loud figure, red only for danger, a muted green for "good". Used in the mockup; not final.

| Role | Dark | Light | Contrast (dark / light) |
|---|---|---|---|
| Background (one per screen) | `#0F1115` | `#F1F2F5` | n/a |
| Card | `#181B21` | `#FFFFFF` | n/a |
| Text | `#ECEEF2` | `#14171C` | 14.8 / 18.0 on card |
| Muted text | `#98A0AD` | `#5C6472` | 6.5 / 6.0 on card |
| Accent (actions only) | `#8FA8FF` | `#3550D6` | button text 8.2 / 6.4 |
| Warning (the one loud figure) | `#EDB84F` on `#2B2414` | `#8F5B00` on `#FFF1CF` | 8.5 / 5.1 |
| Danger | `#F2766B` | `#B3261E` | 6.22 / 6.54 on card (see Status levels) |
| Good | `#5DB892` | `#1B7A55` | 7.18 / 5.30 on card (see Status levels) |
| Country badge | `#2A303A` | `#E4E7EE` | text 11.4 / 14.5 |

Selected navigation is shown by weight and text colour, not by the accent (anti-reference: accent on navigation).

### Status levels, colours and thresholds (round 4, proposal for the owner to confirm)

**Levels.** Every status carries an icon, text and colour; colour is never the only signal. The shapes differ so the levels stay apart without colour.

| Level | Meaning | Icon | Text example | Where it shows |
|---|---|---|---|---|
| Good | A check the user may doubt came out fine | circle with check | "Valid · 2 years 10 months left" | Visas tab, detail screens, the all-clear row on Today. Not in Today lists: valid documents there are plain text (colour only for meaning) |
| Normal | Nothing to act on | none | "41 of 90 days · 49 left" | Everywhere; neutral muted text and bar |
| Warning | Act soon | triangle with ! | "12 days left" | Level line, bar fill and, when it is the one loud element, the tinted card |
| Danger | Act now, or already over | octagon with ! | "Expires in 21 days", "5 days over the limit" | Same as warning |

**Tokens and contrast** (text at least 4.5:1, non-text at least 3:1; measured with the WCAG relative-luminance formula; no pair failed, so none was changed):

| Token | Dark | Light | Text on card | Text on page | Text on its tint | Bar fill on track |
|---|---|---|---|---|---|---|
| Good | `#5DB892` | `#1B7A55` | 7.18 / 5.30 | 7.86 / 4.74 | n/a (never tinted) | 5.59 / 4.24 |
| Warning | `#EDB84F`, tint `#2B2414` | `#8F5B00`, tint `#FFF1CF` | 9.50 / 5.73 | 10.41 / 5.12 | 8.48 / 5.11 | 7.41 / 4.58 |
| Danger | `#F2766B`, tint `#2E1916` | `#B3261E`, tint `#FDE7E4` | 6.22 / 6.54 | 6.82 / 5.84 | 5.98 / 5.52 | 4.85 / 5.23 |

Muted text on the warning and danger tints: 5.84 / 5.32 and 6.29 / 5.03; normal bar fill on track 5.10 / 4.77. The tints themselves are only 1.04 to 1.18 against the card, so they are decoration; the icon, the text and the bar carry the signal.

**Thresholds (proposal).** Limits are measured in days left, so a 30-day stay and a 182-day count behave sensibly:

| Level | Limit bar rule | Schengen 90 | 183-day rule (limit reached at 183, so 182 allowed) | A 30-day stay |
|---|---|---|---|---|
| Normal | more than 20 % left | up to 71 used | up to 145 used | up to 22 used |
| Warning | 20 % left or less, but at least 7 days of floor | 72 to 85 used (18 to 5 left) | 146 to 172 used (36 to 10 left) | 23 to 27 used (7 to 3 left) |
| Danger | 5 % left or less (minimum 2 days), or over | 86 or more used (4 left or fewer), over at 91 | 173 or more used (9 left or fewer), breach at 183 | 28 or more used (2 left or fewer) |

Expiry thresholds, in days until the document ends: **passport** warning at 180 days or less, danger at 90 days or less or expired. **Visas, permits and other documents** warning at 90 days or less, danger at 30 days or less or expired. The audit started at 80 % / 95 % for bars and 90 / 30 for documents; the changes are the days-left form for bars (the 80 % ratio is kept, with a floor for short limits) and the longer passport window.

*What is fixed and what is ours.* Fixed by law or authority: the Schengen limit of 90 days in any 180 (EU rules; glossary: Schengen 90/180), the 183-day rule's existence and its counting (varies by country and tax treaty; the app counts a simplified tax year, see the glossary), and every visa or permit date (set by the issuing authority). Passport validity needed for entry is set by each destination (the Schengen area asks for at least 3 months beyond departure, many other states ask for 6 months), which is why 180 and 90 days are proposed for passports. **No ADR defines any threshold**; the percentages and days above are our proposal. The code today has five different values for the same idea: 0.8 and 0.95 for stat cards, 30 days for visas on Today and in the tab badge and detail, 14 days in the Visas list, 90 days on Profile and 180 days on a document's detail screen. The proposal collapses them into two profiles.

*Confidence.* A level is computed on the count that includes Weak Days (Low Day Confidence), the cautious reading. The screen says so in text ("includes 3 low-confidence days"); there is no separate level for uncertainty.

*Open wording.* The glossary defines **Breach** as a projected violation produced only by Planned Trips. A recorded count over the limit has no glossary term yet; the mockup says "over the limit". The owner decides the term.

**One loud element when several exist.** Danger beats warning. Within the same level the item with the earliest consequence wins: the earliest expiry date, or the earliest day a limit is reached. If still tied, a limit beats a document. The loud item gets the tinted card (and the chart, if it has one). Every other item keeps its icon, text and colour in a quiet row: no tint, no chart. On Today with a visa expiring in 21 days (danger) and Schengen at 12 days left (warning): the visa is loud, Schengen becomes a quiet amber row. The Visas and Trips tabs choose their loud item among the items on that tab by the same rule.

## Decisions

Status **fixed** (only the owner reopens, through an ADR where one exists), **reopened** (to be decided, with a proposal and a mockup), **open** (nothing is decided; compare options in mockups). Statuses from the owner's answers on Paperclip issue FAH-644 (plan, section D2) and the owner's direction on FAH-658 of 2026-12-13. Only ADRs are owner-only.

| Decision | Status | Where it lives | Next |
|---|---|---|---|
| Status-colour semantics and thresholds | **reopened** (proposal ready) | Proposal in Status levels, colours and thresholds above, mocked on Today, Visas, Trips (`?sheet=r5-levels`, `r5-today`, `r5-visas`, `r5-trips`). Constrained by Rules 2, 3, 8 | Owner checks the values and confirms; then a tokens-in-code ticket |
| Stats as a navigation tab | **fixed** (rejected) | Owner, 2026-12-14: three tabs (Today, Trips, Visas); Statistics is reached from Profile; the days-per-country summary stays on Today. Mockup round 1 variant N1 rejected | none |
| Colour palette | **fixed** (working palette) | Owner, 2026-12-14: the Palette proposal above is the working palette. Final token names and values are set when it is built into the Compose theme; Danger and Good are not yet shown in a mockup | Tokens-in-code ticket |
| Typeface and type scale | **open** | Incumbent: system Roboto, tabular numerals | Compare in mockups; tabular numerals for figures stay a requirement |
| Components, shapes and screens | **open** | Incumbent: `ui/components/`. Trips and Visas screens are not yet mocked | Per screen brief |
| Navigation structure | **fixed** | Owner, 2026-12-14: Today, Trips, Visas fixed at the bottom edge, nothing overlaid (Rule 6); Profile and Settings behind the avatar; Statistics from Profile | none |
| Settings layout | **fixed** | Owner, 2026-12-14: grouped cards (Rule 9) as in the round 1 mockup | Build when scheduled |
| Bottom bar | **fixed** (solid) | Owner, 2026-12-14: solid, fixed at the bottom edge, overlays nothing (Rule 6). Frosted is rejected. This replaces the incumbent Haze bar in `NomadTrackApp.kt` when the redesign is built | none |
| Schengen forecast on the chart | **fixed** (decided, to be built) | Owner, 2026-12-14. Estimate labelled "Estimate · if you keep staying", rolling 180-day window calculation (Direction, round 2), shown after 14 recorded days, never outside the area. Needs its own spec and a separate implementation issue | Spec issue, then build |
| Country badge | **fixed** | Owner, 2026-12-14: real flags (circle-flags, MIT), round, no code caption, minimum 40 dp, neutral code badge below that, name or code always as text. Rules 3 and 8 above. Legal read of national-flag use rules before release; attribution on the licences screen | Spec in the badge component ticket |
| Kotlin Multiplatform with native UI per platform | **fixed** | [ADR 0005](docs/decisions/0005-kotlin-multiplatform-with-native-ui.md) | none |
| Local-first, no server: no screen implies an account or a cloud | **fixed** | [ADR 0008](docs/decisions/0008-local-first-no-server.md) | none |
| Day attribution in the timezone of record | **fixed** | [ADR 0012](docs/decisions/0012-day-attribution-timezone-of-record.md) | none |
| Planned trips never enter the recorded history; planned and recorded stay visibly apart | **fixed** | [ADR 0015](docs/decisions/0015-planned-trips-behind-the-wall.md) | none |
| No dynamic colour (Material You) | **fixed** | Owner, 2026-12-14. No ADR; this file is the record (`NomadTrackTheme.kt` already does not offer it) | none |
