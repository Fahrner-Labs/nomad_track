---
title: Component kit (names and rules)
summary: The foundation components of the redesign, named as they are called in code, with one line each and the rules every screen follows.
status: proposed
date: 2026-12-15
---

# Component kit

Drawn in `docs/design/FAH-706/mockup.html` (kit mockup, FAH-706), documented with anatomy, tokens, states and do/don't in
[styleguide.html](styleguide.html#kit). The palette and the rules of [DESIGN.md](../../DESIGN.md) stay; this is the kit
for the parts no earlier mockup covers. **Status: proposed until the owner approves the kit.** RC2 builds the
foundation (button, header, navigation, icons, FAB removal); RC3 builds the screens on the kit.

## Names for code

| Component | One line |
|---|---|
| `NomadIcons` | The one icon set: Lucide vectors generated from lucide-static, one `ImageVector` per name in [icons.md](icons.md), plus the three status marks. No `Icons.*` from `material-icons-extended`. |
| `NomadIcon` | Draws a `NomadIcons` vector at 16, 20, 24 or 26 dp in a given token colour; decorative by default (`contentDescription = null`). |
| `IconTile` | 36 dp square, radius 10 dp, track colour, 20 dp icon; optional status tint. Leads a row. |
| `StatusMark` | The Dive Hub circle-check, triangle and octagon at 16, 20 or 26 dp; always next to level text. |
| `NomadButton` | The only button: style `Primary`, `Secondary`, `Quiet`, `Destructive`; size `Regular` (48 dp, 14 sp, padding 10/16) or `Compact` (36 dp face in a 48 dp touch target, 13 sp, padding 6/14); optional leading icon slot (18 dp Regular, 16 dp Compact; an 8/6 dp gap); `loading`, `enabled`, `danger` (low-emphasis Quiet/Secondary) and `block`; 12 dp rectangle from `MaterialTheme.shapes.button` (owner decision 2026-12-15 against the full pill, FAH-707: one shape family with fields, segmented control and cards; applies to all styles, Compact and `HoldToConfirmButton`). Raw M3 `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton` are banned in screens and guarded by `NomadButtonTest`. |
| `NomadIconButton` | A 48 dp icon-only action for headers; needs a content description. |
| `ScreenHeader` | One header, pinned with an opaque `page` background including the status-bar inset: `TopLevel` (title, avatar on one row, optional subtitle) or `Pushed` (back or close, title, optional subtitle, up to two actions, overflow at large font). Content starts below it and scrolls underneath it; a 1 dp `outline` divider appears only once content has scrolled under it. Replaces every `LargeTopAppBar` and `TopAppBar`. |
| `ScreenScaffold` | The kit screen scaffold for `ScreenHeader`: reserves the header slot (including its status-bar inset), lets the content scroll under the opaque header starting below it, and tells the header when to show its divider. Raw M3 `Scaffold` around a `ScreenHeader` is banned and guarded by `ScreenKitCheck`. |
| `NomadNavigationBar` | Three destinations, solid, no indicator pill, outline icons, optional status badge. |
| `DetailScreen` | Scaffold for stay, visa and document detail: `ScreenHeader.Pushed` with an Edit action, a scrolling column of `StatusBlock`, `FactRow` card, `AttachmentSection`, the Delete button last. |
| `StatusBlock` | The level line (mark, text), a bar and one supporting sentence; calm by default, the loud fill only when it is the screen's loud element. |
| `FactRow` | `IconTile`, small muted label, value; used inside one card per group. |
| `AttachmentSection` | Section label, attachment rows or an inline empty state, one Secondary "Add attachment" button that opens the kind picker. |
| `EditorScreen` | Scaffold for editors: `ScreenHeader.Pushed(close)`, a form column, a bottom action bar with the one Save button. |
| `FormSection` | A section label (`SectionLabel`) and its fields. |
| `NomadTextField`, `NomadPickerField`, `NomadDateField`, `NomadSwitchRow`, `NomadSegmentedField` | The five field kinds: label above, 52 dp control, one border style, inline error with mark and text. |
| `FormSheet` | Modal bottom sheet for a short form (Add stay, What-If trip): handle, title, fields, Save then Cancel stacked. |
| `OptionsSheet` | Single-choice sheet (visa type, PDF language, re-lock): 56 dp rows, check on the selected row. Replaces `OptionsBottomSheet`. |
| `CountrySearchSheet` | Search field plus country rows (flag badge or code badge, name, check) and a no-match state. Keeps its name; restyled. |
| `NomadDialog` | Confirm and destructive dialogs: title, body, optional status mark, buttons (stacked when the font is large or labels are long). Replaces `ConfirmDangerDialog` and raw `AlertDialog`. |
| `HoldToConfirmButton` | The one hold-to-confirm control, for the two irreversible data-wide actions only (restore that replaces local data, Delete all data). Danger outline at rest; a solid danger fill grows left to right over 2 s while pressed; release early resets it and cancels. Inside a bottom sheet (`HoldToConfirmSheet`), never a dialog. Needs a screen-reader action and a reduced-motion form, see Dialogs. 48 dp tall (kit Regular), 14 sp semibold label, 12 dp radius; the label wraps and the button grows at large font. No tick marks or thirds on the bar: the fill alone shows progress. |
| `ListItemCard` | A self-contained tappable card for one stay, visa, trip or past document: surface, 1 px line, radius 16, padding 12 / 16, badge or tile, two or three lines, chevron. Its row has **no 56 dp minimum** (the card carries the height); a grouped card of `FactRow`s keeps the 56 dp row. |
| `LoudCard` | The one loud element of a screen (see StatusBlock for the calm form): radius 20, padding 18 / 18 / 16, level mark 22 dp with a 14 sp semibold label, figure 34 sp semibold with letter-spacing -0.4 and a 16 sp unit, supporting line 14 sp in `supportingOnLoudFill`, an 8 dp bar. Fill `warningLoudFill` or `dangerLoudFill`. |
| `StatusTag` | A small label that names one state (Planned, Past, Overlap, Confidence): 11 sp medium, letter-spacing .4, radius 8, padding 2 / 8. Neutral (`badge`, muted text) by default; level tints only for a level. Overlap is neutral with a 12 dp layers icon and means only overlap. Not tappable, so no border. |
| `PastCard` | The calm card for an expired or superseded document: same shape as `ListItemCard`, no fill, 1 px **dashed** line, no icon, no level colour. |
| `CompareTable` | The count table of a hold sheet: radius 12, 1 px line, padding 6 / 14, page-colour fill, 12 sp muted header, tabular figures right-aligned, the "after" column in the danger colour. |
| `SheetHandle` | The drag handle of a modal bottom sheet: 32 x 4 dp, radius 2, outline colour, centred, 4 dp above and 6 dp below. Every `FormSheet`, `OptionsSheet` and hold sheet carries it. |
| `NomadDatePickerDialog` | The date picker with German labels from string resources (`Cancel`/`Done`); wraps the M3 picker. Replaces `AppDatePickerDialog`'s copy. |
| `SystemPickerHandoff` | Screen that explains an Android file picker (backup, export), shows the chosen file, and handles "no file chosen". |
| `EmptyState` | Icon tile, one sentence, one primary button; inline variant left-aligned with a Secondary button. |
| `SkeletonBlock`, `LoadingProgress` | Skeleton blocks for known structure; progress bar with text for a long job. |
| `ErrorState` | Danger mark, what failed, what is safe, one retry button, folded technical details; inline variant is a danger notice with a Compact retry. |

## Rules the kit sets

**Buttons**
- At most **one loud (Primary or filled Destructive) button per screen.** A screen whose loud element is a warning or
  danger card makes its action Secondary.
- Buttons sit **inline in the content flow, never floating.** The two FABs (Visas, Stays) are removed.
  Recommended: an inline Primary button directly under the header block, above the list, so it is visible without
  scrolling. The alternative drawn on the sheet (after the last row, as in the first mockup) is pushed off screen by a
  long list. A pushed list screen (Stays) gets a quiet labelled text action ("Add stay") in the header, and a Primary
  button only in its empty state.
  **Placement rule for "add" (FAH-707):** top-level lists (Visas, Trips): one full-width button directly under the header
  block, above the list, Primary, or Secondary when the screen shows a loud card; nothing next to the avatar. Pushed list
  (Stays): quiet labelled header action. Empty state: its own Primary button, and the inline one is not shown.
- Save is the one Primary button of an editor, in a bottom action bar. Cancel is not a button: the close X in the header
  asks "Discard changes?" when the form changed. A sheet shows Save, then a Quiet Cancel below it.
- Delete is **not** a header icon. It is a Quiet button with danger tone at the end of the detail screen
  ("Delete visa"), and always opens a `NomadDialog` with the filled Destructive button. The header carries Edit, and the
  overflow menu carries rare non-destructive actions (Split stay).
- Disabled and loading use palette tokens, not alpha blends; a loading button keeps its label and shows a spinner.

**Headers:** title wraps, never truncates, German compounds hyphenate; at font scale 1.5 and above the second action
moves into the overflow menu. Back is `chevron-left` (as drawn in the first mockup, FAH-658), not an arrow with a shaft; an editor shows `x`.
The header is pinned with an opaque `page` background that includes the status-bar inset; content starts below the
header at rest and scrolls underneath it, and a 1 dp `outline` divider shows only once content has scrolled under it.
Screens use `ScreenScaffold` with `ScreenHeader`; they do not hand-roll header padding or background.

**Navigation:** three destinations, selected by ink colour and label weight (never the accent), a badge in the
level colour for the number of items that need attention (warning amber, danger red).

**Fields:** one look for all five kinds (outlined 52 dp control, 12 dp radius), a border is fine because every field is a
tap target (Rule 5). An error is red text with the danger mark under the field, and the field border turns red; a
summary notice on top counts the errors.

**Field decision (owner, 2026-12-15): keep the outlined field.** "The border helps tell inputs apart." No tonal variant and no bottom-line variant.
The tonal borderless field (fill `surfaceContainerHigh` = `badge`, no outline) was drawn and measured against the outlined one
(record: `docs/design/FAH-707/field-compare.html`); WCAG 1.4.11 asks 3:1 for the control boundary:

| Field edge against what surrounds it | Dark, page | Dark, card | Light, page | Light, card |
|---|---|---|---|---|
| Outlined (kit): `outline` colour | 7.41:1 | 6.60:1 | 5.20:1 | 5.73:1 |
| Tonal fill (not adopted) | 1.36:1 | 1.21:1 | 1.12:1 | 1.24:1 |

Rule 5 ("borders and pills only for things you tap") is met by both, since a field is tappable; the tonal field failed on contrast, not on the rule.
A row that shows a value and opens a screen (Tax-year start) stays a row, not a field.

**Dialogs:** a destructive dialog names what is removed and that it cannot be undone. A "type to confirm" variant is
**not** part of the kit: the app has none today ("Delete all data" is a plain destructive confirm).

**Hold to confirm (`HoldToConfirmButton`), from FAH-707 (frames for both uses: `restore` and `delete-all` in `docs/design/FAH-707/mockup.html`):** only for the two irreversible, data-wide actions:
*Restore from a backup* (replaces all data on the phone) and *Delete all data*. Every other destructive action keeps the
`NomadDialog` confirm: delete visa, document, stay, trip, crossing and attachment each remove one item, and a stay,
trip or visa can be entered again; a hold on every delete would become a habit and lose its meaning.
- **Time:** 2 s, linear fill (owner decision 2026-12-15, after trying 2, 3 and 4 s on the interactive mockup). Under about 1 s an accidental press still completes. A constant, adjustable per action.
- **Release before 2 s:** fill resets at once, nothing happens, the line under the button says so.
- **Screen reader and switch access:** a hold cannot be performed there. The button carries a custom accessibility
  action "Replace all data" (German "Alle Daten ersetzen"), which opens a `NomadDialog` with the filled Destructive
  button and Cancel. The action is always present; the dialog is its extra confirm. The button's role is "button" and its
  label states what it does, including "hold".
- **Reduced motion:** no smooth fill; the fill steps once a second and the label counts "Keep holding · 1 of 2 s" (the counted label exists only in this variant).
- **Haptics:** a light tick at each second, a strong confirm on completion, a short reject if released early.
- **Large font:** the label wraps to two lines, the button grows, the fill stays a fraction of the width.
- **Sheet content:** what is replaced, as counts on the phone now against in the backup. What does not come back belongs to
  the restore result, not here.

**Segmented control with counts (FAH-707):** a label may carry a count in the same weight, "All (24)", "Needs attention (3)". At 2x font the options stack vertically.

**Labelled header action (FAH-707):** a pushed list screen (Stays) shows its add action as a **quiet text action with a label** ("Add stay"), 14 sp semibold in the accent colour, 12 dp radius, 48 dp target, to the right of the title. At large font it wraps to its own right-aligned line. It replaces the earlier "quiet Add icon action"; an unlabelled icon is not used for add.

**Flag or icon (FAH-707):** a **flag says which country** (information: a row or field that names or has chosen a country, at 40 dp or more per the `CountryBadge` rule); an **icon says you can act or choose here** (affordance: the 36 dp `IconTile`). So the Home country row in Settings (a pointer to the Rules screen) uses the Lucide `flag` icon in its tile, and the Rules screen shows the Portugal flag.

**Tokens added (proposal, not in `Color.kt` yet):** `onDanger` (text on the Destructive fill; dark `#2B0A10`, light
`#FFFFFF`) and `onWarning` (text on the warning badge; dark `#1F1500`, light `#FFFFFF`). The loud fills and the supporting
text colour are existing tokens (`warningLoudFill`, `dangerLoudFill`, `supportingOnLoudFill`). The mockup's scrim is the
platform's.

**Build difference (FAH-712):** until `onDanger` is added to `Color.kt`, `NomadButton` uses the existing `onAccent`
token for the Destructive label (dark `#0B1226`, light `#FFFFFF`); the kit mockup's proposed `onDanger` is dark
`#2B0A10`. Light is identical; dark destructive labels are slightly cooler. Secondary borders use the existing
`outline`/`muted` token. The leading icon is a slot until foundation A (`NomadIcon`) is merged.
