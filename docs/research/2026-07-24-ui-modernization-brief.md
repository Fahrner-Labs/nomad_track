# NomadTracker — Visual Modernization Brief

> **STATUS (2026-07-24): fully implemented.** All 8 batches shipped and
> device-verified — commits caf2e8d, b578f25, 753aea1 (palette/sweep/type),
> 7df4cf0, bc3503b (emoji sweeps; flags-only remain), 4f9e3f9 (splash),
> 1805eef (frosted nav via Haze 1.6.2; top bars documented as skipped —
> Scaffold lays content below them, nothing to blur), ec2f3f5 (themed map
> ramp, Settings LargeTopAppBar, 32dp flag slots).

*Produced 2026-07-24 by a UI-design review pass (screenshots of the live app + theme/component source + audit §6.5/§6.6). Owner's brief: the app "feels patchwork and childish, especially with all those colorful emojis all over the place" — target a clean, modern look, possibly with frost/glass effects.*

The core diagnosis from the screenshots: **the app has no neutral state.** Dark red `errorContainer` washes cover entire lists (every LOW-confidence stay), warnings are red, chips are red, the Schengen card is mauve-pink (the undefined-`tertiaryContainer` fallback), and the hero/stat blocks are saturated indigo slabs. Emoji (📦🏠📅⚠️) supply the only iconography. Nothing is quiet, so nothing is emphasized. The fix is less about adding style and more about **removing color until only meaning remains** — exactly the "serious travel-document" register the export PDF already aspires to.

---

## 1. Design direction

### Option A — "Quiet Ledger" (recommended)

A near-monochrome slate surface system, one indigo accent doing all interactive duty, teal reserved for "verified/good", **amber introduced as the warning channel**, red reserved exclusively for critical/destructive. Flat tonal elevation, hairline dividers, tabular numerals. This is the fintech-statement register: the screen should look like something you could print and hand to a bank.

**Dark scheme (primary target)** — replaces `Color.kt`:

| Role | Hex | Role | Hex |
|---|---|---|---|
| primary | `#A9B4FF` | onPrimary | `#16227A` |
| primaryContainer | `#333FA6` | onPrimaryContainer | `#DFE1FF` |
| secondary | `#5BD6C5` | onSecondary | `#00382F` |
| secondaryContainer | `#0E5A4E` | onSecondaryContainer | `#B8F2E6` |
| **tertiary (warning)** | `#F0C05A` | onTertiary | `#402D00` |
| **tertiaryContainer** | `#5D4200` | onTertiaryContainer | `#FFDF9F` |
| error | `#FFB4AB` | onError | `#690005` |
| errorContainer | `#93000A` | onErrorContainer | `#FFDAD6` |
| background / surface | `#0F1218` | onSurface | `#E3E5EC` |
| surfaceContainerLowest | `#0A0D12` | surfaceContainerLow | `#171B23` |
| surfaceContainer | `#1B202A` | surfaceContainerHigh | `#252B37` |
| surfaceContainerHighest | `#303644` | surfaceBright | `#353A46` |
| surfaceVariant | `#3E4350` | onSurfaceVariant | `#A8AEBE` |
| outline | `#8E93A3` | outlineVariant | `#333947` |
| inverseSurface `#E3E5EC` · inverseOnSurface `#2C303A` · inversePrimary `#4653C7` · scrim `#000000` | | | |

**Light scheme:**

| Role | Hex | Role | Hex |
|---|---|---|---|
| primary | `#4653C7` | onPrimary | `#FFFFFF` |
| primaryContainer | `#E0E2FF` | onPrimaryContainer | `#000F5C` |
| secondary | `#00695B` | secondaryContainer | `#9FF2E2` |
| onSecondary | `#FFFFFF` | onSecondaryContainer | `#00201B` |
| tertiary | `#7C5800` | tertiaryContainer | `#FFDF9F` |
| onTertiary | `#FFFFFF` | onTertiaryContainer | `#271900` |
| error | `#BA1A1A` | errorContainer | `#FFDAD6` |
| onError | `#FFFFFF` | onErrorContainer | `#410002` |
| background / surface | `#F9F9FC` | onSurface | `#1A1C22` |
| surfaceContainerLowest | `#FFFFFF` | surfaceContainerLow | `#F3F3F8` |
| surfaceContainer | `#EDEEF4` | surfaceContainerHigh | `#E7E8EF` |
| surfaceContainerHighest | `#E1E3EA` | surfaceDim | `#D9DAE2` |
| surfaceVariant | `#E2E1EC` | onSurfaceVariant | `#454753` |
| outline | `#767986` | outlineVariant | `#C6C6D2` |

