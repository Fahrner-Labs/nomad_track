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

> **Style guide:** [docs/design/styleguide.html](docs/design/styleguide.html) is a one-file cheat sheet (colours generated from `Color.kt`, status levels, type, shapes and the component templates with when / when not / how many). It is the design reference, not the truth: `Color.kt`, this file and the Roborazzi goldens win. `python3 scripts/styleguide.py` regenerates it; `StyleguideTest` in `./gradlew gate` fails when it drifts.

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

One exception, chrome only: the bottom navigation bar is frosted (Haze `ultraThin`) and blurs the tab content scrolling beneath it. The screen header is not frosted: `ScreenHeader` is pinned with an opaque `page` background including the status-bar inset; content starts below it and scrolls underneath it, with a 1 dp `outline` divider only once content has scrolled under it. Content layers are never glass.

## Shapes

`extraSmall` 8 dp (chips), `small` 12 dp (inner cards), `medium` 16 dp (stat cards, banners), `large` 20 dp (hero cards), `extraLarge` 28 dp (sheets). No shape smaller than 8 dp.

**Buttons are 12 dp rectangles** (owner decision 2026-12-15, FAH-707): one shape family with fields, the segmented control and cards, not the Material pill. It applies to every `NomadButton` style and size (Compact is a 36 dp face in a 48 dp touch target) and to `HoldToConfirmButton`. The shape lives on the theme as `MaterialTheme.shapes.button`; Material 3 buttons hardcode a pill, so raw `Button`, `FilledTonalButton`, `OutlinedButton` and `TextButton` calls are banned in app sources and guarded by `NomadButtonTest`.

## Components

**The kit rule.** Kit components are the only way to draw a button, header, icon, dialog or navigation item: use `NomadButton` (not raw `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton`, `FloatingActionButton` or `ExtendedFloatingActionButton`), `ScreenHeader` (not `TopAppBar`, `LargeTopAppBar` or `CenterAlignedTopAppBar`), `NomadIcons`/`NomadIcon` (not `Icons.*` from `material-icons-extended`), `NomadNavigationBar` (not `NavigationBarItem`) and `NomadDialog` (not raw `AlertDialog`). `verifyNomadKitUsage` in `./gradlew gate` enforces this in app UI and feature code and names the kit component to use instead; the allow-list is the kit files `NomadButton.kt`, `ScreenHeader.kt`, `NomadNavigationBar.kt` and `NomadDialog.kt` themselves.

- **NomadButton**: the only button in the app (`ui/components/NomadButton.kt`): `Primary`, `Secondary`, `Quiet`, `Destructive`; `Regular` (48 dp, 14 sp, padding 10/16) or `Compact` (36 dp face in a 48 dp touch target, 13 sp, padding 6/14); optional leading icon slot; `enabled`, `loading` (spinner plus label) and `block`; 12 dp rectangle. Low-emphasis danger is `Quiet` with `danger = true`; `Destructive` is the filled dialog button. Screens follow the kit rule of at most one loud (Primary or filled Destructive) button per screen.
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
8. Images only when they carry information, and behind a readable surface. **Content imagery** (an image that identifies something, such as a country flag) may use colour, but it must never outweigh the loud element, and it is **muted, never swapped**: the same component, at the same size, on every screen. If on any screen the loud element is no longer the first thing seen (squint test on the mockup: blur it until text is unreadable and see what stands out), first strengthen the loud element, then, only if that is not enough, mute the imagery (reduce saturation or add a slight overlay) by only as much as needed. A neutral replacement is used only where the imagery cannot be shown at its minimum size.
9. Settings in groups with a heading: one card per group, rows with icon, title, subtitle, chevron.
10. Charts have axes and a reference line. A change shows the old value struck through next to the new one.
11. A short summary on top: three to four key figures in one card, one small-caps label each (Today: days per country in the current period).

### Signature move (owner's choice, 2026-12-14)

**The one loud figure.** Every screen is calm and tonal. When a limit is near (183-day, Schengen 90/180) or a document is about to expire, that single figure is the only warm element: it states the remaining days plainly ("12 days left"), carries the warning tone, and sits at the top with a chart that has a dashed limit line. When nothing is near, nothing is loud. Chosen over "summary card first" in mockup round 1 (`docs/design/FAH-658/mockup.html`); the days-per-country summary stays directly below it on Today.

### Mockup round 2 (little data, forecast and country badge decided)

