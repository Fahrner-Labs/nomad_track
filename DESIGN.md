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

Cool slate neutrals with an indigo accent. All values are hex in `Color.kt`; light and dark are separate hand-tuned schemes (not derived), and **dynamic colour is deliberately not offered**.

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
- Don't offer dynamic colour.

## Direction

**Proposed by the Design Consultant, 2026-12-13. The owner decides.** Nothing here is in the code yet; it names where the existing Quiet Ledger system should lean.

**Reference apps** (references are text; screens are not an input to `document`):

| App | Take | Leave |
|---|---|---|
| Wise | Plain-language money statements: one big exact figure, quiet supporting rows, no decoration around numbers | Marketing-style green and promotional cards |
| Apple Health (Summary) | Cards that each answer one question, with a tinted status and a trend, and a long-term view one tap away | Per-metric colour coding (our colour is semantic, not categorical) |
| Things 3 | Restraint: generous spacing, few controls, motion only where it explains a change | Its playful illustration |

**Three adjectives:** exact, calm, official.

**Signature move:** the **limit figure**. Every limit the app computes (183-day, Schengen 90/180, a visa end) is shown the same way: a large tabular "used / allowed" figure, a thin track, and a confidence chip, tinted by the status rule. Once the user has learned one, they can read all of them. Spend the boldness there and nowhere else.

## Decisions

Status **fixed** (do not reopen without the owner), **reopened** (to be decided), **open** (not yet looked at). Statuses are from the owner's answer on Paperclip issue FAH-644 (plan, section D2) and approved on FAH-658.

| Decision | Status | Where it lives | Next |
|---|---|---|---|
| Status-colour semantics and thresholds (what amber and red mean, at what ratio they switch, what happens for non-ratio cases such as expiring documents) | **reopened** | Here: a new decision in DESIGN.md, not an ADR change. Current behaviour: One Meaning Rule above; `StatCard.kt` 0.8 / 0.95; `BannerSeverity` | A design ticket proposes thresholds and the non-colour signal per level |
| Promote Stats in the navigation (today: Today, Trips, Visas in the bar; Stats from Profile) | **reopened** | Owner decision; the bar has 3 of the at most 5 destinations the universal rule allows | Usage data first: how often Statistiken is opened from Profile |
| Kotlin Multiplatform with native UI per platform: Android Compose now, SwiftUI later | **fixed** | [ADR 0005](docs/decisions/0005-kotlin-multiplatform-with-native-ui.md) | none |
| Local-first, no server: no screen implies an account or a cloud | **fixed** | [ADR 0008](docs/decisions/0008-local-first-no-server.md) | none |
| Day attribution in the timezone of record: dates and counts follow the Stay's zone | **fixed** | [ADR 0012](docs/decisions/0012-day-attribution-timezone-of-record.md) | none |
| Planned trips never enter the recorded history: planned and recorded stay visibly apart | **fixed** | [ADR 0015](docs/decisions/0015-planned-trips-behind-the-wall.md) | none |
| No dynamic colour (Material You) | **fixed** | Colors above; `NomadTrackTheme.kt`; codebase review §6.6.1 closed as rejected | none |
| Frosted bottom navigation bar, content layers never glass | **fixed** | Elevation & Depth above; `NomadTrackApp.kt` | none |