**Semantic contract (document this in `Color.kt` as a comment):** primary = interactive/identity · secondary = verified/healthy · tertiary = warning/attention (amber) · error = critical/destructive only. This one rule fixes the pink Schengen card, the red list-wash, and the "everything screams" Overview simultaneously — `StatCard`'s existing tertiary-at-0.8/error-at-0.95 thresholds become *correct* the moment tertiary is amber.

**Typography** (`Type.kt`): keep system Roboto (no bundled font — it stays KMP-trivial and reads fintech-neutral). Changes:
- Add `fontFeatureSettings = "tnum"` to `displayLarge/Medium/Small` and `headlineLarge/Medium/Small` — tabular numerals so "106 / 183", "81 / 90" and day counts align like a statement. This is the single highest-value typography line in the app.
- `displaySmall` 36/44 SemiBold, letterSpacing `(-0.25).sp` (hero numbers). `headlineMedium` 28/36 SemiBold (stat card values).
- Define the missing small roles instead of falling back: `bodySmall` 12/16 Normal, `labelSmall` 11/16 Medium letterSpacing `0.4.sp` (chips), `titleSmall` 14/20 Medium.
- Section headers (`SectionLabel`, "TRACKING"/"DATA"): `labelMedium`, letterSpacing `1.2.sp`, color `onSurfaceVariant` — not primary. Colored section headers are part of the toy feel.

**Shape scale** (add `Shapes` to `NomadTrackTheme.kt`): `extraSmall 8.dp` (chips), `small 12.dp`, `medium 16.dp` (stat cards, banners), `large 20.dp` (hero cards), `extraLarge 28.dp` (sheets, default M3). No shape smaller than 8 anywhere (`ConfidenceChip` currently 6).

**Elevation strategy:** zero shadow elevation everywhere. Hierarchy is purely the surfaceContainer tonal ladder: background `surface` → list cards `surfaceContainerLow` → interactive/raised `surfaceContainerHigh` → chips/tracks `surfaceContainerHighest`. In light theme, cards on `surfaceContainerLowest` (white) get a 1dp `outlineVariant` hairline border; in dark theme, no borders (tone difference is enough).

### Option B — "Frosted Atlas"

Deeper near-black navy (`background #0A0D16`), cards as translucent glass (`Color.White.copy(alpha = 0.06f)` over Haze blur of a subtle indigo→teal radial gradient backdrop), gradient hero (`#5B6CFF → #35C2B0`), frosted top bar and nav bar, Bold display weights. Palette otherwise inherits Option A's tertiary/error semantics.

Honest assessment: it demos beautifully and matches "frost/glass" literally, but it's wrong for *this* app. Glass cards under data-dense heatmaps and 90-row lists cost contrast exactly where evidentiary legibility matters; every `hazeEffect` card in a LazyColumn is a live RenderNode capture (fine for 2, not for 40); and the light theme version of glass-on-gradient always looks washed out.

**Recommendation: Option A, plus frost in exactly two chrome locations (Section 3).** You get the modern glass signal where iOS-class apps actually use it — navigation chrome — without gambling the content layer.

---

## 2. Emoji policy

**Principle: flags are data, symbols are decoration.** Every emoji standing in for an *icon* dies; every emoji encoding a *country* stays.

