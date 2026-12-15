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
| `NomadButton` | The only button: style `Primary`, `Secondary`, `Quiet`, `Destructive`; size `Regular` (48 dp) or `Compact` (36 dp face in a 48 dp touch target); optional leading icon; `loading` and `enabled` state; 12 dp rectangle (owner decision 2026-12-15 against the full pill, FAH-707: one shape family with fields, segmented control and cards; applies to all styles, Compact and `HoldToConfirmButton`). Raw M3 `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton` are banned in screens. |
| `NomadIconButton` | A 48 dp icon-only action for headers; needs a content description. |
| `ScreenHeader` | One header: `TopLevel` (title, avatar on one row, optional subtitle) or `Pushed` (back or close, title, optional subtitle, up to two actions, overflow at large font). Replaces every `LargeTopAppBar` and `TopAppBar`. |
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
| `HoldToConfirmButton` | The one hold-to-confirm control, for the two irreversible data-wide actions only (restore that replaces local data, Delete all data). Danger outline at rest; a solid danger fill grows left to right over 3 s while pressed; release early resets it and cancels. Inside a bottom sheet (`HoldToConfirmSheet`), never a dialog. Needs a screen-reader action and a reduced-motion form, see Dialogs. 48 dp tall (kit Regular), 14 sp semibold label, 12 dp radius; the label wraps and the button grows at large font. No tick marks or thirds on the bar: the fill alone shows progress. |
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

**Navigation:** three destinations, selected by ink colour and label weight (never the accent), a badge in the
level colour for the number of items that need attention (warning amber, danger red).

**Fields:** one look for all five kinds (outlined 52 dp control, 12 dp radius), a border is fine because every field is a
tap target (Rule 5). An error is red text with the danger mark under the field, and the field border turns red; a
summary notice on top counts the errors.

**Dialogs:** a destructive dialog names what is removed and that it cannot be undone. A "type to confirm" variant is
**not** part of the kit: the app has none today ("Delete all data" is a plain destructive confirm).

**Hold to confirm (`HoldToConfirmButton`), proposal from FAH-707:** only for the two irreversible, data-wide actions:
*Restore from a backup* (replaces all data on the phone) and *Delete all data*. Every other destructive action keeps the
`NomadDialog` confirm: delete visa, document, stay, trip, crossing and attachment each remove one item, and a stay,
trip or visa can be entered again; a hold on every delete would become a habit and lose its meaning.
- **Time:** 3 s, linear fill. Under about 1 s an accidental press still completes; over about 4 s it feels broken and people
  give up. 3 s is a judged value to test on a device, not a measured one.
- **Release before 3 s:** fill resets at once, nothing happens, the line under the button says so.
- **Screen reader and switch access:** a hold cannot be performed there. The button carries a custom accessibility
  action "Replace all data" (German "Alle Daten ersetzen"), which opens a `NomadDialog` with the filled Destructive
  button and Cancel. The action is always present; the dialog is its extra confirm. The button's role is "button" and its
  label states what it does, including "hold".
- **Reduced motion:** no smooth fill; the fill steps once a second and the label counts "Keep holding · 2 of 3 s" (the counted label exists only in this variant).
- **Haptics:** a light tick at each second, a strong confirm on completion, a short reject if released early.
- **Large font:** the label wraps to two lines, the button grows, the fill stays a fraction of the width.
- **Sheet content:** what is replaced, as counts on the phone now against in the backup. What does not come back belongs to
  the restore result, not here.

**Tokens added (proposal, not in `Color.kt` yet):** `onDanger` (text on the Destructive fill; dark `#2B0A10`, light
`#FFFFFF`) and `onWarning` (text on the warning badge; dark `#1F1500`, light `#FFFFFF`). The loud fills and the supporting
text colour are existing tokens (`warningLoudFill`, `dangerLoudFill`, `supportingOnLoudFill`). The mockup's scrim is the
platform's.