- **Little data.** Numbers from day 1; charts and forecasts only after **14 recorded days** (a 180-day window with fewer points is noise). Before that: no chart, a progress bar and one sentence ("Charts and forecasts appear after 14 days of recording. Today is day 9."). With nothing recorded, an empty state names the next action ("Add a past stay", "Check tracking").
- **Forecast (decided by the owner, 2026-12-14; to be specified and built in separate issues).** Schengen counts days present in a rolling 180-day window, so a straight line at today's pace is wrong: days leaving the window on the way lower the count. The estimate replays the window forward one day at a time, assuming the user stays in the area every day from today, and drops the days that age out of the 180-day window as it goes. The first day the count reaches 90 is the forecast date. It is labelled **Estimate** and says "if you keep staying". In the sample, a straight line from today says 26 Dec; the window says 11 Jan, because older days leave from 24 Dec. No forecast is shown when the user is outside the area, when there are fewer than 14 recorded days, or when the limit is never reached in the horizon; then one sentence says why. Specified in [docs/spec/schengen-forecast.md](docs/spec/schengen-forecast.md) (FAH-662).
- **Country badge (decided by the owner, 2026-12-14): real flags, round, no code caption.** Artwork drawn for a circle, not a 4:3 flag cropped round. The flag is the same component at the same size on every screen (56 dp country detail header, 44 dp current stay, 40 dp rows and summary). Minimum **40 dp** for a flag; below that, the neutral code badge (ISO code on one calm neutral tint, no colour per country). Name or code always stays as text next to the flag (accessibility; the flag is decorative). The code caption and colour per country are rejected. Round 5: the owner rejected switching to code badges on screens with a loud element (it looks like a different UI and could read as a bug); flags stay everywhere, muted only if needed (rule 8). Implemented in `ui/components/CountryBadge.kt` (FAH-665): three contract sizes (56 / 44 / 40 dp), a full-colour flag at 40 dp and above, and the neutral code badge below 40 dp or for an unknown code; muting levels are available as a fallback only.
- **Statistics page.** With the badges the page reads as a ledger: figures, badges, bars. The quiet look is intended; colour appears on Statistics only if a figure becomes a warning.
- **Flag artwork and licence.** The mockup embeds **circle-flags by HatScripts** (MIT, copyright 2026 HatScripts, https://github.com/HatScripts/circle-flags, files read from its `gh-pages` branch) for every badge. The app bundles 251 vector drawables from that library at commit `0f94d537` (the 250 country codes in `CountryCatalog` plus the European Union flag for the Schengen card), and lists circle-flags with its copyright notice on the About & legal screen. **flag-icons by lipis** (MIT, https://github.com/lipis/flag-icons) is embedded only in the crop-comparison sheet (`?sheet=r3-flag-crop`), to show what a plain 4:3 flag looks like cropped round (Portugal's shield cut, Nepal's pennant garbled); it is not the artwork the app would ship. **Attribution:** the MIT licence requires the copyright notice and licence text in copies or substantial portions, so the app's licences screen lists circle-flags with its notice. **Legal:** the MIT licence covers the files as files; a few national flags have statutory use rules in some countries, so a legal read comes before release. Not used: Twemoji flags (CC-BY 4.0, attribution), OpenMoji (CC BY-SA 4.0, share-alike), Noto Emoji (font OFL 1.1, images Apache 2.0, flag artwork from region-flags with its own licence).
- **Icon artwork and licence.** The app's icons are Lucide 1.92.0 (ISC, https://lucide.dev; the Feather-derived icons are MIT, Copyright (c) 2013-present Cole Bemis). The source SVGs are checked in at `androidApp/src/main/icons/lucide/`; `NomadIcons` is generated from them and has no runtime dependency on a third-party Compose icon port. Lucide is listed on the About licences screen with both notices, and the full text is in `THIRD_PARTY_NOTICES.md` alongside circle-flags' notice.
- **Squint test on the flag badge (round 5, 2026-12-14).** Light themes: with the stronger loud fills below, the tinted card is first on Today, Visas and Trips at full-colour flags. Dark themes: with the old loud fills (`#2B2414`, `#2E1916`) the bright flag discs pulled the eye ahead of the card; with the stronger fills (`#46370F`, `#4C2520`) the card is first at full colour. **Owner-confirmed (2026-12-14): the squint test passed on Today and Trips after the colour and flag changes (viewed by the owner).** **Recommendation: full-colour flags with the stronger loud fills; no muting.** Muting stays available as a fallback (level 1: saturation 75 %, brightness 92 %; level 2: saturation 50 %, brightness 85 %) if a device test shows the card is not first. Flags carry red and green, the danger and good colours; text and icons carry the meaning there, so this is not a failure.

### Palette (fixed, aligned with Dive Hub)

A neutral cool-grey ground, one accent for actions, one warning tone for the loud figure, red only for danger, a muted green for "good". Final values (owner decision, 2026-12-14), aligned with Dive Hub; status colours and the contrast table are below.

| Role | Dark | Light | Contrast (dark / light) |
|---|---|---|---|
| Background (one per screen) | `#12171B` | `#F2F4F6` | n/a |
| Card | `#1B2229` | `#FFFFFF` | n/a |
| Text | `#EAEFF2` | `#141A1F` | 13.9 / 17.5 on card |
| Muted text | `#9AA8B3` | `#5A6873` | 6.6 / 5.7 on card |
| Accent (actions only) | `#8FA8FF` | `#3550D6` | button text 8.2 / 6.4 |
| Warning | `#F2B44A`, loud fill `#5E4207`, calm tint `#3A2B10` | `#8A5300`, loud fill `#FFD98A`, calm tint `#FFF1D6` | see Status levels |
| Danger | `#FF8A97`, loud fill `#661A26`, calm tint `#3D151C` | `#B3122B`, loud fill `#F9C3CB`, calm tint `#FDEAED` | see Status levels |
| Good | `#5FC58A` | `#1F7A4A` | see Status levels |
| Country badge | **fixed** | Owner, 2026-12-14: real flags (circle-flags, MIT), round, no code caption, same component everywhere, minimum 40 dp (neutral code badge below that), name or code always as text. Rule 8: muted, never swapped. Legal read of national-flag use rules before release; attribution on the licences screen | Built in FAH-665 (`ui/components/CountryBadge.kt`); legal read owner card open on FAH-665 before release |

Selected navigation is shown by weight and text colour, not by the accent (anti-reference: accent on navigation).

### Status levels, colours and thresholds (palette fixed)

**Levels.** Every status carries an icon, text and colour; colour is never the only signal. The shapes differ so the levels stay apart without colour.

| Level | Meaning | Icon | Text example | Where it shows |
|---|---|---|---|---|
| Good | A check the user may doubt came out fine | circle with check | "Valid · 2 years 10 months left" | Visas tab, detail screens, the all-clear row on Today. Not in Today lists |
| Normal | Nothing to act on | none | "41 of 90 days · 49 left" | Everywhere; neutral muted text and bar |
| Warning | Act soon | triangle with ! | "12 days left" | Level line, bar fill and, when it is the one loud element, the tinted card |
| Danger | Act now, or already over | octagon with ! | "Expires in 21 days", "Overstay · 5 days over" | Same as warning |

**The palette is fixed (owner, 2026-12-14): the Dive Hub-aligned palette is the only palette.** It is the right-hand side of `?sheet=r7-light` for light and the `.dark` values (round 5b, shown in `?sheet=r7-dark`) for dark; `r7-light` covers light only. Every current sheet and switch in the mockup uses it. Older variants (round 4 colours, the round 5 "before", flag muting levels) are marked superseded in the file.

| Token | Dark | Light | Dive Hub round 3 (dark / light) |
|---|---|---|---|
| Warning text, icon, bar | `#F2B44A` | `#8A5300` | same |
| Warning calm tint / loud fill | `#3A2B10` / `#5E4207` | `#FFF1D6` / `#FFD98A` | same |
| Danger text, icon, bar | `#FF8A97` | `#B3122B` | same |
| Danger calm tint / loud fill | `#3D151C` / `#661A26` | `#FDEAED` / `#F9C3CB` | same |
| Good text, icon, bar | `#5FC58A` | `#1F7A4A` | same |
| Good tint | `#14301F` | `#E4F4EB` | same |
| Ink (text) | `#EAEFF2` | `#141A1F` | same |
| Muted text | `#9AA8B3` | `#5A6873` | `#9AA8B3` / `#5D6B76` (light `#5A6873`, one step darker) |
| Supporting text on a loud fill | `#D2D7DF` | `#44505B` | Dive Hub uses ink |
| Page, card | `#12171B`, `#1B2229` | `#F2F4F6`, `#FFFFFF` | same |
| Accent (actions only) | `#8FA8FF` | `#3550D6` | `#5EAEE0` / `#1F78B4` (kept: Dive Hub's light accent is 4.32:1 as text on the page) |

The status colours (warning, danger, good, their tints and fills) are identical to Dive Hub round 3. The ink and page/card neutrals are aligned with Dive Hub, and muted text follows Dive Hub in dark; light muted text is `#5A6873`, one step darker than Dive Hub's `#5D6B76`, because `#5D6B76` is 4.43:1 on the badge and 4.39:1 on the track (below 4.5:1). The accent stays NomadTrack's (`#3550D6` / `#8FA8FF`): Dive Hub's light accent `#1F78B4` is 4.32:1 as text on the page, below 4.5:1.

**Round 5 colour changes (owner: light mode too quiet; Dive Hub round 3 is the reference).** The first round-5 attempt (stronger fill, neutral text) is superseded by aligning with the Dive Hub round 3 notices (FAH-657, `dive-hub-mockups.html`), which the owner prefers. Side by side in light mode, Dive Hub against NomadTrack round 5, these were the differences:

| | Dive Hub round 3 | NomadTrack round 5 (first attempt) | Decision |
|---|---|---|---|
| **Fill strength** | Two tiers: a calm tint on every warning or danger notice (`#FFF1D6`, `#FDEAED`) and a stronger fill only for the one loud notice (`#FFD98A`, `#F9C3CB`) | One tier: the strong fill on the loud card; other warnings as plain white rows without tint | Adopt the two tiers: the quiet row gets the calm tint, the loud card the strong fill |
| **Text colour** | The title in the status colour, semi-bold; the body in ink | Neutral ink for everything in warnings | Adopt: title and level line in the status colour at weight 600, body in ink-like text |
| **Icon** | Status-colour icon, 22 px, 26 px on the loud notice; same shapes (triangle, octagon, circle with check) | Same shapes at 18 px | Keep 18 px in lists; the loud card keeps its icon at 18 px for now (size is a component detail for the Compose redesign) |
| **Amber hue** | `#8A5300` text and icon; dark `#F2B44A` | `#8F5B00`; dark `#EDB84F` | Adopt `#8A5300` and `#F2B44A`. It is slightly darker: `#8F5B00` on the strong fill was 4.24:1 as text and failed, `#8A5300` is 4.68:1 |
| **Danger hue** | Crimson `#B3122B` on `#F9C3CB` (pinker); dark `#FF8A97` on `#661A26` | Red-orange `#B3261E` on `#FFC5BD` | Adopt the Dive Hub crimson; it reads as one family and `#B3122B` is 4.51:1 on the strong fill |
| **Good** | `#1F7A4A`, tint `#E4F4EB`; dark `#5FC58A` | `#1B7A55` (a little teal) | Adopt the Dive Hub green |
| **Dark loud fills** | `#5E4207`, `#661A26` (stronger) | `#46370F`, `#4C2520` | Adopt; the flag squint test still passes, with a larger margin |
| Neutrals | Cooler: light `#F2F4F6`, dark `#12171B` / `#1B2229` | `#F1F2F5`, dark `#0F1115` / `#181B21` | Not changed here; the NomadTrack neutrals were approved with the palette. Worth aligning when the tokens go into code |
| Type | Poppins | System Roboto | Not part of this change; typeface is still open |
| Tag chips ("NOTE", "CAUTION") | Filled labels | none | Not adopted: rule 5 reserves pills and borders for things you tap |

The warning and danger text in the loud card is coloured again, so the rule is: **title, number and level line carry the status colour; the supporting sentence is ink-like** (`#44505B` light, `#D2D7DF` dark; the muted text fails on the strong fills, 4.06 and 3.58 in Dive Hub's values). `?sheet=r7-light` shows round 5 against the aligned version; `?sheet=r7-dark` the aligned dark; the Dive Hub reference crop is attached to FAH-658 as `round5b-dive-hub-reference-light.png`.

**Tokens and contrast, aligned with Dive Hub** (text at least 4.5:1, non-text at least 3:1; WCAG relative-luminance formula, final neutrals; dark / light):

| Pair | Dark | Light |
|---|---|---|
| Ink on card | 13.86 | 17.54 |
| Ink on page | 15.57 | 15.91 |
| Ink on badge | 11.46 | 14.17 |
| Ink on track | 11.60 | 14.03 |
| Muted on card | 6.60 | 5.73 |
| Muted on page | 7.41 | 5.20 |
| Muted on badge | 5.45 | 4.63 |
| Muted on track | 5.52 | 4.59 |
| Accent button text (on accent) | 8.16 | 6.42 |
| Accent on card | 7.05 | 6.42 |
| Accent on page | 7.91 | 5.82 |
| Warning text and icon on the strong fill | 5.05 | 4.68 |
| Warning text on the calm tint | 7.44 | 5.67 |
| Warning text on a plain card | 8.72 | 6.33 |
| Warning bar on track (non-text) | 7.30 | 5.06 |
| Danger text and icon on the strong fill | 5.36 | 4.51 |
| Danger text on the calm tint | 7.06 | 5.98 |
| Danger text on a plain card | 7.14 | 6.91 |
| Danger bar on track (non-text) | 5.98 | 5.53 |
| Supporting text on the warning / danger strong fill | 6.43 / 8.34 | 6.11 / 5.38 |
| Good text on card / on page | 7.53 / 8.45 | 5.33 / 4.83 |
| Good on tint | 6.68 | 4.68 |
| Good bar on track (non-text) | 6.30 | 4.26 |

*Where AA is tight:* light danger on the strong fill is 4.51:1 and light warning on it 4.68:1; both pass, with little margin, so the strong fills must not get any darker or the text any lighter. Light muted on the track is 4.59:1 and on the badge 4.63:1, so light muted is one step darker than Dive Hub's `#5D6B76` (`#5A6873`); dark muted passes all pairs. The fills against the card are only 1.3 to 1.6:1, so they are decoration; icon, text and bar carry the signal.

**Limit thresholds: fixed (owner, 2026-12-14).** One rule for every limit and stay permission of length L days: warning when days left is at most `max(floor(20 % of L), min(7, floor(L / 3)))`, danger when at most `max(floor(5 % of L), min(2, max(1, floor(L / 10))))` or when over. Schengen 90: warning from 72 used (18 left), danger from 86 used (4 left), **Overstay** above 90. A 30-day stay: warning from day 23 (7 left), danger from day 28 (2 left). A 14-day stay: warning from day 11 (4 left), danger at 1 left. **Tax-type limits are capped at Warning (owner, 2026-12-14):** the 183-day rule (reached at 183, so L = 182) shows Warning from 146 used (36 left) and **Limit reached** at 183, also at Warning; it never shows Danger, because reaching it is not a violation. Danger is for Overstay and expired documents only.

**Document thresholds by type (round 5; owner approved the passport, the rest is my proposal).**

| Type | How the app knows it | Rule | Law, authority or proposal |
|---|---|---|---|
| **Passport** | `PersonalDocumentType.PASSPORT` | Warning at 180 days or less, danger at 90 or less or expired | Approved by the owner. Entry rules ask for 3 to 6 months of validity (Schengen: 3 months beyond departure; many states: 6 months); the numbers are ours |
| **Residence permit, long-term visa** | `PersonalDocumentType.RESIDENCE_PERMIT`, or a `Visa` of type RESIDENCE, WORK or STUDENT | Warning at 90 days or less, danger at **45** or less or expired | Expiry date is set by the authority. 90 / 45 is my proposal: the owner's starting point was 90 / 30; I suggest 45 because renewals often need an appointment weeks ahead. Renewal windows differ per country and I have not verified any, so this is judgement |
| **Stay permission** (visa on arrival, visa-free stay, short-stay visa) | A `Visa` of type TOURIST, BUSINESS, TRANSIT, NO_VISA_REQUIRED or OTHER **with `maxStayDays` set** | Counts down the stay like a limit bar (L = `maxStayDays`, days used in the country from the stays), so a 30-day stay is calm for the first days | Length and counting rule are set by the authority; the levels are the limit rule above. If the visa also has an expiry date, the row also shows that line with the permit rule (90 / 45), and the worse level drives the row |
| Other documents (ID card, driving licence, other) | `PersonalDocumentType` ID_CARD, DRIVERS_LICENSE, OTHER | Warning at 90 or less, danger at 30 or less or expired | Proposal |

*How the app knows the type, and existing entries.* No schema change is needed: the types derive from fields the app already has (`PersonalDocumentType`, `VisaType`, `maxStayDays`). Existing entries get their type automatically on the first launch after the change, because it is computed, not stored. A visa the rule classifies wrongly needs an override field, which is a new column and so a migration the owner decides; I would not add it until a real misclassification shows up. A new entry shows the derived type and lets the user see which rule applies.

*The visa on arrival problem.* Under "danger at 30 days or less" a 30-day stay permission would be danger from day one. In the mockup (`?sheet=r6-types`) the 30-day stay is Normal at day 1, Warning at day 24 (6 left) and Danger at day 29 (1 left).

**Configurable thresholds (wanted by the owner; mocked, round 6 splits it into Warn and Remind below).** Mocked in Settings as a "Reminders and warnings" group and a detail screen (`?sheet=r6-settings`). My suggestion:
- *Configurable:* the **warning lead** per kind: days left for Schengen 90/180 (default 18) and the 183-day rule (36), a percentage for stay permissions (20 %, at least 7 days), and days before expiry for passport (180), residence permit (90) and other documents (90). The proposed values are the defaults, with Reset to defaults.
- *Not configurable:* the legal limits (data, not settings), how days are counted (never changes), and the **danger** level. A warning can never be set later than danger, and the minimum lead is bounded.
- *Cost:* a settings screen plus storage in user preferences, not in the database, so **no migration** and no owner-only schema file. The threshold function takes the lead values as parameters, so tests add table-driven cases for defaults, custom values, the bounds and the fallback when a stored value is missing. The notification scheduling for document reminders must recompute when a value changes. About 8 new strings in English and German and one or two new goldens. *Empty-state risk:* a user who sets a warning to its minimum sees no early warning; the bounds, and keeping danger fixed, limit this, but in an evidence app a late warning is a real cost, which is the argument for configuring only the warning and for clear "default" markers.

**Confidence.** A level is computed on the count that includes Weak Days (Low Day Confidence), the cautious reading, and the screen says so in text ("includes 3 low-confidence days").

**Terms (owner decision, 2026-12-14).** **[Overstay](docs/glossary.md#overstay)** is a stay beyond what a visa, permit or the Schengen rule allows (recorded days over the permitted stay). **[Limit reached](docs/glossary.md#limit-reached)** is for thresholds such as the 183-day tax rule, where reaching it is not a violation but the point from which something applies. **[Breach](docs/glossary.md#breach)** stays for planned trips (ADR 0015). The mockup text uses them: "Overstay · 5 days over", "Limit reached · 183 days in Germany", "Breach · 3 days over (projection)". The terms are defined in [docs/glossary.md](docs/glossary.md#rules-and-limits). The owner decided (round 6) that **Limit reached** is shown at the Warning level and tax-type limits are capped at Warning.

**One loud element when several exist.** Approved by the owner: danger beats warning. Within the same level the item with the earliest consequence wins (earliest expiry, or earliest day a limit is reached); if still tied, a limit beats a document. The loud item gets the tinted card (and the chart, if it has one). Every other item keeps its icon, text and colour in a quiet row: no tint, no chart. The Visas and Trips tabs choose their loud item among the items on that tab by the same rule.

**What is law and what is ours.** Fixed by law or authority: the Schengen 90 in 180, the 183-day rule's existence and counting (varies by country; the app counts a simplified tax year, see the glossary), every visa and permit date, the length of a stay permission. **No ADR defines any threshold.** The code used to have five different values for the same idea (0.8 and 0.95 for stat cards, 30 days for visas on Today and in the tab badge and detail, 14 days in the Visas list, 90 days on Profile, 180 days on a document's detail screen); they are now collapsed into the status-level function in `sharedLogic` (FAH-661).

### Warn and remind (decided, round 6)

*Working definition from the owner, checked against the app.* **Warn** is the status level shown in the app: it is computed from the thresholds each time a screen is drawn and keeps no state. **Remind** is a notification that the app sends, also when it is closed. Iris's definition is right, with these corrections from the code:
- The app **has reminders** for expiry and trips: visa expiry at the warning point, the danger point, 7 days and the day (`ScanForExpiryRemindersUseCase`, aligned in FAH-669; previously 30 / 7 / 1 / 0), document expiry at 180, 90, 30 and 0 days (`ScanForDocumentExpiryRemindersUseCase`), and planned trips that need a visa at 60, 30 and 14 days before the trip (`ScanForTripVisaRemindersUseCase`). They run from WorkManager scanners, with two notification channels (visa expiry, document expiry) that the user can tune in the system settings, and the `POST_NOTIFICATIONS` permission is declared.
- A reminder is **not sent at a chosen time of day** but when a scan finds an item has crossed a step. It is **stateful**: a store remembers the last step sent per item so each step fires once, and the store is cleared when the user edits or deletes the item. For visa expiry it also remembers the warning lead used, so changing a lead resets the marker and neither duplicates nor skips the new warning step (FAH-669).
- Reminders for **limits** (Schengen, 183-day, stay permissions) were added in FAH-672: a scanner, a dedupe store, a channel and a switch that defaults to off (see below).
- The steps are **tied to the levels** for visas and permits: a residence permit or long-term visa warns at 90 and is danger at 45, so it reminds at 90 / 45 / 7 / 0; other visas remind at 90 / 30 / 7 / 0 (custom warning leads replace the warning point). Personal documents keep 180 / 90 / 30 / 0 for every type by the owner's earlier decision.

*Decided by the owner (2026-12-14): two settings, tied by default.*
- **Warn me** drives the level: one lead per kind (the steppers), defaults as in Document types and Limit thresholds. Cost: low; it is a parameter of the pure threshold function, stored in user preferences, no migration.
- **Remind me** is an on/off switch per kind with steps; the default steps are the warning point, the danger point, 7 days and the day itself (expiries), so the first reminder arrives when the level turns Warning. Existing documents keep 180 / 90 / 30 / 0. A reminder for **limits** is new and defaults to off. Cost: higher. A new scanner and a dedupe store for limit crossings, a channel, strings in English and German, and tests. Changing a lead means the "last step sent" store for the affected items must be reset, or the user gets a duplicate or misses a step. The notification text shows days left on a lock screen, which is sensitive for this app; use a private lock-screen visibility.
- **Decided:** reminder steps are **not editable for now** (on/off only). Reminders for limits are **wanted and decided, default off, as separate new work**. The lock-screen visibility of reminders is **private**. Aligning the existing visa reminders (30 / 7 / 1 / 0) with the new warning point (90) and danger point (45) was done in FAH-669 (see below).

*Implemented in FAH-667.* Settings is regrouped into headed cards (rule 9): Tracking, Rules, Reminders and warnings, Data and privacy, Backup and export, Troubleshoot, About. The **Reminders and warnings** screen provides **Warn me** (six warning leads edited with the numeric selector, with visible defaults, a changed marker and Reset to defaults, bounded 5..45 days for limits, 10..50 % for stay permissions and 60..365 days for documents) stored in user preferences (`UserPreferences.warningLeads`, no migration) and passed into the status calculations. **Remind me** has on/off switches only for the kinds with working scanners: passport and other documents (180 / 90 / 30 days and the day), visas and permits (the warning point, the danger point, 7 days and the day, per visa/document kind; FAH-669) and planned trips that need a visa (60 / 30 / 14 days before the trip); with a switch off the worker skips its scan and consumes no step. The limits switch was added in FAH-672 (default off; see the next paragraph).

*Implemented in FAH-669.* Visa expiry reminder steps come from the status-level function for the visa's derived document kind (`visaReminderSteps`): the day, 7 days, the danger point and the warning point (including custom warning leads). The store keeps the warning lead alongside the last fired step; when the lead changes, only affected items reset and re-evaluate (a legacy 0/1/7/30 marker maps onto the new steps without duplicates while the lead stays default). Existing personal documents keep 180 / 90 / 30 / 0. Visa, document and trip-visa reminders use private lock-screen visibility with a public version that carries no days or country; planned-trip reminders stay 60 / 30 / 14 and every WorkManager interval is unchanged (12 h / 24 h).

*Implemented in FAH-672.* Limit reminders cover Schengen 90/180, the 183-day rule of the current country and stay permissions counting down the current stay. Steps come from the status-level function: the warning point, the danger point where the limit has one (tax-type limits cap at Warning and have no danger step), 7 days and the day the limit is reached. The scanner (`ScanForLimitRemindersUseCase`) runs from a 12 h WorkManager job and on app foreground and stay/visa changes; the dedupe store (`SharedPrefsLimitReminderStore`, no migration) keeps the last step, warning lead and period per limit and resets when a lead changes, the tax year or current stay rolls, the count drops below the warning point, or there is no current stay. Retroactive stay edits re-run the scan: a higher count fires only the tightest crossed step, a drop below a warning re-arms later steps. A new `limit_reminders` channel posts private lock-screen notifications with a public version carrying no days or country; wording uses the glossary terms Overstay and Limit reached. The **Limits** switch in Reminders and warnings is off by default.

### Numeric selector (component template; variant A selected, round 6)

A generic, product-neutral component for choosing a number in a range: `NumericSelector(label, unit, min, max, step, value, default)`. Dive Hub reuses it (depth, ppO2, GF limits). Working prototype: `mockup.html?demo=selector` (variants A, B, C by link; light and dark; tuning constants at the top of the file).
- **Shape:** a bottom sheet fixed to the bottom edge (it does not float; a scrim covers the page): label and Cancel, the current value large and in the middle (also a text field), a line "Was 18 days · Reset · Default 18", the control, plus and minus, a hint with the range and step, Done. The old value stays visible until Done; Reset returns to it; Cancel discards.
- **A, ruler (Apple Photos "Adjust" feel):** a tick ruler slides under a fixed marker; position control with inertia.
- **Selected by the owner (2026-12-14): A, the ruler.** The component is the ruler **plus** plus/minus, typing, keyboard and screen-reader input, mouse drag and wheel, and a haptic tick. The size rule is kept: up to 10 values plus/minus only, 11 to 30 plus quick picks, above 30 the ruler. B and C are **not selected**; see Considered.
- **B, edge-zone pad (the owner's idea, considered, not selected):** a pad below the value. The middle zone is **position control**: small movements map directly to steps (`B_FINE_PX_PER_STEP`). The two edge zones (`B_EDGE_FRACTION` of the width each) are **rate control**: holding the thumb there keeps changing the value until release, faster the further out (`B_RATE_MIN` to `B_RATE_MAX` steps per second, capped by the size of the range). Coming back to the middle re-bases the fine control, so the value does not jump. The edge zones are labelled "« fast" and "fast »", highlight while active, and the hint says "Hold a thumb at the edge to keep changing".
- **C, plus and minus with quick picks (not selected as a variant; it is the 11 to 30 values form):** chips (minimum, default, previous value, quarter points, maximum), press and hold on plus and minus repeats and speeds up (`C_HOLD_DELAY_MS`, `C_REPEAT_MS`, `C_ACCEL_AFTER`, `C_ACCEL_MULT`), and the value can be typed.
- **Never the only input.** Every variant also has plus and minus (hold to repeat), typing, keyboard (`role=slider`, arrows ±step, PageUp and PageDown ±10 steps, Home and End), mouse drag and wheel on desktop, a live region that announces the value, and `aria-valuemin`, `aria-valuemax`, `aria-valuenow` and `aria-valuetext` with the unit. The field owns min, max and step; typed values are snapped and clamped. A short haptic tick runs where `navigator.vibrate` exists (Android Chrome; on Compose use `HapticFeedback`).
- **Where the line is.** Up to **10 values**: plus and minus only (a ruler or pad adds nothing). **11 to 30 values**: plus and minus with quick picks. **More than 30**: the chosen variant. These are constants (`SMALL_RANGE_MAX_VALUES`, `MEDIUM_RANGE_MAX_VALUES`). The demo fields: warning lead in days (5 to 45, 41 values), share in percent (10 to 50, 41 values), passport reminder (60 to 365 step 5, 62 values), reminders per document (1 to 5, plain plus and minus).
- **Verified with a headless browser (mouse):** the ruler drag moves the value and glides; the pad's middle zone moves it directly (+45 px gave +5 steps); holding the pad's right edge climbs to the maximum and the left edge descends; coming back to the middle stops it; plus held for 1.2 s repeats; arrows, PageDown, wheel, typing (clamped at the maximum) and Reset work; a 5-value field shows plus and minus only.
- **Final tuning constants (FAH-664, `NumericSelectorTuning`):** `rulerDpPerStep = 14f`, `rulerFriction = 0.94f`, `rulerMinVelocityStepsPerMs = 0.015f`, `hapticMinGapMs = 35`, `holdDelayMs = 380`, `repeatMs = 90`, `accelerateAfter = 8`, `accelerateMultiplier = 3`, `wheelPxPerStep = 40f`, `smallRangeMaxValues = 10`, `mediumRangeMaxValues = 30`. The prototype's `TUNE` values are the final values; the device pass changed none of them.
- **Device pass (FAH-674; Pixel 7 Pro, Android 17, 420 dpi, gesture navigation, debug build `a2cdaa9`):** all eight device-facing constants were **kept** with measured evidence: 14 dp per step moved 7 to 15 on a 300 px slow drag and a 700 px/100 ms fling moved 7 to 72 (long ranges are not too slow, so no edge-zone pad); friction 0.94 settles in under about 0.5 s; the 0.015 steps/ms cutoff separates a deliberate drag (no glide) from a fling (glide); the 35 ms throttle with `HapticFeedbackType.SegmentTick` gives one clear tick per step; a 380 ms hold delay separates tap from hold; 90 ms repeat and acceleration after 8 repeats with a 3x multiplier give about 11 steps/s then about 33 steps/s, crossing 90 values in about 2.7 s and clamping at the ends. The sheet is fixed flush to the bottom and Done stays clear of the bottom gesture zone; the IME keeps the value and Done visible; typing snaps and clamps (comma accepted), Cancel discards, Reset restores the old value, Default restores the default; German wording fits; a hardware keyboard (injected events) works, with the first arrow consumed to move focus into the sheet.
- **Gesture navigation bug found on device and fixed:** the ruler sits inside 16 dp sheet margins, so touches near the screen edges at ruler height lay in the system back-gesture zone (about 30 dp) and triggered system Back, dismissing the sheet. A first fix excluded only the 16 dp-inset ruler box; the device re-check (FAH-675, build `a27ef6d`) still failed from the right edge (`x=1050`, inside the right gesture inset but outside the ruler bounds `42..1038`): system Back dismissed the sheet. The ruler's touch and exclusion band now spans the full screen width (the 16 dp inset remains only for the visible ticks and background), so drags from the outer margins change the value and both gesture edges are excluded. `NumericSelectorTest` asserts the slider bounds and exclusion rect reach both screen edges and a drag from the outer margin changes the value. The device re-check (FAH-676, build `63e5267`, Pixel 7 Pro, gesture navigation) **passed**: left edge, right edge and further-out right edge drags all changed the value without system Back, the sheet stayed open, and middle drag, fling/snap, Done, Cancel and back gesture outside the ruler band still worked.
- **Accessibility verified:** slider semantics with range info and unit (`days`), state description, live region, increment/decrement custom actions and `setProgress` are covered by `NumericSelectorTest`; on device the UI Automator tree shows the ruler as a `SeekBar` with its label, plus/minus as labelled buttons, and the value field as an `EditText` with a nested label node. TalkBack speech was **not** run on the shared device (enabling it changes a system accessibility setting); the value field's nested label/child node is the one item to confirm in a TalkBack-enabled pass.
- **Considered, kept as a note:** B's idea of **rate control at the edges** (holding the thumb at an edge keeps changing the value, faster further out) stays on file for much longer ranges. The Pixel 7 Pro pass showed the ruler is not too slow for the 90-value and 62-value cases, so it is not part of the component.
- **When to use, how many:** use for any bounded number where the user may need to travel far. Do not use for a choice among named options or for under 10 values. One selector sheet at a time.

### Today: the hero block (decided, round 6)

*Is it fixed to Schengen?* In the mockups, yes: the hero always showed the Schengen chart, and the "outside Schengen" state was a **mockup state only** (it removes the forecast); it was not a design decision. In the app today the Today screen shows two stat cards, the 183-day rule (home or current country window) and Schengen, the latter only `if (state.schengenApplies)` (it does not apply to EU, EEA or Swiss citizens). So the app is not Schengen-only either, and the Schengen-only hero is not the right content outside Schengen.

*Rule.* The hero is defined by a rule, not a region: **the most pressing limit that applies where the user is now**, chosen by the same loud-element rule (danger before warning, then earliest consequence). Layout and component stay identical; only the content and the tone change. The other applicable limits sit as compact rows with a mini bar directly below the hero, all visible. When nothing is near, the hero is the same card in its calm form (no tint) so the user still sees the nearest limit.

*Assumptions about what applies (to be confirmed; not legal logic):* inside the Schengen area (and Schengen applies to the user): Schengen 90/180, the 183-day rule of the current country, and a stay permission of the current country if the user has one; outside the area: the stay permission of the current country (visa on arrival or visa-free stay, often the tightest) and the 183-day rule of the current country. Which country counts for the 183-day rule outside the home country, and whether the app shows more than one country, is not settled by the glossary (it names a home country and a tax year).

*Three variants shown* (`?sheet=r8-hero-inside`, `r8-hero-outside`, `r8-hero-clear`; both themes):
1. **Hero by rule plus compact rows.**
2. **Carousel, loud card first,** with a visible pager header (each tab carries its level icon) and a peek of the next card.
3. **Schengen-only hero,** as in the earlier mockups.

*Decided by the owner (2026-12-14): variant 1.* Variants 2 and 3 are rejected (marked so in the mockup). Everything stays visible, so nothing important hides behind a swipe; the layout never changes; the same rule serves inside and outside the area. Variant 3 fails outside Schengen: the mockup shows a calm Schengen card while the visa-on-arrival stay with 5 days left is not on the screen at all. Variant 2 is acceptable only with the loud card always first and the pager always visible, but a second card can still be a warning the user does not see without swiping, and the two cards differ in height. The owner's drawback (different information inside and outside) is real but is the point: the rule shows what is pressing where the user is, and the content change is announced by the card title.

### Permission moments (FAH-703)

Permissions follow the owner's rule: ask only when the feature needs it, never ahead of time. The first-run wizard is
welcome plus first-stay setup: **Use my current location** is the only control that requests foreground location
(fine + coarse together in one system dialog; coarse-only counts as granted) and runs the one-shot country lookup.
**Pick a country manually** (the existing country search sheet) and **Skip** are always available; denial explains
the fallback and offers retry or app settings when permanently denied. Onboarding never requests background location,
notifications or battery exemption and never turns tracking on.

Guided tracking setup (`TrackingSetupScreen`, reached only from Today's tracking-off banner, Settings, Restore done or
Tracking health Fix) explains what tracking records before any prompt. **Turn on tracking** requests foreground
location, then a background-location rationale opens the system background dialog; denial keeps tracking off with
retry/settings, never a loop. Once both are granted tracking starts immediately. Battery optimization is an optional
explained step after tracking starts and is revisited from Settings/Tracking health only while tracking is on.
Notifications are requested once at the end of tracking setup for the ongoing tracking notice and border-crossing
prompts, and when a reminder switch is turned on (denied leaves the switch off and consumes no reminder steps;
permanently denied offers app settings). Restore applies settings without starting tracking; its done notice appears
only when the backup had tracking on and permissions are missing. The boot receiver component is enabled only while
tracking is on.

First-stay and guided tracking setup keep the content in a scrollable upper area and pin the step's actions at the
bottom within thumb reach, so a tall screen does not leave the buttons stranded in the middle. Optional follow-up
notes on the done screen are neutral tonal rows with a leading icon, visually separate from the lead paragraph.

Goldens: `permission_*` in `androidApp/src/test/screenshots/` cover first-stay and tracking-setup states in en and de,
light and dark, with large-font samples.

### Restore flow (FAH-690 mockup, built in FAH-702)

One restore flow is shared by the first onboarding screen and Settings > Restore, built to `docs/design/FAH-690/mockup.html`: file picker > checking > summary/confirm > restoring > done or failure, with one view model (`RestoreViewModel`, reusing `BackupController.inspect` / `import`) and one set of screens. The onboarding welcome offers two equal choice cards (start fresh / restore from a backup); re-entering the onboarding with data shows only **Get started**. The flow never requests permissions: **Open Today** marks onboarding complete and lands on Today, where the tracking-off banner explains what is missing and offers **Set up tracking**. **Set up tracking** on the done screen opens the guided tracking setup (FAH-703) outside the restore flow.

The summary is the confirm step. It shows the picked file, **Readable backup** with format/export date and date range, the counts (stays, border crossings, pings, visas, documents, planned trips, evidence files present), the integrity chain verdict and (per file) whether settings are included — format 9 and newer carry them, older backups say so. Degraded backups stay restorable with warnings for missing evidence files and a broken chain from a date. A fixed notice lists what does not come back: auto-backup folder, app lock, notification channels, permissions, verbose logging and tracking state. The confirm button depends on the phone's data, one screen: when the phone has no data the summary says nothing is overwritten and shows the primary **Restore** `NomadButton` (no wait); when it has records (the presence query fails closed), a danger notice says **This replaces your records** and the confirm action is the kit `HoldToConfirmButton` (danger outline, 2 s linear fill, 250 ms run-back, haptic ticks, reduced-motion stepped fill with counted label, screen-reader custom action **Replace all data** opening a `NomadDialog`). The screen picks the component from the one `databaseNotEmpty` boolean.

The revised failure screen uses a status mark (warning for storage full, unreadable file, not a NomadTrack file, empty file, newer format; info for no data; danger for unknown), a calm sentence, a three-part card (Your data, Your backup file: untouched, What to do with the recommended action) and the real error behind a collapsed, selectable, copyable **Technical details** expander. The primary action is **Try again** for storage or unknown failures, **Choose the file again** for an unreadable file and **Choose another file** for invalid, empty, newer or no-data files; **Back to start** leaves the flow. Storage and unknown failures report the restore was undone; select failures report nothing was changed.

The done screen shows the restored counts, the settings notice (included or missing) and the not-part notice, with **Open Today** and **Set up tracking**. The tracking-permission notice appears only when the restored settings had tracking on and tracking permissions are missing; restoring settings never auto-starts tracking. Goldens cover every state in en and de at default and 200 % font scale in light and dark (`restore_*` in `androidApp/src/test/screenshots/`). The old Settings restore confirmation and backup-check dialogs are deleted; Settings > Check a backup opens the same restore flow at its read-only checking/summary step.

### Trips and trip editor (FAH-707 frames, built in FAH-723)

The Trips tab is built to `docs/design/FAH-707/mockup.html` (`trips` and `trip`, with `delete` confirm from
`docs/design/FAH-706/mockup.html`). The What-If screen and its route and entry point are removed: the unsaved editor
is the what-if, and the "If you save this trip" column updates live while country or dates change. The Map screen, its
route, view model, Koin binding, MapLibre dependency and map strings are removed because nothing reached it.

Overlapping planned trips are allowed with a warning and stay in the list. **Owner decision, 2026-12-15:** a calendar
day inside two trips counts once in every total, for the trip that starts later (same start day: the later-saved
trip, higher id); both trips carry an Overlap tag and an info line, and the footer adds the day rule when any trip
overlaps. The domain simulation assigns each shared day to the later-starting trip before Schengen and 183-day counts
(`TripOverlap` in `SimulateTrips.kt`; no schema or ADR change).

Deviations from the frames: the inline add button reads **Add trip** (`planner_add`, per the FAH-723 issue text) where
the frame reads "Plan a trip" (the empty state keeps "Plan a trip"); country names come from `CountryCatalog` in
English in both languages, as on the rest of the app; the edit screen keeps the existing booking-confirmation and
graduation sections below the projection (the frame for row 56 is FAH-719); the status selector
(`NomadSegmentedField`) and notes field (`NomadTextField`) stay in the form though the `trip` frame draws only
country and dates (per the owner check on this issue; existing capability stays editable); the delete action is a
Quiet danger button at the end of the edit screen, per the kit rule that delete is not a header icon, and opens the
kit destructive `NomadDialog`.
Goldens: `trips_*` and `trip_*` in `androidApp/src/test/screenshots/` cover en and de, 1.0x and 2.0x font, light
and dark.

*Decided (owner, 2026-12-14):* the **183-day hero and row use the current country**. The glossary names the current country as the subject of the 183-day card on Today ([183-day Rule](docs/glossary.md#183-day-rule), [Home Country](docs/glossary.md#home-country)).

### RC3 screens A (FAH-720)

Today (rows 8 to 11), Country detail (29, 30) and Statistics (62 to 65) are built on the FAH-706 kit and the FAH-658 frames. Where a frame differs from the kit, the kit wins: 16 dp cards with a 1 dp line, `LoudCard` (20 dp, 18/18/16 padding, 22 dp mark, 14 sp label, 34 sp figure), 13 sp supporting text and the dashed end marker on limit bars. Deviations from the frames, all in the build:

- Statistics has no period switch (year / 12 months / Schengen): the app computes one period (the current calendar or tax year) and has no 12-month or Schengen statistics model. The header shows the period label rather than "Recorded days", and the existing warning row and monthly average line stay.
- Country detail keeps the Schengen card, visas section, lifetime line and evidence count that the frame does not draw.
- The Add stay sheet keeps the Notes field; fields are Country, Entered, Left, Still here (Left disabled with "—" while on), with Save stay then Cancel stacked.
- Today keeps the tracking-off banner and the row 11 rows (gap rows, recent stays, documents, visa prompt, detected-stay progress, backup notice, weak-days row) in kit cards.

### RC3 C: Visas, visa and document detail and editors, Profile (FAH-722)

Visas (rows 32 to 34) is built to the FAH-707 `visas` frame (variant A): one list in
categories ordered Limit, Stay permission, Residence permit/long-term visa, Passport, Other
documents; the Schengen 90/180 row is the Limit row and appears only when the Schengen rule
applies. Citizenship is derived from valid passports and ID cards (`deriveCitizenships`,
`isSchengenExempt`): an EU/EEA/CH passport or ID hides the row, an empty set keeps it with the
quiet note asking for a passport or ID card in Profile, and a non-exempt passport shows it
without a note. The collapsed Past group of FAH-701 stays at the bottom with dashed history
cards; Add visa is the inline button under the header (Primary, Secondary when the loud card
is shown) and there is no FAB. Rows carry flags and the kit card styling.

Visa detail and editor (rows 35 to 40), personal document detail and editor (rows 45 to 49)
and Profile (rows 41 and 42) are built on the existing kit plus the new shared pieces in
`ui/screens/RecordDetailKit.kt` and `ui/screens/RecordEditorKit.kt` (`DetailStatusBlock`,
`DetailFactCard`/`DetailFactRow`, `DetailAttachmentSection`, `DetailDeleteButton`,
`DetailNotFound`, `EditorSaveBar`, `EditorErrorSummary`, `FormSection`). No existing shared
kit component was changed (FAH-721 Stays runs in parallel). Profile keeps the card, "Your
record" and the documents; the Residence and tax group and both pickers are removed because
Home country and Tax-year start moved to Settings > Rules (RC3 E1); rows 43 and 44 stay
opened from Rules.

Deviations from the frames, all in the build:

- The Schengen row on Visas is informational and has no chevron: the app has no Schengen
  destination reachable from the Visas tab, so a chevron would be a dead affordance.
- Visa and document detail use the validity period (valid from/issued to expiry) for the
  status bar; the stay-permission day countdown stays on the Visas list loud card and row,
  because the detail view models do not observe the current stay.
- Detail facts keep the app's extra fields beside the frame list: Issued and Document
  number on a visa; Document number (with copy), Full name and Nationality on a personal
  document. Max stay reads "days per entry" as before.
- Country facts on visa and document detail (Country, Issuing country, Nationality) lead
  with the 40 dp `CountryBadge` flag beside the country name instead of the FAH-706 detail
  frame's map-pin icon tile, following the FAH-707 "flag or icon" rule.
- Attachments use one Secondary "Add attachment" button that opens the kind picker first,
  then the photo or document picker chosen from the kind (image kinds use the photo picker,
  PDF kinds the document picker). Rows keep the existing `EvidenceRow` (thumbnail, kind,
  timestamp, delete with confirm) instead of the frame's file-name rows, so the existing
  evidence actions stay and the shared evidence component is untouched. The kind picker
  reuses `OptionsBottomSheet`.
- Delete is a Quiet danger button at the end of the detail ("Delete visa"/"Delete
  document") opening the kit destructive `NomadDialog` with the danger mark; it is no longer
  a header icon. The header has Edit only.
- The visa editor keeps the existing fields the model has: a coverage segmented control for
  Schengen countries, document number, issued date and notes, and multi-entry as a switch
  (the model is a boolean `multiEntry`; there is no double-entry value and no per-visa
  reminder switch, reminders are global in Settings). Section labels are About this visa /
  Validity / Limits / Notes. Validation shows a summary notice and inline errors on the
  country and the two validity dates; the existing view-model checks stay as the last guard.
- The personal document editor keeps Holder (full name, nationality) and Notes, with the
  issuing country inline error and summary; dates stay optional.
- Profile's card shows the derived citizenship with flags and a neutral user icon, not a
  user name or initials, because the app has no user name; its loading state uses the kit
  loading skeleton (`KitLoadingContent`).
- No schema, migration or ADR change.

Goldens: `visas_*`, `visa_*`, `document_*` and `profile_*` in
`androidApp/src/test/screenshots/` cover the Visas list states (default, Schengen citizen
and unknown, past open, only past, expired here, empty, loading, long, many), visa detail
and editor (default, warning, danger, loading, not found, no attachments; add, edit,
errors), personal document detail and editor in the same states, and Profile (default,
empty, loading) in en and de at 1.0x and 2.0x font, light and dark.

### RC3 screens B (FAH-721)

Stays (rows 12, 13; Weak days row 31 merged into it), the Add stay / country search / option sheets (15, 16, 19), the stay detail and its dialogs (17, 20 to 28) are built on the kit. The old Weak days screen, route and view model are removed; the Today weak-days row opens Stays with the **Needs attention** filter selected, and the filter is the kit segmented control with counts ("All (24)", "Needs attention (3)"). The **All** view stays calm (confidence tag only); the **Needs attention** view shows only stays with weak days in the last 90 days and adds the weak-days line on each card.

Deviations from the frames, all in the build:

- Day dates keep the app's zero-padded day (`03 Dec 2026`) as everywhere else; the frames draw `3 Dec 2026`. Country names come from `CountryCatalog` in English in both languages.
- Stays counts are the real stay counts (the frame's sample shows 24 stays while drawing five).
- The Add stay sheet keeps the Notes field (as in RC3 A) and offers **Add photo** and **Add document** as two Secondary buttons because the system picker differs per source; the detail frame draws one generic Add attachment.
- Stay detail keeps the existing sections the generic detail frame does not draw: border events, day-by-day evidence, applicable visas and merge with neighbour. The status block reports the stay's confidence (High/Medium/Low) with the entered date and length; the facts card carries country, entered, left, days and notes. Delete is a Quiet danger button at the end of the screen (not a header icon); split is in the header overflow; the destructive confirm names the evidence and crossing removal and uses the `NomadDialog` Destructive button.
- Edit mode is the editor frame: close X (asks "Discard changes?" when the form changed; system back uses the same guard), the stay form fields (country, entered, left, still here, notes) without the generic form's section labels, and one bottom **Save stay** bar, no Cancel button.
- The evidence kind picker uses the kit option sheet (tap a row to confirm, no Cancel) rather than a radio list with Save; `OptionsBottomSheet` and `CountrySearchSheet` are the same kit sheet pattern (handle, 56 dp rows, ink check, option list scrolls when it overflows), used by the shared flows too.
- `ConfirmDangerDialog` now shows the Dive Hub danger mark; merge confirmation uses the Secondary confirm of the kit confirm dialog.

Goldens: `stays_*`, `stay_detail_*`, `stay_edit_*`, `country_search_*` and `options_sheet_*` in `androidApp/src/test/screenshots/` cover en and de, 1.0x and 2.0x font, light and dark; `stays_light.png` and `stays_dark.png` are re-recorded.

### RC3 screens E1: Settings, Rules, Reminders, pickers, App lock (FAH-724)

Settings (rows 66, 67, 68, 70, 74 to 76, 89 and 91) is built to the FAH-707 `settings`,
`rules` and `applock` frames and the FAH-658 `reminders` frame, using kit cards, icon tiles,
pill switches (52 x 32) and the kit option and numeric sheets. The Settings main page is the
grouped chevron layout: Tracking, Rules, Reminders and warnings, Data and privacy, About.
All four Rules rows open the one Rules sub-screen. Home country is chosen in Rules (with the
flag shown once chosen); the Settings main row uses the neutral Lucide `flag` tile. Rules
also carries the two Show on Today switches for the 183-day estimate and Schengen 90/180
(user preferences, format-9 backup fields, default on) and the Counting picker (simplified
or last-90-day cadence); its Limit warnings row opens Reminders. App lock moves to its own
sub-screen with the pill switch and the Lock after picker. Reminders uses the kit cards and
pill switches; tapping a warning lead still opens the NumericSelector sheet.

Deviations from the frames, all in the build:

- The Settings main screen keeps the existing Troubleshoot group (Detailed logging, Share
  diagnostic logs) below Data and privacy until rows 83 and 84 are placed by FAH-727; the
  Tracking row opens Tracking health, where the old tracking toggle and battery setup rows
  moved in behaviour. The About group carries Language (opens Android's per-app language
  screen) and NomadTrack (opens the existing About and legal screen; the row 84 frame build
  stays in FAH-727).
- The App lock sub-screen has the device/system-authentication model of the app: the switch
  asks the system BiometricPrompt (biometrics or device PIN) and there is no separate "Use
  biometrics" switch or "Change PIN" row, because the app has no own PIN and does not choose
  the device credential.
- Delete all data stays the last row of Data and privacy in its danger tone and still opens
  the plain destructive confirm; the hold sheet is row 93 in FAH-725.
- The Backup and export row opens an interim sub-screen that moves the existing backup,
  export, restore and check controls (so the row is not dead); the `backup` frame build,
  last-check line and check-warn state are row 90 in FAH-725. PDF language and the re-lock
  timeout use the kit OptionsSheet; CSV, PDF and ZIP exports first show the kit
  `SystemPickerHandoff` screen (the frame's default and cancelled states) before Android's
  create-document picker.
- Dates keep the app's zero-padded day (`03 Dec`) as everywhere else; the frames draw `3 Dec`.
- At large font (1.5x and above) the trailing value of a Settings row (Rules: Home
  country, Tax-year start, Counting; App lock: Lock after) moves below the title instead of
  staying beside it, so neither the title nor the value is squeezed at 2.0x. In the
  NumericSelector sheet the "Was … Reset · Default …" line wraps onto a second line at large
  font instead of pushing controls past the sheet edge.
- The German document-reminders summary says "Aufenthaltstitel" (the app's term, as on the
  Reminders screen) where the frame's shortened wording is "Titel".
  No schema, migration or ADR change.

Goldens: `settings_*`, `rules_*`, `applock_*`, `reminders_*`, `numeric_selector_*`,
`relock_picker_*`, `pdf_language_*` and `handoff_*` in `androidApp/src/test/screenshots/`
cover en and de at 1.0x and 2.0x font, light and dark.

## Decisions

Status **fixed** (only the owner reopens, through an ADR where one exists), **reopened** (to be decided, with a proposal and a mockup), **open** (nothing is decided; compare options in mockups). Statuses from the owner's answers on Paperclip issue FAH-644 (plan, section D2) and the owner's direction on FAH-658 of 2026-12-13. Only ADRs are owner-only.

| Decision | Status | Where it lives | Next |
|---|---|---|---|
| Status colours and limit thresholds | **fixed** (starting point) | Owner, 2026-12-14: limit rule (warning 20 % left with a floor, danger 5 % left with a floor, or over), danger beats warning, earliest consequence wins. Colours aligned with Dive Hub round 3 (owner preference); contrast in Status levels | Thresholds and loud-element selection implemented in `sharedLogic` (FAH-661); colour tokens in code (`be04d37`, `61f7537`) |
| Document types and thresholds | **fixed** (owner-confirmed 2026-12-14) | Owner, 2026-12-14: passport 180 / 90; residence permit and long-term visa 90 / 45 (my proposal, approved); stay permission relative to its length with floors. Type derived from `PersonalDocumentType`, `VisaType` and `maxStayDays`, no migration; an override column waits for a real misclassification; see Document thresholds by type | Type derivation and thresholds implemented in `sharedLogic` (FAH-661) |
| Expired documents | **fixed** (owner 2026-12-16) | Owner, 2026-12-16: an expired item is **needs attention** only when no newer currently valid item exists for the same country/area and derived kind and the user is in, or has a planned trip not yet ended in, that country; a Schengen-scope visa covers all Schengen countries and a passport or ID card needs attention anywhere. Otherwise it is **quiet history**: not red, not on Today, no expiry reminder, shown only in the collapsed Past group on Visas with its expiry date and reason. "Newer" is the group's latest-expiring item with a strictly later expiry date that has started (a Visa's `validFrom` reached; personal documents have no start date); an item that is currently valid supersedes the expired one, and in a chain the latest-expiring item, even if itself expired, replaces the older ones and is the only one that can need attention. Equal dates are neither newer; an item that starts in the future does not supersede yet. The expiry date itself stays Danger; quiet starts the next day. See [glossary](docs/glossary.md#expired-documents) | Implemented in FAH-701: `ExpiredDocuments.kt`, Visas Past group, Today documents row and expiry scanners; no schema or ADR change |
| Warn me and Remind me | **fixed**, in code (FAH-667, FAH-669, FAH-672) | Owner, 2026-12-14: two settings. Warn me sets the level (a lead per kind). Remind me is an on/off switch per kind; existing document steps stay 180 / 90 / 30 / 0; visa steps follow the warning point, danger point, 7 days and the day; steps not editable for now; lock-screen visibility private; see Warn and remind. Implemented in FAH-667: grouped Settings cards, `RemindersAndWarningsScreen`, warning leads in user preferences wired into status levels, reminder switches gate the existing document, visa and trip scanners (no limits switch at that time). Aligned in FAH-669: visa expiry steps per document kind, stored-marker reset on warning lead change, legacy marker mapping, private lock-screen notifications. Limits switch added in FAH-672 | none |
| Reminders for limits | **fixed** (decided, default off) | Owner, 2026-12-14: wanted; new work with its own scanner, dedupe store and channel. Implemented in FAH-672: step logic from status levels, `ScanForLimitRemindersUseCase`, SharedPreferences dedupe store, `limit_reminders` channel with private lock-screen visibility, en/de strings using Overstay / Limit reached, settings row off by default, tests and goldens | none |
| Numeric selector | **fixed** (variant A, the ruler) | Owner, 2026-12-14: the ruler with plus/minus, typing, keyboard and screen-reader input, mouse drag and wheel, haptic tick; up to 10 values plus/minus only, 11 to 30 plus quick picks, above that the ruler; B's edge rate control kept as a note; device pass on Pixel 7 Pro (FAH-674) kept every constant and found the system-gesture collision now excluded on the ruler | Numeric selector component implemented (FAH-664) |
| Today hero | **fixed** (variant 1) | Owner, 2026-12-14: hero by rule (the most pressing limit that applies where the user is now, by the loud-element rule) plus compact rows; carousel and Schengen-only hero rejected | Compose redesign of Today |
| Restore flow | **fixed** (FAH-690 mockup, built in FAH-702) | Owner, 2026-12-15: one restore process for onboarding and Settings; one view model and one set of screens built to the mockup, per-file settings notice, revised failure screen with collapsed copyable technical details, non-empty database warning, no permission request; see Restore flow | Built in FAH-702 (`RestoreViewModel`, `RestoreRoute`, `RestoreScreen`) |
| Permission moments | **implemented** (FAH-703) | Owner rule 2026-12-15: only when needed. First-stay current location is explicit; guided tracking setup asks foreground then background with rationale and starts tracking; battery optional only while tracking on; notifications at first reminder/tracking setup; restore never auto-starts tracking; boot receiver only while tracking on; see Permission moments and [docs/agents/permissions.md](docs/agents/permissions.md) | Built in FAH-703 with `OnboardingBaselineScreen`, `TrackingSetupScreen`, en/de strings and `permission_*` goldens |
| 183-day hero subject | **fixed** | Owner, 2026-12-14: the current country; see [183-day Rule](docs/glossary.md#183-day-rule) | none |
| Terms Overstay, Limit reached, Breach | **fixed** | Owner, 2026-12-14; see Status levels, Terms and [glossary](docs/glossary.md#overstay) | none |
| Level of a tax-type limit (183-day) | **fixed** | Owner, 2026-12-14: capped at Warning; Danger only for Overstay and expired documents | Capped at Warning in `sharedLogic` (FAH-661) |
| Stats as a navigation tab | **fixed** (rejected) | Owner, 2026-12-14: three tabs (Today, Trips, Visas); Statistics is reached from Profile; the days-per-country summary stays on Today. Mockup round 1 variant N1 rejected | none |
| Colour palette | **fixed**, in code (`be04d37`, `61f7537`) | Owner, 2026-12-14: the Dive Hub-aligned palette is the only palette (values and contrast in Status levels, colours and thresholds). Neutrals and ink aligned with Dive Hub; light muted text `#5A6873`, one step darker than Dive Hub's `#5D6B76` (4.5:1 on badge and track); accent kept (`#3550D6` / `#8FA8FF`) | none |
| Typeface and type scale | **open** | Incumbent: system Roboto, tabular numerals | Compare in mockups; tabular numerals for figures stay a requirement |
| Components, shapes and screens | **open** | Incumbent: `ui/components/`. Mocked and approved: Today, Statistics, country detail, Visas, Trips, Settings and the Reminders screen. Components beyond these are open | Per screen brief |
| NomadTrack neutrals, ink, muted text and accent aligned with Dive Hub | **fixed**, in code (`61f7537`) | Owner, 2026-12-14: aligned with Dive Hub; light muted text is `#5A6873`, one step darker than Dive Hub's `#5D6B76`, to pass 4.5:1 on badge and track; accent stays NomadTrack's (`#3550D6` / `#8FA8FF`), because Dive Hub's light accent `#1F78B4` fails 4.5:1 as text on the page | none |
| Navigation structure | **fixed** | Owner, 2026-12-14: Today, Trips, Visas fixed at the bottom edge, nothing overlaid (Rule 6); Profile and Settings behind the avatar; Statistics from Profile | none |
| Settings layout | **fixed**, in code (FAH-667) | Owner, 2026-12-14: grouped cards (Rule 9) as in the round 1 mockup | Built in FAH-667 (`SettingsGroup`, `SettingsScreen`, `RemindersAndWarningsScreen`) |
| Bottom bar | **fixed** (solid) | Owner, 2026-12-14: solid, fixed at the bottom edge, overlays nothing (Rule 6). Frosted is rejected. In code (`be04d37`): replaces the incumbent Haze bar in `NomadTrackApp.kt` | none |
| Schengen forecast on the chart | **fixed** (decided, to be built) | Owner, 2026-12-14. Estimate labelled "Estimate · if you keep staying", rolling 180-day window calculation (Direction, round 2), shown after 14 recorded days, never outside the area. Spec: [docs/spec/schengen-forecast.md](docs/spec/schengen-forecast.md) | Build (FAH-671) |
| Country badge | **fixed** | Owner, 2026-12-14: real flags (circle-flags, MIT), round, no code caption, minimum 40 dp, neutral code badge below that, name or code always as text. Rules 3 and 8 above. Legal read of national-flag use rules before release; attribution on the licences screen | Built in FAH-665 (`ui/components/CountryBadge.kt`); legal read owner card open on FAH-665 before release |
| Kotlin Multiplatform with native UI per platform | **fixed** | [ADR 0005](docs/decisions/0005-kotlin-multiplatform-with-native-ui.md) | none |
| Local-first, no server: no screen implies an account or a cloud | **fixed** | [ADR 0008](docs/decisions/0008-local-first-no-server.md) | none |
| Day attribution in the timezone of record | **fixed** | [ADR 0012](docs/decisions/0012-day-attribution-timezone-of-record.md) | none |
| Overlapping planned trips | **fixed** (owner, 2026-12-15) | Owner: overlaps are allowed with a warning and marked in the Trips list, not only in the editor; a calendar day inside two trips counts once, for the trip that starts later (same start: later-saved). See Trips and trip editor | Implemented in FAH-723, `TripOverlap` in `SimulateTrips.kt`; no schema or ADR change |
| Planned trips never enter the recorded history; planned and recorded stay visibly apart | **fixed** | [ADR 0015](docs/decisions/0015-planned-trips-behind-the-wall.md) | none |
| No dynamic colour (Material You) | **fixed** | Owner, 2026-12-14. No ADR; this file is the record (`NomadTrackTheme.kt` already does not offer it) | none |
| Icon set | **fixed**, in code (FAH-711) | Owner, 2026-12-15: one set, Lucide 1.92.0 (ISC; Feather-derived icons MIT), no mix with Material or hand-drawn icons; the near substitutes and the 11 different shapes in [docs/design/icons.md](docs/design/icons.md) are accepted. Status marks (circle-check, triangle, octagon) stay the Dive Hub shapes. Stroke **2** (owner decision 2026-12-18, FAH-717); one constant (`NomadIcons.StrokeWidth`). Notices in About and `THIRD_PARTY_NOTICES.md` | Built in FAH-711 (`ui/components/NomadIcons.kt`, `NomadIcon.kt`, `IconTile.kt`); Material icons removed |