**Stays (load-bearing data):** all `countryCodeToFlag()` output — `StayRow`, `HeroCard` leads, `SharedCountryFlag`, Weak-days rows, Stats country rows, crossings "DE → AT" rows, onboarding "Starting in 🇩🇪 Germany". Standardize: render flags inside a fixed `Modifier.width(32.dp)`, `textAlign = Center`, so columns align regardless of glyph width. Drop the trailing "✓" next to the onboarding flag. `CountryFlag.kt`'s white-flag fallback stays.

**Dies — replacement table.** New dependency for `sharedUI` commonMain: `org.jetbrains.compose.material:material-icons-extended:1.7.3` (KMP artifact, same line as the icons-core 1.7.3 already shipped; androidApp already has the androidx extended artifact). All replacements are `Icons.Outlined.*` unless noted, rendered 24dp (`20dp` inside chips), tint `onSurfaceVariant` in rows / `LocalContentColor` in banners.

| Site (file) | Emoji | Replacement icon |
|---|---|---|
| SettingsScreen.kt:334 location tracking | 📍 | `MyLocation` |
| :152 home country | 🏠 | `Home` |
| :161 tax year | 📅 | `CalendarMonth` |
| :169 simplified estimate | 🧮 | `Calculate` |
| :184 auto-backup | 🔁 | `Autorenew` |
| :208 backup folder | 📁 | `FolderOpen` |
| :219 CSV export | 📄 | `Description` |
| :227 PDF export | 📑 | `PictureAsPdf` |
| :235 backup ZIP | 📦 | `Archive` |
| :243 restore | ♻️ | `Restore` |
| :254 diagnostics | 🩺 | `MonitorHeart` |
| :133 permissions | 🔐 | `Lock` |
| :141 battery | 🪫 | `BatteryAlert` |
| :393 about | 🧭 | `Info` (core) |
| OverviewScreen.kt:323,349,354 warning banners | ⚠️ | `WarningAmber` |
| :282 expiring visa banner | 🛂 | `Badge` |
| :359,364 backup status | 📦 | `Archive` |
| :435 hero lead "waiting for signal" | 📡 | `Radar` |
| :474 "📍 last ping…" | 📍 | delete the glyph, plain text |
| ConfirmDangerDialog.kt:26 | ⚠️ | `Icon(Icons.Outlined.WarningAmber, tint = colorScheme.error)` |
| CrossingsSection.kt:201–202 attach chips | 📷 📄 | real `AssistChip` with `leadingIcon` `PhotoCamera` / `Description` (delete hand-rolled `AttachChip`) |
| :251 evidence row | 📎 | `AttachFile` |
| EmptyState callers: StaysScreen 🗺️, StatsScreen 📊, CountryDetail 📅, VisasScreen 🛂, StayDetail/VisaDetail 📸, PersonalDocument 📄, Profile 🪪, DiagnosticsScreen 📡 | all | change `EmptyState(emoji: String, …)` → `EmptyState(icon: ImageVector, …)`: 48dp icon, tint `onSurfaceVariant`, centered in a 96dp `surfaceContainerHigh` circle. Map: `Map`, `Insights`, `EventNote`, `Badge`, `PhotoLibrary`, `Description`, `ContactPage`, `Radar` |
| TrackingHealthScreen.kt 🟢⚪✅🔋⚠️📡🔐📍📊 | all | status = 10dp `Box` circle (`secondary` on / `onSurfaceVariant` off); ✅→`CheckCircle`, 🔋→`BatteryFull`, ⚠️→`WarningAmber`, 📡→`Radar`, 🔐→`Lock`, 📍→`MyLocation`, 📊→`Insights` |
| PermissionOnboardingScreen.kt 📍🌍🔔🪫 + header 🌍 | all | `LocationOn` (core), `Public`, `NotificationsActive`, `BatteryAlert`; header `Public` in tinted circle |
| `Chevron()` text "›" (EmojiLeadRow.kt:75), Overview :336,386 | › | `Icons.AutoMirrored.Outlined.ChevronRight` — fixes RTL too |
| "✓" glyphs (CountrySearchSheet :151,189, OptionsBottomSheet :83, WeakDaysScreen :161, onboarding :311) | ✓ | `Check` (core); WeakDays all-clear → `TaskAlt` |
| WeakDaysScreen leading red dot | — | delete entirely; redundant with the screen's own context |

`EmojiLeadRow` is renamed `IconLeadRow(icon: ImageVector, …)` — one signature change migrates Settings, TrackingHealth, Diagnostics, Profile, and onboarding in a single sweep.

---

## 3. Frost/glass verdict

**Worth it in exactly two places, nowhere else:**

1. **Bottom `NavigationBar`** — list content scrolling underneath a frosted bar is the single strongest "modern" cue per line of code. It already works structurally: screens take `contentPadding` from the Scaffold, so content can draw behind the bar.
2. **Top app bars on scrolling screens** (LargeTopAppBar collapsed/pinned state on Overview, Stays, Stats, Stay detail).

**Not** on cards, sheets, or dialogs — glass under a day-heatmap or a 90-row list reduces contrast on exactly the pixels that constitute evidence, and per-card `hazeEffect` in LazyColumns costs a RenderNode capture each.

**Implementation route:** Haze — `dev.chrisbanes.haze:haze:1.6.2` + `dev.chrisbanes.haze:haze-materials:1.6.2` (CMP-compatible, verify latest at adoption). In `NomadTrackApp.kt`: content container gets `Modifier.hazeSource(hazeState)`, the `NavigationBar` gets `containerColor = Color.Transparent` wrapped in `Modifier.hazeEffect(hazeState, HazeMaterials.ultraThin())`. Same pattern per-screen for top bars. minSdk 34 means real `RenderEffect` blur on Android with no fallback branches.

**Zero-dependency fallback / iOS note:** if deferring the dependency, the fake-frost is `containerColor = surfaceContainerLow.copy(alpha = 0.92f)` plus a 24dp vertical gradient scrim above the bar — 80% of the effect. Haze itself runs on iOS via Skiko at port time, so no expect/actual split is needed either way; keep the `HazeState` wiring in `sharedUI` commonMain.

---

## 4. Component-by-component treatment

- **HeroCard** (`ui/components/HeroCard.kt`): shape `large` (20dp), padding 20dp stays. Remains the *one* allowed color block per screen — `primaryContainer` in the new deep indigo `#333FA6` with `#DFE1FF` content reads authoritative rather than loud. `HeroStat` value gets tabular `displaySmall`. Urgency variants now pass `tertiaryContainer` (amber) / `errorContainer` per the semantic contract.
- **Stats totals card** (`StatsScreen.kt`, the indigo 208/4/2026 slab): demote to `surfaceContainer` with `onSurface` numerals and `onSurfaceVariant` labels, vertical hairline `outlineVariant` separators between the three stats. A statistics header is not a call to action.
- **StatCard** (`StatCard.kt`): default container `surfaceContainerLow` (not `surface`); kill both `onContainer.copy(alpha = 0.75f)` — title/caption use `onSurfaceVariant`. Progress: track `surfaceContainerHighest`, indicator `primary`, switching to `tertiary`/`error` with the container at the same thresholds. Warning state is now amber, not pink.
- **Warning rows** (`OverviewScreen.kt` `ExpiringVisaRow`/`WeakDaysRow`/`BackupStatusRow`): collapse into one `StatusBanner(icon, title, subtitle, severity, onClick)` in `ui/components/`. Severity → container mapping with **no `.copy(alpha)`**: info `surfaceContainerHigh`, warning `tertiaryContainer`, critical `errorContainer`. Weak-days and expiring-visa are *warnings* (amber); only "never backed up" stays red. This turns the Overview from three red alarms into one calm amber ledger line each.
- **StayRow** (`StayRow.kt`): **delete the LOW-confidence `errorContainer.copy(0.35f)` row wash** — it's why both list screens look like incident reports. The chip carries the signal. Duration `titleMedium` SemiBold `onSurface` (it's the datum, not metadata), tabular.
- **ConfidenceChip** (`ConfidenceChip.kt`): LOW → `tertiaryContainer` (amber), MEDIUM → `surfaceContainerHigh`, HIGH → `primaryContainer`, VERIFIED → `secondaryContainer` (teal). Shape 8dp, `labelSmall`, padding 8×3dp. `bandColors()` feeds the day heatmap, so the heatmap becomes teal/indigo/slate/amber automatically — red disappears from it, correctly.
- **IconLeadRow** (ex-`EmojiLeadRow`): 24dp icon tinted `onSurfaceVariant`, 16dp gap unchanged, `Chevron()` becomes the icon version. No background boxes behind icons — plain tinted glyphs are the quieter, more current look.
- **Bottom nav** (`NomadTrackApp.kt`): frost per Section 3; `NavigationBarItemDefaults` indicator `primaryContainer`. Consider `NavigationBarItem` labels only on selected later; not required.
- **LargeTopAppBar usage**: give Settings one (`SettingsScreen.kt:114` — currently the only tab without, per audit §6.5); all large bars adopt `TopAppBarDefaults.enterAlwaysScrollBehavior` with the frost treatment on the pinned state.
- **Splash** (`androidApp/src/main/res/values/themes.xml`): add `androidx.core:core-splashscreen:1.0.1`, reparent to `Theme.SplashScreen` with DayNight, `postSplashScreenTheme`, and `values-night/colors.xml` with `splash_background #0F1218` (light: `#F9F9FC`, icon-only accent). Kills the white flash and the indigo slab.
- **Dynamic color**: deliberately **no** — Material You recoloring would undermine the document-like brand consistency. Note it as rejected in `NomadTrackTheme.kt` so the audit item is closed, not forgotten.
- **NoVisaCard**: `surfaceContainerLow`, hairline border in light; otherwise unchanged.
- **Map choropleth** (`MapScreen.kt:242–257`): derive the ramp from `colorScheme.primary` tones via the existing `argbToCssColor` machinery.

---

## 5. Prioritized implementation plan (one commit each)

1. **Palette + shapes** — rewrite `sharedUI/.../ui/theme/Color.kt` with the full Section-1 schemes (all container/tonal roles), add `Shapes` in `NomadTrackTheme.kt`. ~120 lines; instantly kills pink Schengen, mauve stat cards, and re-tones every screen. Highest impact per line in the whole plan.
2. **Semantic color sweep** — replace every `.copy(alpha=…)` off-token use and re-map warning severities: `OverviewScreen.kt` (banners → `StatusBanner`), `StayRow.kt` (delete LOW wash), `StatCard.kt`, `ConfidenceChip.kt`, `CrossingsSection.kt:141`, `ShareReceiverScreen.kt:479`.
3. **Typography** — `Type.kt`: tabular numerals, complete scale, tracking; `SectionLabel.kt` to `onSurfaceVariant`.
4. **Emoji sweep A (rows)** — add `org.jetbrains.compose.material:material-icons-extended:1.7.3` to `sharedUI/build.gradle.kts` commonMain; `EmojiLeadRow` → `IconLeadRow`; migrate `SettingsScreen`, `TrackingHealthScreen`, `DiagnosticsScreen`, `ProfileScreen`, `PermissionOnboardingScreen` per the Section-2 table.
5. **Emoji sweep B (everything else)** — `EmptyState` API change + callers, `ConfirmDangerDialog`, attach chips → `AssistChip`, `Chevron`/✓ glyphs, hero leads, weak-days dot.
6. **Splash** — `core-splashscreen:1.0.1`, `themes.xml`, `values-night/`. Small, self-contained.
7. **Frost chrome** — Haze `1.6.2` (`gradle/libs.versions.toml` + `sharedUI` commonMain), `NomadTrackApp.kt` nav bar + top bars. Deliberately last: it polishes a clean base rather than masking a noisy one.
8. **Cleanups** — Settings `LargeTopAppBar`, FAB list `contentPadding + 88.dp` (`StaysScreen.kt`, Visas), fixed-width flag slot, map ramp theming (`MapScreen.kt`).

Batches 1–3 need no new dependency and no expect/actual anywhere; 4 and 7 each add one KMP-safe coordinate. After batch 2 the app already reads "fintech"; everything after is compounding polish.
