# Codebase Review — 2026-07-23

Full-codebase review across seven dimensions: shared-logic correctness, Android platform
correctness, performance/battery, code duplication & reusability, architecture & framework
fit, UI/UX, and future feature potential. Line numbers reference the working tree at commit
`037057a` (`main`).

Severity legend: **CRITICAL** = crash or silent data corruption in a core path ·
**HIGH** = wrong results or broken core feature · **MEDIUM** = real defect, bounded impact ·
**LOW** = hygiene / latent risk.

---

## TL;DR — Top 5

1. **Two Android crash loops** (§2.1, §2.2): unconditional FGS start in `Application.onCreate`
   crashes every background process start (visa scanner wakes the process twice daily), and
   `startForeground(...LOCATION)` without a permission check makes the app crash on every
   launch after location is revoked.
2. **Day-count integrity bugs** (§1.1–§1.3): stay merge can move days between countries,
   editing a stay's notes erases transit days, and same-country adjacent stays double-count
   the boundary day (guaranteed after every split).
3. **Timezone attribution is systemically wrong** (§1.10): all day counting uses the device's
   *current* timezone, so exports are not reproducible. Fix before sync/hash-chaining freezes data.
4. **Geofencing silently dies after reboot** (§2.3): persisted fence center survives, OS fence
   doesn't; border-crossing detection stays dead until the user drifts ≥ 50 km.
5. **Tracking service is O(P²)** (§3.1): every ping reloads and reprocesses the entire open
   stay's ping history — the single biggest battery/CPU item in the codebase.

### Suggested overall sequence

1. **Stability**: crash loops (§2.1, §2.2), geofence reboot re-registration (§2.3),
   enable foreign keys (§1.9), re-enable SQLDelight migration verification (§5.9).
2. **Data integrity**: merge/update/split fixes (§1.1, §1.2, §1.12), same-country double-count
   (§1.3), Schengen off-by-one (§1.5), timezone-of-record (§1.10), backup format v+1 with
   crossings + notes (§1.6, §1.7).
3. **Performance**: ping-window cap (§3.1), `flowOn(Default)` (§3.2), StayDetail range bound
   (§3.3), `drop(i+1)` one-liner (§3.7), MapScreen style/listener fix (§3.10).
4. **Consolidation**: dead code (§4.17), date pickers (§4.1), StayForm (§4.2),
   AddManualStay use case (§4.3), PeriodStats (§4.4), VM helpers (§4.8).
5. **The iOS decision** (§5.1) — dictates module moves, multiplatform-settings, Coil 3,
   and the string-resources migration.

---

## 1. Correctness — shared logic (`sharedLogic/`)

### 1.1 HIGH — `mergeStays` corrupts an intermediate other-country stay
`data/repository/SqlDelightCountryStayRepository.kt:265-309`

Merging two same-country stays deletes the later entry crossing and exit-only markers between
them, but leaves any *other country's entry crossing* in place, so derivation reassigns the
merged period to the intermediate country.

Scenario: crossings `E_DE1(Jan 1)`, `E_FR(Jan 10)`, `E_DE2(Feb 1)`, `X_DE2(Feb 10)`. Merging
DE1+DE2 (the UI offers this — `StayDetailViewModel.kt:102-110` picks nearest same-country stays
with no adjacency check) deletes only `E_DE2`; `X_DE2` survives (outside the marker-cleanup
range). Derived result: DE = Jan 1–10, **FR = Jan 10–Feb 10**. France gains 9 presence days.

**Fix:** `require` that no entry crossing (`to_country_code != null`) exists strictly between
`earlier` and `later`; or delete/absorb the full range explicitly and fail otherwise.

### 1.2 HIGH — `updateStay` collapses the entry crossing, erasing transit days
`SqlDelightCountryStayRepository.kt:180-191`

Any stay edit rewrites *both* `departureMs` and `arrivalMs` of the entry crossing to the stay's
entry instant, destroying the real `departureAt` — which is the previous stay's exit in
`deriveStays`.

Scenario: crossing DE→TH departs Jan 10, arrives Jan 12 (2 transit days). User edits only the
**notes** of the TH stay (`StayDetailViewModel.saveEdit:338` passes unchanged `entryAt`) →
DE's exit silently moves Jan 10 → Jan 12; DE gains 2 days, transit days vanish, and the
crossings log shows an instantaneous crossing.

**Fix:** preserve `departure_at_utc_ms` when `entryAt` equals the current arrival; only shift
departure when the user actually changed the entry, keeping the transit delta.

### 1.3 HIGH — same-country adjacent stays double-count the boundary day
`domain/usecase/Calculate183Days.kt:32-42`

Days are summed per stay with inclusive endpoints and no per-country dedup (unlike
`calculateSchengenDays`, which uses a day-set). Splitting a 100-day DE stay yields 101 days.
Also reachable via the detector (`DetectStays.kt:47-71` DE→noise→DE pattern) and any overlapping
manual stays. The *cross-country* boundary double-count is intentional and tested
(`Calculate183DaysTest.kt:103`); the same-country case is untested and wrong.

**Fix:** count unique local dates per country (`MutableMap<String, MutableSet<LocalDate>>`),
as the Schengen counter does.

### 1.4 HIGH — migration `10.sqm` backfills evidence against the wrong table — VERIFIED N/A for current installs (2026-07-24): the only real device has 0 rows with country_code IS NULL AND crossing_id IS NULL; the broken backfill only bites pre-Plan-7 upgraders, and `stay_id` is gone (11.sqm) so no corrective migration can recover. If the app ever ships publicly, add the "unattached evidence" repair surface instead.
`sqldelight/.../10.sqm`

`... FROM border_crossings WHERE border_crossings.id = evidence.stay_id` — but legacy `stay_id`
values are `country_stays` ids (unrelated AUTOINCREMENT sequence), and `8.sqm` drops/recreates
`border_crossings` (wiping it) before `10.sqm` runs. A pre-Plan-7 user upgrading v7→v12 gets
`country_code = NULL` for every legacy evidence row; `11.sqm` then drops `stay_id`. Evidence
becomes invisible to `selectByCountryAndDateRange`/`selectByCountry` and is excluded from
weak-day scoring. If ids collide, evidence lands on the **wrong country**.

**Fix:** corrective migration where recoverable; add a repair surface for
`country_code IS NULL AND crossing_id IS NULL` rows ("unattached evidence") instead of hiding them.

### 1.5 HIGH — Schengen `earliestReentry` is off by one day
`domain/usecase/CalculateSchengen.kt:103-111`

For candidate entry day E the 90/180 window is `[E−179, E]` with E counting; the code checks
`[E−180, E−1]` — one day too wide. Visible inconsistency baked into the test
(`CalculateSchengenTest.kt:100-116`): `earliestReentry` (Sep 14) is *later* than
`fullAllowance` (Sep 13).

**Fix:** `daysInBackwardWindow(at, SCHENGEN_WINDOW_DAYS - 1)` for the earliest-reentry loop;
update the test.

### 1.6 MEDIUM — `BackupRestorer` silently drops stay notes — RESOLVED (2026-07-24, backup v4)
`domain/backup/BackupRestorer.kt:124-150`

`BackupStay.notes` is serialized by `BackupBuilder` but never restored — the insert APIs
(`CountryStayRepository.kt:18-36`) have no `notes` parameter. Restore reports full success.

**Fix:** add `notes` to `insertOpenStay`/`insertClosedStay` (maps directly onto the entry
crossing's `notes` column) and pass it through.

### 1.7 MEDIUM — backup omits `border_crossings`; crossing-attached evidence orphaned on restore — RESOLVED (2026-07-24, backup v4: crossings serialized + restored verbatim, evidence anchors remapped, covered by BackupRoundTripTest)
`BackupBuilder.kt` (no crossings section), `BackupRestorer.kt:63-80`

The source-of-truth table isn't backed up; only derived stays are. Evidence anchored solely by
`crossingId` is restored with `crossingId = null` and typically `countryCode = null` —
unreachable in the UI. Real crossings (transit spans, exit markers, notes) are rebuilt as
synthetic `dep==arr` pairs, changing the crossings log/PDF after restore.

**Fix:** bump `BACKUP_FORMAT_VERSION`, serialize crossings, restore them first, remap
`crossingId` through an id map.

### 1.8 MEDIUM — `FindWeakDays.appliesToStay` excludes entry-day evidence; ignores `tz` — RESOLVED (2026-07-24, TZ batch: whole-calendar-day comparison in the stay's attribution zone)
`domain/usecase/FindWeakDays.kt:85-101`

Single-date evidence uses `endInstant = startDate.atStartOfDay()` and requires
`endInstant >= stay.entryAt` — start-of-day vs an intra-day entry instant. Also hardcodes
`TimeZone.currentSystemDefault()` instead of the passed `tz`. A hotel receipt dated the entry
day is filtered out → false weak-day nags contradicting StayDetail's own scoring (`coversDay`).

**Fix:** compare against end-of-day (`startDate.plus(1 day).atStartOfDayIn(tz)`); use `tz`.

### 1.9 MEDIUM — foreign keys never enabled; every `ON DELETE CASCADE` is dead
`androidMain/.../AndroidDatabaseDriverFactory.kt` (no FK callback; iOS factory likewise)

SQLite FK enforcement is off by default. `VisaDetailViewModel.kt:65` deletes a visa relying on
the `visa_evidence` cascade → rows (and files) orphaned forever, still in `getAll()`, inflating
backups. Same for crossing evidence when crossings are deleted (which `updateStay`/`mergeStays`
do routinely).

**Fix:** enable FKs in both driver factories
(`AndroidSqliteDriver.Callback.onOpen → setForeignKeyConstraintsEnabled(true)`;
`foreign_keys=1` on native), or delete children explicitly.

### 1.10 MEDIUM — day attribution uses the *current* device timezone — RESOLVED (2026-07-24)

**Resolution**: two-part fix. (a) Attribution core: every evidence-math path (183-day,
Schengen, stay duration, day confidence, weak days, CSV export) buckets days in the stay's
attribution zone — the capture zone for auto-detected stays, else the country's
representative zone (`CountryTimeZones`, capital-city convention, UTC fallback) — making all
counts reproducible regardless of where the report is generated. The CSV gained a
self-describing `attribution_tz` column. (b) Capture: schema v14 stores the device's IANA
zone on every new ping and crossing; backup format v5 round-trips it. Display-only surfaces
(gap prompts, share suggestions, expiry countdowns) deliberately keep the device zone.
Covered by `CountryTimeZonesTest` incl. a negative-offset bucketing proof. Original finding
follows.
`Calculate183Days.kt:29`, `CalculateSchengen.kt:39`, `StayDuration.kt:22`,
`StayCsvExporter.kt:29` (`TimeZone.currentSystemDefault()` defaults)

Instants convert to local dates in whatever zone the device is in *now*. A Japan stay entered
Mar 10 07:00 JST (= Mar 9 22:00 UTC) viewed from Portugal becomes Mar 9 — one extra JP day vs
the passport stamp; a CSV exported in Japan won't match one exported a month later in Europe.
Exported "proof" is not reproducible.

**Fix:** attribute days in the stay country's timezone (store IANA zone/offset on each
ping/crossing at capture time), or at minimum pin exports to a declared fixed zone printed in
the export. Do this **before** hash-chaining (§7.1) or Supabase sync freezes the data.

### 1.11 MEDIUM — `ProcessNewPingsUseCase` is neither atomic nor reentrant — RESOLVED (2026-07-24, Mutex + applyMutations single transaction)
`domain/usecase/ProcessNewPingsUseCase.kt:25-39`

`getCurrent()` → `detectStays` → per-mutation repository calls with no mutex or transaction.
Overlapping triggers (service + worker/geofence) both detect DE→FR → duplicate close-marker +
FR entry crossings → two derived FR stays sharing the entry day (double-counts per §1.3).
A crash between `CloseStay` and `OpenStay` leaves no open stay.

**Fix:** guard `invoke()` with a `Mutex`; apply all mutations of one pass in a single DB
transaction.

### 1.12 LOW/MEDIUM — `splitStay` doesn't validate the upper bound
`SqlDelightCountryStayRepository.kt:227-263` vs contract `CountryStayRepository.kt:56-64`

Only `require(splitMs > arrival)` is enforced. Splitting after a closed stay's exit inserts an
exit marker + entry crossing *inside the following stay*: `splitStay(deStayId, Mar 20)` when DE
ended Mar 1 truncates the **FR** stay at Mar 20 and opens a phantom DE stay.

**Fix:** load the derived exit and `require(splitMs < exitMs)`.

### 1.13 LOW/MEDIUM — `selectByCountryAndDateRange` over-matches single-date evidence — RESOLVED (2026-07-24, COALESCE(end, start) lower bound + EvidenceDateRangeQueryTest)
`Evidence.sq:25-35`

For `end_date_epoch_days IS NULL` rows the predicate reduces to `start_date <= :toEpochDays` —
no lower bound. A January receipt matches a March window for the same country. Day scoring is
unaffected (`coversDay` filters per-day) but the UI list disagrees with the domain filter.

**Fix:** treat NULL end as `end = start` in the predicate.

### 1.14 ~~LOW — `idx_pings_country_code` exists only for fresh installs~~ WITHDRAWN (2026-07-24)
`LocationPings.sq:13` vs migrations `1.sqm`–`11.sqm` (none creates it)

**Withdrawn after verification**: the index has been in the `.sq` schema since the first
commit (`7a7cc78`), i.e. schema v1 — every device that ever installed already has it, so no
migration needs to create it. `MigrationEquivalenceTest` now proves v1+migrations ≡ fresh
schema. The write-amplification point (§3.12: no production query uses this index) still
stands.

### 1.15 LOW — polygon geocoder has no antimeridian handling
`data/geocoding/CountryPolygon.kt:21-27, 40-56`

No longitude normalization/splitting: a country spanning ±179° gets a near-global bbox
(defeats fast-reject); rings crossing ±180 would ray-cast wrongly. Natural Earth ships
dateline-split geometries, so today's impact is the useless bbox + undefined results at exactly
±180 — but nothing asserts the dataset invariant, and no test covers it.

**Fix:** normalize lng into (−180, 180], per-part bboxes, Fiji/Chukotka regression test.

### 1.16 LOW — dead "position-aware" evidence weighting; stale docs
`CalculateDayConfidence.kt:199-232` (`position` param `@Suppress`ed and unused; class doc
:43-48 still promises boarding-pass entry-day weighting), `CalculateConfidence.kt:10-15`
(doc says "passport stamp → HIGH" but `STRONG_EVIDENCE_TYPES` is only `IDENTITY`; legacy
`passport_stamp`/`boarding_pass` remap to `OTHER` in `Evidence.kt:70-72` → a stamp alone
scores MEDIUM).

**Fix:** implement the positional weighting or delete the parameter; fix both doc blocks.

### Test-coverage gaps (shared logic)
No tests cover: split/merge day-count effects, migration backfill correctness, backup notes
round-trip, entry-day-dated evidence in `findWeakDays`, timezone-change reproducibility,
antimeridian geocoding.

---

## 2. Correctness — Android platform (`androidApp/`, `sharedLogic/androidMain`)

### 2.1 CRITICAL — unconditional FGS start in `Application.onCreate`
`NomadTrackApplication.kt:45-50`

`ContextCompat.startForegroundService()` runs whenever the tracking pref is enabled — including
when the process is started in the *background*, where FGS starts are forbidden (API 31+).
WorkManager wakes the process for `VisaExpiryScannerWorker` (every 12 h,
`VisaExpiryScannerWorker.kt:49-59`) or `AutoBackupWorker` →
`ForegroundServiceStartNotAllowedException` → process crash, worker run lost, twice-daily
background crash forever. Also redundant with `BootCompletedReceiver`.

**Fix:** remove the FGS start from `Application.onCreate` (rely on `BootCompletedReceiver` +
activity launch), or move to `MainActivity.onCreate` and wrap in
`try/catch (ForegroundServiceStartNotAllowedException)`.

### 2.2 CRITICAL — `startForeground(...LOCATION)` without a permission check → crash loop after revoke
`tracking/LocationTrackingService.kt:88-92` (+ `NomadTrackApplication.kt:45`,
`BootCompletedReceiver.kt:31-34`)

On Android 14+, `startForeground` with the `location` type throws `SecurityException` unless a
location permission is held; nothing checks, and `TrackingPreferences.isEnabled` is never reset
on revoke. User revokes location (or Android auto-revokes an unused app) → app crashes on
**every launch** until data is cleared. `requestLocationUpdates` (line 100) is wrapped in
`runCatching`; the `startForeground` above it is not.

**Fix:** check `ACCESS_FINE/COARSE_LOCATION` in `onStartCommand`; if missing, log,
`preferences.setEnabled(false)` (or "tracking paused" state), `stopSelf()` — never call
`startForeground` with the location type. Compounds with §2.1: §2.2 creates the state, §2.1
guarantees the crash executes on every process start.

### 2.3 HIGH — geofence never re-registered after reboot
`tracking/BootCompletedReceiver.kt:24-35`, `GeofenceManager.kt:48-56`,
`TrackingPreferences.kt:17-18`

Android drops all geofences on reboot (and on permission revoke), but the persisted
`fenceCenter` survives, so `ensureFenceFor()` sees drift < 50 km and skips `register()`.
After a reboot, crossing a border between 6-hour polls produces no wake-up — the headline
feature is disabled indefinitely.

**Fix:** in `BootCompletedReceiver.onReceive`, clear the fence center (or add
`GeofenceManager.reRegisterFromPersisted()`); same reset when location permission is re-granted.

### 2.4 HIGH — `stopTracking()` races service destruction
`LocationTrackingService.kt:124-129, 177-182`

`stopTracking()` launches `geofenceManager.unregister()` then synchronously calls `stopSelf()`;
`onDestroy` cancels the scope, potentially mid-unregister. Outcomes: OS fence stays armed while
tracking is off (wasted wake-ups), or `removeGeofences` succeeds but `clearFenceCenter` never
runs — prefs claim a fence that doesn't exist, reproducing §2.3's dead-fence hole.

**Fix:** `scope.launch { withContext(NonCancellable) { geofenceManager.unregister() };
stopForeground(...); stopSelf() }`, or clear the pref synchronously first.

### 2.5 MEDIUM — `MainActivity` replays the stale intent on every recreation
`MainActivity.kt:26-41, 55-65`

`onCreate` always calls `routeIncomingIntent(intent)`; `getIntent()` returns the original
`ACTION_SEND`/deeplink after every configuration change. Rotating after a share re-stages it
into `ShareIntakeHolder`, re-emits `nomadtrack://share-receiver` through the `replay = 1`
SharedFlow, and yanks the user back into the attach flow; attaching twice duplicates evidence.
Same for visa-notification deep links.

**Fix:** route the initial intent only when `savedInstanceState == null`; keep `onNewIntent`
for warm deliveries.

### 2.6 MEDIUM — EXIF capture date shifts by a day (UTC round-trip)
`evidence/ExifReader.kt:45-57`

androidx parses timezone-naive EXIF datetimes as UTC when `OFFSET_TIME_ORIGINAL` is absent;
converting with `toLocalDateTime(TimeZone.currentSystemDefault())` skews the date whenever
device zone ≠ capture zone — routine for travelers. Evidence auto-dated to the wrong day.

**Fix:** read `TAG_DATETIME_ORIGINAL` as a string and parse the date portion (`yyyy:MM:dd`)
directly — no timezone conversion at all.

### 2.7 MEDIUM — onboarding dead-ends on "Approximate" location
`permission/LocationPermissionsState.kt:45-46` (+ `PermissionOnboardingScreen.kt:86-94, 162`)

`foregroundGranted` requires **both** FINE and COARSE; Android 12+ lets the user grant
approximate only. The step never completes, repeat requests get silently auto-denied, and
"Finish setup" can never enable. Country-level tracking works fine on coarse.

**Fix:** treat COARSE-only as granted, or detect the state and guide to settings.

### 2.8 MEDIUM — `AutoBackupWorker` retries forever on permanent failures
`backup/AutoBackupWorker.kt:41-44, 50-54`

`createFile(...) == null` — the actual signature of a revoked SAF grant or deleted folder —
returns `Result.retry()`, as does any export exception. Silent zero-backup state while the user
believes auto-backup runs.

**Fix:** on `createFile == null` or `SecurityException`, return `Result.failure()`, clear/flag
the pref, and notify the user to re-pick the folder; keep `retry()` for transient I/O only.

### 2.9 LOW — `AndroidTrackingController.start()` no-ops when pref enabled but service dead
`tracking/AndroidTrackingController.kt:16-23`

`isTracking` mirrors the pref, not liveness; `start()` early-returns. After a service crash
(§2.2 path) the switch shows On with nothing running; only toggling off→on recovers.

**Fix:** drop the early return (re-starting a running FGS is harmless and self-heals); derive
health from last-ping recency.

### 2.10 LOW — FileProvider exposes the entire `filesDir`
`res/xml/file_paths.xml:4`

`<files-path name="files" path="." />` shares everything, though only `evidence/` and
`visa_evidence/` are handed out (`EvidenceComponents.kt:133-143`). Needless widening for an app
holding sensitive location history.

**Fix:** two entries scoped `path="evidence/"` and `path="visa_evidence/"`.

### 2.11 LOW — evidence filename collision under same-millisecond writes
`evidence/EvidenceFileStore.kt:23`

Filenames are `System.currentTimeMillis()` per owner subdirectory; same-millisecond writes
overwrite. Plausible silent evidence loss if `ACTION_SEND_MULTIPLE`/batch import lands.

**Fix:** append a random suffix.

### Verified correct (no action)
Geofence PendingIntent correctly `FLAG_MUTABLE` (Play services fills extras); notification
PendingIntents `FLAG_IMMUTABLE`. FGS starts from geofence/boot receivers are on the exemption
list. `START_STICKY` null-intent restart re-calls `startForeground` in window. Channels created
before use; `IMPORTANCE_LOW` + `setOnlyAlertOnce` appropriate. Battery posture sound
(`PRIORITY_BALANCED_POWER_ACCURACY`, 6 h/30 min/50 m, no wake locks, single 100 km EXIT fence).
All file/EXIF/zip/PDF I/O on `Dispatchers.IO`. SAF persistable grant taken
(`NomadTrackNavHost.kt:352-353`). `ShareIntakeHolder` process-death loss is a documented v1
trade-off. WorkManager policies (`UPDATE` for backup, `KEEP` for visa scan) correct.

---

## 3. Performance

Context: `location_pings` is unbounded (~5–18k/year at the current cadence);
`border_crossings` grows slowly (~100–300/year). Stays are **derived on every read** from the
full crossings list (Plan 7).

### 3.1 HIGH — per-ping full-history reprocessing in the foreground service
`domain/usecase/ProcessNewPingsUseCase.kt:33-36`

Lookback starts at the open stay's entry; for a months-long stay every ping loads thousands of
rows, maps them, and `detectStays` filters + sorts (`DetectStays.kt:23-25`). O(P·log P) per
ping, O(P²) cumulative, ~50×/day, forever.

**Fix:** cap the window at `maxOf(openStay.entryAt, now - 7.days)` (runs older than the
qualification thresholds can't change the outcome), or persist a `lastProcessedPingId` cursor.
Behavior-identical; O(1) per ping.

### 3.2 HIGH — every heavy derivation runs on the main thread
`OverviewViewModel.kt:153-168`; same pattern in `StatsViewModel.kt:33-42`,
`CountryDetailViewModel.kt:51-64`, `MapViewModel.kt:34-68`, `WeakDaysViewModel.kt:32-68`,
`StayDetailViewModel.kt:66-131`

`mapToList(ioDispatcher)` only moves the SQL; downstream `map`/`combine` transforms
(deriveStays, findWeakDays, detectGaps, Schengen math, `computeCoveredDays` at
`OverviewViewModel.kt:416-433`) execute on `Main.immediate` via `stateIn(viewModelScope)`.
Tens of ms of main-thread work per DB change, growing with data.

**Fix:** `.flowOn(Dispatchers.Default)` above `stateIn` in each VM (transforms are pure).

### 3.3 HIGH — StayDetail streams all pings from stay entry until *now*
`viewmodel/StayDetailViewModel.kt:80`

`pingRepository.observeSince(stay.entryAt)` — a 3-year-old stay loads every ping since
(30–50k rows), re-loaded on every change to any of five combined flows.
`calculateDayConfidence` only uses pings inside `[entryAt, exitAt]`
(`CalculateDayConfidence.kt:83-86`).

**Fix:** add `observeInRange(from, to)` (SQL `selectInRange` already exists) with
`stay.exitAt ?: now` as the upper bound.

### 3.4 HIGH — ping table never pruned or rolled up — RESOLVED (2026-07-24, option b: ThinOldPingsUseCase keeps max-weight ping per country+3h-UTC window past 180 days; selectCanonicalPingIds is the deterministic seal set the future hash-chain (§7) must digest)
`LocationPings.sq` has `deleteOlderThan`; `SqlDelightLocationPingRepository.kt:80-84`
implements it — **no production caller**. Backups, restore, health counts, and backfills touch
the full table forever. This is the multiplier behind every other finding.

**Fix (product decision):** (a) roll up pings older than N months into a `day_summary` table
(date, country, bucket coverage, max weight, ping count — exactly what `calculateDayConfidence`
consumes) and delete raw rows; or (b) thin raw pings to max-weight per 6 h bucket per day
(lossless for scoring). Either bounds the table at O(days).

### 3.5 HIGH — backup restore: one transaction per row + O(N²) stay inserts — RESOLVED (2026-07-24, insertAll bulk APIs + latestCrossingBefore targeted query)
`domain/backup/BackupRestorer.kt:84-95`

Per-ping `insert` = own `withContext(IO) + transactionWithResult`
(`SqlDelightLocationPingRepository.kt:61-74`) → tens of thousands of fsyncs, minutes of wall
time. Each `insertStay` → `lookupFromCountry` → `crossingsQueries.selectAll().executeAsList()`
(`SqlDelightCountryStayRepository.kt:330-334`) — full table load per restored stay.

**Fix:** one enclosing `database.transaction { }` with a bulk-insert path; replace
`lookupFromCountry`'s `selectAll` with
`SELECT to_country_code ... WHERE departure_at_utc_ms < ? ORDER BY ... DESC LIMIT 1`.

### 3.6 MEDIUM — stay derivation recomputed independently by 7+ subscribers — RESOLVED (2026-07-24, shareIn(replay=1) derived-stays flow; in-transaction selectAll filters in updateStay/mergeStays deliberately kept — crossings table is O(hundreds))
`SqlDelightCountryStayRepository.kt:39-64`

`observeAll`/`observeCurrent`/`getCurrent`/`getById`/`count` each re-run `deriveStays` from a
full crossings read; 7 ViewModels hold independent subscriptions → one crossing change = 7 full
`SELECT`s + 7 derivations. `getById` derives *all* stays to find one; `updateStay`
(:201-212) and `mergeStays` (:298-305) call `selectAll()` 2–3× inside their transactions.

**Fix:** one `shareIn(appScope, WhileSubscribed, replay = 1)` derived-stays flow from DI;
targeted SQL inside transactions.

### 3.7 MEDIUM — `deriveStays` accidental O(N²) allocations
`domain/usecase/DeriveStays.kt:63`

`sorted.drop(i + 1).firstOrNull()` materializes a new list every iteration (~N²/2 copies per
derivation, × every subscriber, × every DB change, on the main thread per §3.2).

**Fix:** `sorted.getOrNull(i + 1)` — one line, behavior-identical.

### 3.8 MEDIUM — `nextSafeSchengenEntry` scales with lifetime Schengen days × 730
`CalculateSchengen.kt:87-118`

`schengenDays` materializes every calendar day of every Schengen stay ever (no window clipping,
unlike `calculateSchengenDays` :49-50); `daysInBackwardWindow` linear-scans the full set inside
two ≤366-iteration walks. 1M+ `LocalDate` comparisons per emission after a few years, in three
ViewModels, on the main thread.

**Fix:** clip the set to `[referenceDate - 180d, capDate]`; sorted array + prefix sums or a
sliding-window counter.

### 3.9 MEDIUM — Overview pipeline uses `SharingStarted.Lazily`
`OverviewViewModel.kt:161-167`

Once shown, the combine (including `observeSince`) never stops for the VM's lifetime — this VM
lives as long as the app session. Every ping insert re-runs the full `buildUiState` even while
backgrounded. All sibling VMs correctly use `WhileSubscribed(5_000)`.

**Fix:** switch to `WhileSubscribed(5_000)`; the StateFlow's cached value already prevents the
stale-flash the comment worries about.

### 3.10 MEDIUM — MapScreen reloads the multi-MB GeoJSON style per recomposition; leaks listeners
`map/MapScreen.kt:156-193`

`AndroidView(update = ...)` runs on every recomposition: rebuilds style JSON, `map.setStyle`
(re-parses `ne_50m_admin_0_countries.geojson`, ~5+ MB), resets camera, and adds *another*
`addOnMapClickListener` — after k recompositions a tap fires k callbacks.

**Fix:** initialize style + listeners once (`LaunchedEffect(Unit)`); on `daysByCountry` change
update only the fill layer via `fillLayer.setProperties(fillColor(match(...)))`.

### 3.11 MEDIUM — full-table evidence reads where filtered queries exist
`OverviewViewModel.kt:158`, `WeakDaysViewModel.kt:35`, `StayDetailViewModel.kt:77`
(`observeAll()` though `selectByCountryAndDateRange`/`selectByCrossing` are indexed);
`CountryDetailViewModel.kt:120` loads and maps every row for a count — should be
`SELECT count(*) ... WHERE country_code = ?`.

### 3.12 LOW — misc
- `AssetCountryBoundaryLoader.kt:15-19`: whole-file `readText()` + full `JsonElement` tree →
  several-× asset-size transient spike, ~1–3 s parse on first geocode per process start.
  Retained representation (flat `DoubleArray` + bbox) is well designed. If needed: pre-baked
  binary format; micro-opt: try last-matched country first.
- `TrackingHealthViewModel.kt:23,33`: lookback cutoff captured once at construction (drifts);
  full `COUNT(*)` re-runs every combine emission. Diagnostics-only.
- `LocationPings.sq:13`: `idx_pings_country_code` serves a query with no production caller —
  pure write amplification. Drop, or make partial (`WHERE country_code IS NULL`) if a backfill
  job is planned.

### Verified good
Battery/tracking config sound (see §2 notes). All `LazyColumn`s keyed. `collectAsStateWithLifecycle`
everywhere. Immutable UI-state data classes. Indices match ping/crossing/evidence query patterns.
Geocoder lazily loaded once behind a mutex; allocation-free ray casting.

---

## 4. Duplication & reusability (~1,100–1,300 removable lines)

Owner accepts slight visual changes in exchange for consolidation.

### 4.1 Date-picker dialogs — 7 near-identical private copies (highest value, ~240 lines) — RESOLVED (2026-07-24, DatePickerDialogs.kt)

| Copy | Location |
|---|---|
| `DateOnlyPickerDialog` | `sharedUI/.../components/AddStaySheet.kt:249-282` |
| `DateOnlyPickerDialog` | `androidApp/.../evidence/StayDetailScreen.kt:946-983` |
| `EvidenceDatePickerDialog` | `StayDetailScreen.kt:864-895` |
| `EvidenceDateRangePickerDialog` | `StayDetailScreen.kt:904-942` |
| `SingleDatePicker` | `evidence/CrossingsSection.kt:393-417` |
| `SingleDatePickerDialog` + `DateRangePickerDialog` | `share/ShareReceiverScreen.kt:390-413, 417-452` |
| `VisaDatePickerDialog` | `visa/VisaEditorScreen.kt:380-399` |

`MS_PER_DAY = 86_400_000L` independently declared 6× (`AddStaySheet.kt:48`,
`StayDetailScreen.kt:985`, `CrossingsSection.kt:398`, `ShareReceiverScreen.kt:581`,
`VisasViewModel.kt:18`, `OverviewViewModel.kt:354`; plus `OverviewUiState.kt:112`).
Also kills the `EPOCH_TODAY_GUESS = 20454` hack (`ShareReceiverScreen.kt:586`).

**Helper:** `sharedUI/components/DatePickerDialogs.kt` — `AppDatePickerDialog(initial,
onDismiss, onPicked, selectableDates, title, confirmLabel, dismissLabel, onSkip)` +
`AppDateRangePickerDialog(...)`; `ui/util/EpochDays.kt` with
`LocalDate.toPickerUtcMillis()` / `Long.toLocalDateFromPickerMillis()` + one `MS_PER_DAY`.

### 4.2 AddStaySheet vs StayEditCard — the entire stay form duplicated (~130 lines) — RESOLVED (2026-07-24, StayForm.kt)
`sharedUI/components/AddStaySheet.kt:52-222` vs `StayDetailScreen.kt:697-829`

Same form: country picker → entry date → "Still here" switch (`AddStaySheet.kt:134-146` vs
`StayDetailScreen.kt:744-756`) → exit date → notes → error text → Cancel/Save with identical
validation (`:176-190` vs `:786-800`). Both reinvent the existing shared `PickerField`
(`PickerField.kt:30`) via private `FieldRow` (`AddStaySheet.kt:225-245`) / `EditFieldRow`
(`StayDetailScreen.kt:844-855`). **Behavior divergence:** the edit copy has *no* overlap/date
exclusion.

**Helper:** `StayForm(value, busy, lockedCountry, excludeDayMillisUtc, onCancel, onSubmit)` in
`sharedUI/components/StayForm.kt`; sheet wraps in `ModalBottomSheet`, edit wraps in `Card`.

### 4.3 `addManualStay` duplicated with behavioral drift (~80 lines) — RESOLVED (2026-07-24, AddManualStayUseCase)
`sharedUI/viewmodel/StaysViewModel.kt:49-133` (smart-extend + open-stay guard) vs
`OverviewViewModel.kt:76-126` (naive — **no open-stay guard**: gap-fill can create a second
parallel open stay the Stays path forbids). Both do insert-then-`updateStay` just to attach
notes because inserts don't accept `notes` (see §1.6).

**Helper:** `AddManualStayUseCase` in `sharedLogic/domain/usecase/` (repository + clock,
returns `Result<Unit>`), tests in `commonTest`; add `notes` to insert APIs.

### 4.4 Tax-year/Schengen "period stats" assembled 4× (~70 lines) — RESOLVED (2026-07-24, computePeriodStats)
`OverviewViewModel.kt:183-228, 261-272` · `StatsViewModel.kt:49-84` ·
`CountryDetailViewModel.kt:72-110` · `export/StayPdfExportController.kt:32-45`

The block `now → tz → today → taxYearWindow → taxYearLabel → calculateDaysInCountries →
calculateSchengenDays [→ nextSafeSchengenEntry/projectResidencyThreshold]`.

**Helper:** `data class PeriodStats` + `computePeriodStats(stays, today, taxYearStartMonth, tz,
now)` in `sharedLogic/domain/usecase/PeriodStats.kt`. Guarantees the PDF matches the Stats
screen — important for a tax-evidence product.

### 4.5 Confidence badge rendered 3 ways (~70 lines) — RESOLVED (2026-07-24, ConfidenceChip.kt)
`ConfidenceChip` (`StayRow.kt:83-115`, labels Verified/High/Med/Low) vs `BandChip` +
`bandColors`/`bandLabel` (`DayByDayEvidenceSection.kt:252-292`, same enum, labels
Verified/Strong/Moderate/Weak; used by `StayDetailScreen.kt:486`) vs `ConfidenceBadge`
(`ShareReceiverScreen.kt:530-557`). Same value reads "High" on the list, "Strong" on detail.

**Helper:** `sharedUI/components/ConfidenceChip.kt` with one canonical label set + generic
`LabelChip(text, container, content)`.

### 4.6 Hero header card — 4 hand-rolled copies (~150 lines) — RESOLVED (2026-07-24, HeroCard.kt: 5 sites incl. Overview current-stay card)
`StayHeader` (`StayDetailScreen.kt:440-502`) · `HeaderCard` (`VisaDetailScreen.kt:271-348`) ·
`HeroCard` (`CountryDetailScreen.kt:190-241`) · `CurrentStayCard` (`OverviewScreen.kt:366-449`).

**Helper:** `HeroCard(countryCode, transitionKey, title, subtitle, bigValue, bigCaption,
containerColor, onClick)` — one shared-transition integration point (`SharedCountryFlag` exists).

### 4.7 Visa rows + "No visa on file" card (~90 lines) — RESOLVED (2026-07-24, visaTitleLabel + NoVisaCard; the three visa row composables deliberately kept separate — genuinely different layouts)
Rows: `VisaLinkRow` (`StayDetailScreen.kt:546-581`), `VisaRow` (`CountryDetailScreen.kt:272-306`),
`VisaRow` (`VisasScreen.kt:151-184`). Title `buildString { type; " · Schengen" }` logic ×4
(`StayDetailScreen.kt:558-561`, `VisaDetailScreen.kt:312-315`, `VisasScreen.kt:163-168`,
`CountryDetailScreen.kt:282-285`). "No visa on file" card near-verbatim ×2
(`StayDetailScreen.kt:517-535`, `CountryDetailScreen.kt:124-145`).

**Helper:** `sharedUI/components/VisaRows.kt` (`VisaSummaryRow`, `NoVisaCard`) +
`visaTitleLabel(typeLabel, isSchengen)` in `ui/util/VisaTypeLabel.kt`.

### 4.8 ViewModel boilerplate ×10–11 (~120 lines) — PARTIALLY RESOLVED (2026-07-24, VmDefaults SUBSCRIPTION_TIMEOUT_MS; launchBusy helper skipped — busy/error shapes diverged too much to share without contorting)
`SUBSCRIPTION_TIMEOUT_MS = 5_000L` declared in 10 files (`StaysViewModel.kt:148`,
`VisasViewModel.kt:55`, `WeakDaysViewModel.kt:77`, `StatsViewModel.kt:106`,
`CountryDetailViewModel.kt:169`, `BottomNavBadgesViewModel.kt:35`, `VisaDetailViewModel.kt:100`,
`MapViewModel.kt:71`, `TrackingHealthViewModel.kt:43`, `DiagnosticsViewModel.kt:24`,
`StayDetailViewModel.kt:358`). Busy-wrapper `launch { busy=true; runCatching{...}; busy=false }`
×7 in `StayDetailViewModel` alone (:160-352) plus `VisaDetailViewModel.kt:71-85`,
`StaysViewModel.kt:60-132`, `OverviewViewModel.kt:87-125`.

**Helper:** `sharedUI/viewmodel/VmExtensions.kt` — `Flow<T>.stateInVm(vm, initial)` and
`ViewModel.launchBusy(busy, log, onResult, block)`.

### 4.9 Date/time formatting reimplemented outside `DateFormatting.kt` (~60 lines; iOS blocker) — RESOLVED (2026-07-24, formatDayMonthTime/formatFullDateTime + sweep)
- `describeRelativeTime` (`TrackingHealthScreen.kt:289-298`) duplicates `formatRelativeMinutes`
  (`DateFormatting.kt:53-61`).
- JVM-only `SimpleDateFormat`: `EvidenceComponents.kt:47`, `DiagnosticsScreen.kt:38`,
  `TrackingHealthScreen.kt:47` — each blocks moving its screen to commonMain.
- Three different "visa days left" roundings on adjacent screens: `VisasViewModel.kt:36-38`
  (epoch-ms division), `VisaDetailScreen.kt:272-275` (`inWholeDays`),
  `CountryDetailViewModel.kt:144-155` (`daysUntil`).
- `inclusiveStayDays` (`StayDuration.kt:18-27`) reimplemented inline in `StayCsvExporter.kt:42`,
  `StayPdfExporter.kt:193-196`, `StayDetailScreen.kt:446-450`.

**Helper:** add `formatDayMonthTime`/`formatFullDateTime` to `DateFormatting.kt`;
`visaDaysRemaining(validUntil, now, tz)` next to `inclusiveStayDays` in sharedLogic. Makes
exported PDF/CSV counts provably identical to on-screen counts.

### 4.10 `SectionLabel` ×3 — RESOLVED (2026-07-24)
Canonical `sharedUI/components/SectionLabel.kt:18-31`; locals at `ShareReceiverScreen.kt:560-567`
and `TrackingHealthScreen.kt:231-238`. Delete the locals.

### 4.11 Emoji-lead row ×4 (~110 lines) — RESOLVED (2026-07-24, EmojiLeadRow.kt; also fixed §6.4.3 TextButton touch target)
`SettingsActionRow`/`SettingsToggleRow`/`TrackingToggleRow`/`AboutRow`
(`SettingsScreen.kt:325-472`) · `HealthRow` (`TrackingHealthScreen.kt:241-282`) · `StepRow`
(`PermissionOnboardingScreen.kt:285-335`) · `WeakDaysRow`/`BackupStatusRow`
(`OverviewScreen.kt:246-327`) — all ending in hand-rolled `"›"` chevrons.

**Helper:** `EmojiLeadRow(emoji, title, subtitle, trailing = { Chevron() }, onClick)` +
`EmojiLeadToggleRow`.

### 4.12 Weak-day subtitle logic ×2 (~15 lines) — RESOLVED (2026-07-24, WeakDayLabels.kt)
`subtitleFor` — `DayByDayEvidenceSection.kt:294-307` vs `WeakDaysScreen.kt:139-152`. →
`weakDaySubtitle(coverageBuckets, docsCount)` in `sharedUI/util`.

### 4.13 Mappers duplicated across VMs (~45 lines) — RESOLVED (2026-07-24, toRecentStayUi/isActiveFor)
`RecentStayUi` construction ×3 (`StaysViewModel.kt:135-145`, `OverviewViewModel.kt:323-333`,
`CountryDetailViewModel.kt:158-166`) → `CountryStay.toRecentStayUi(now)` in
`ui/model/StaysUiState.kt`. `Visa.matchesActiveFor` ×2 (`OverviewViewModel.kt:309-310`,
`CountryDetailViewModel.kt:141-142`) → `Visa.isActiveFor(countryCode, now)` next to
`Visa.covers` in `VisaCoverage.kt`.

### 4.14 Skeleton grace-period pattern ×2 (~20 lines) — RESOLVED (2026-07-24, SkeletonGrace.kt)
`SKELETON_GRACE_MS = 180L` + `LaunchedEffect` block: `StaysScreen.kt:36, 83-99` and
`VisasScreen.kt:213, 83-101`. → `rememberSkeletonGraceExpired()` or a `SkeletonGate` wrapper
next to `SkeletonList.kt`.

### 4.15 Repository flow/mapper boilerplate (~40 lines, nice-to-have) — SKIPPED (2026-07-24, nice-to-have; savings don't justify the indirection)
`asFlow().mapToList(io).map { rows -> rows.map(::toDomain) }` ×7;
`withContext(io) { executeAsList().map(...) }` ~10×; `transactionWithResult { insert;
lastInsertedId() }` ×5. → `Query<R>.observeList(dispatcher, map)` / `Query<R>.listOn(...)` in
`data/repository/QueryExtensions.kt`.

### 4.16 Misc small duplicates — RESOLVED (2026-07-24, ConfirmDangerDialog, dateLabel, openWithViewer, EpochDays)
- ACTION_VIEW intent helper ×2: `openEvidence` (`EvidenceComponents.kt:133-143`) vs
  `openSavedFile` (`NomadTrackNavHost.kt:451-458`); unused pass-through alias
  `openEvidenceFile` (`CrossingsSection.kt:263`).
- AssistChip selected-colors block duplicated within `ShareReceiverScreen.kt` (:276-283 vs :310-317).
- Crossing date label `"$dep → $arr (transit)"` in `CrossingsSection.kt:179-185` vs
  `StayPdfExporter.kt:144-151` — move to sharedLogic (export + UI must agree).
- Delete-confirmation `AlertDialog` recipe ×4 (`StayDetailScreen.kt:409-436`,
  `VisaDetailScreen.kt:156-180`, `NomadTrackNavHost.kt:403-431`, merge dialog
  `StayDetailScreen.kt:626-650`) → `ConfirmDangerDialog(...)` (~70 lines; only two of four have
  the error-colored confirm today).
- Duplicate import: `formatDayMonth` at `OverviewScreen.kt:59` and `:62`.
- LargeTopAppBar "title + count subtitle" ×4 → optional `TwoLineTopBarTitle` (~25 lines).

### 4.17 Template dead code (delete) — RESOLVED (2026-07-24)
- `Greeting.kt`, `GreetingUtil.kt`, `Platform.kt` + `Platform.android.kt`/`Platform.ios.kt`
  actuals (only caller is `Greeting`).
- `sharedUI/.../composeResources/drawable/compose-multiplatform.xml` (no references outside build/).
- Four placeholder `1+2==3` tests: `SharedLogicCommonTest.kt`, `SharedUICommonTest.kt`,
  `SharedLogicAndroidHostTest.kt` (keep sibling `SchemaSmokeTest`), `SharedLogicIOSTest.kt`.
- No-op `SqlDelightCountryStayRepository.updateConfidence` (:159-166) — callers still thread
  confidence through `updateStay` for nothing (`StayDetailViewModel.kt:336-345`).

### 4.18 androidApp screens movable to sharedUI (iOS prep) — BLOCKED on §5.1 (2026-07-24): moving screens into sharedUI is only worth the churn if the CMP-on-iOS route is chosen; if SwiftUI wins, these moves are wasted. Decide §5.1 first.
**Movable now:** `DiagnosticsScreen` + VM (only blocker: `SimpleDateFormat` → §4.9);
`VisaEditorScreen` (VM needs an interface for `VisaReminderTriggers`); `DayByDayEvidenceSection`
+ WeakDay pieces (pure Compose already).
**Movable after a picker/file abstraction:** `VisaDetailScreen`, `StayDetailScreen`,
`ShareReceiverScreen` (depend on `Uri`, `ActivityResultContracts`, `File`, `EvidenceFileStore`,
`ExifReader`). Seam: `interface EvidencePicker` + `interface EvidenceStore` (string paths) in
sharedLogic; thin Android wrapper composable keeps the launchers.
**Stay Android:** `PermissionOnboardingScreen`, `TrackingHealthScreen` (row layer can share),
`MapScreen` (MapLibre).

---

## 5. Architecture & framework fit

### 5.1 STRATEGIC — the iOS story is contradictory; decide now
`sharedUI/build.gradle.kts:10-27` declares only an `android {}` target — no iOS targets, no
`iosMain` — while `sharedLogic/build.gradle.kts:11-19` builds iOS frameworks and `iosApp/` is
the untouched template. CLAUDE.md plans "SwiftUI directly against the shared module," but the
repo has grown a Compose Multiplatform `sharedUI` with 7 screens + 7 ViewModels. Currently
paying CMP costs (JB mirror artifacts, beta lifecycle/navigation, alpha Material3) with no iOS
benefit, and the sharedUI/androidApp boundary has no enforceable rule (hence §5.2 drift).

- **Option A (reviewer-recommended): commit to CMP for iOS.** Add iOS targets to sharedUI, move
  platform-free VMs/screens/nav there (navigation already uses the CMP-compatible
  `org.jetbrains.androidx.navigation` artifacts). iOS becomes a thin Swift shell. Effort: medium.
- **Option B: commit to SwiftUI.** Fold sharedUI into androidApp (stable androidx Compose BOM,
  one less module) and move the VM/state layer into sharedLogic for Swift consumption. Effort: low.

Either is defensible; the halfway state is the worst of both.

### 5.2 The androidApp/viewmodel vs sharedUI/viewmodel split is accidental
Zero-Android-import VMs living in androidApp: `MapViewModel`, `DiagnosticsViewModel`,
`TrackingHealthViewModel`, `VisaEditorViewModel` (one interface-extraction away —
`VisaReminderTriggers`). Others (`SettingsViewModel`, `ShareReceiverViewModel`,
`StayDetailViewModel`, `VisaDetailViewModel`) couple to Android only via `android.net.Uri` in
signatures. `NomadTrackRoute.kt` is pure `@Serializable` data classes — trivially movable.
Side benefit: platform-free VMs are exactly what `sharedUI/commonTest` (currently one
placeholder file) should test.

### 5.3 Three hand-rolled SharedPreferences wrappers → `multiplatform-settings`
`preferences/AndroidUserPreferences.kt` (119 lines: 8× `MutableStateFlow` + manual mirror,
:56-103, implements the *shared* `UserPreferences` interface — iOS port would rewrite it all),
`tracking/TrackingPreferences.kt` (same pattern; stores doubles as strings :27-29),
`notifications/SharedPrefsVisaReminderStore.kt` (third prefs file). Manual mirroring also
desyncs on any external write (e.g. future settings restore).

**Recommended:** `com.russhwolf:multiplatform-settings` + `-coroutines` —
`getStringFlow()`/`getIntFlow()` gives observability free; ~30 declarative commonMain lines.
Alternative: DataStore KMP (`androidx.datastore:datastore-preferences-core`) — more official,
heavier for simple key-value.

### 5.4 StayDetailViewModel hand-rolls cache invalidation → add `observeById`
`viewmodel/StayDetailViewModel.kt:60-64` seeds a `MutableStateFlow` from one-shot `getById`,
then **seven** mutation methods manually refresh (`:192, 203, 237, 268, 294, 346`). The repo
already derives stays reactively — `observeById(id)` is one `.map` away
(`SqlDelightCountryStayRepository.kt:39-47`). Also fixes a real staleness bug: mutations from
other screens never refresh this one. Related: `deleteStay` (:306) reads
`state.value?.evidence` — stale/empty if `WhileSubscribed` timed out; derive evidence-to-delete
inside the mutation.

### 5.5 Evidence thumbnails: full-res decode for 56 dp → Coil 3
`evidence/EvidenceComponents.kt:109-114` — `BitmapFactory.decodeFile` of a 12-MP photo (~48 MB
bitmap), no `inSampleSize`, no cache; re-decoded on every lazy-list re-entry.
**Fix:** Coil 3 (`io.coil-kt.coil3:coil-compose`) — KMP-native (fits either §5.1 option),
sizes decodes to layout, memory/disk caches. `EvidenceThumbnail` becomes ~5 lines.

### 5.6 Koin: positional `get()` chains → constructor DSL
`di/AppModule.kt:55-56, 68-79` (`BackupBuilder(get()×5)`, `StayDetailViewModel(stayId, get()×8)`,
`ShareReceiverViewModel(get()×7)`); same in `ui/di/ViewModelModule.kt:13-19`. Use
`singleOf`/`factoryOf`/`viewModelOf` (Koin 4.1 supports `koin-core-viewmodel` in commonMain).
The 8–9-arg VMs sit at the loosened detekt threshold; the exif+geocode+filestore trio in
`addEvidence`/`addCrossingEvidence` (`StayDetailViewModel.kt:160-196, 250-272` — near-duplicate
blocks) wants an `IngestEvidence` use case, dropping three deps from the VM.

### 5.7 Version catalog hygiene
`gradle/libs.versions.toml`:
- **Unused:** all 6 `ktor-*` (:101-106), all 3 `supabase-*` (:109-111), `androidx-core-ktx`,
  `androidx-testExt-junit`, `androidx-espresso-core`, `androidx-appcompat`, `junit`;
  `turbine` declared but no test imports it. Re-add when Phase 4 starts.
- **Pre-release pins:** `material3 = 1.11.0-alpha07` (:11) — riskiest;
  `androidx-lifecycle = 2.11.0-beta01` (:25), `androidx-navigation = 2.9.0-beta03` (:26).
- **Release build** (`androidApp/build.gradle.kts:69-73`): `isMinifyEnabled = false`,
  debug signing — fine for sideload, must not survive to a Play upload.

### 5.8 Anti-patterns / smells
- Dead SDK branch: `MainActivity.kt:74-79` (`SDK_INT >= TIRAMISU` with unreachable fallback;
  minSdk 34 was chosen precisely to avoid this).
- `OnboardingViewModel` holds a `Context` and calls `LocationServices` directly
  (`OnboardingViewModel.kt:38-43`, `AppModule.kt:80`) → extract `CurrentLocationResolver`
  interface (as done for `TrackingController`).
- Sample seeding in a ViewModel `init` (`OverviewViewModel.kt:69-71`) — startup concern; move to
  `NomadTrackApplication.onCreate`.
- Mixed result conventions: callback `onResult: (Result<Unit>) -> Unit` threaded through VMs
  (`StaysViewModel.kt:54`, `OverviewViewModel.kt:81`, `StayDetailViewModel.kt:274+`) vs
  `SettingsViewModel`'s sealed `ExportStatus` StateFlow (:126-131). Pick the StateFlow style.
- `NomadTrackNavHost.kt` is 475 lines; `SettingsRoute` (:314-432) is a screen-controller living
  in the nav file + formatting helpers (:434-475). Deep-link string `"nomadtrack://share-receiver"`
  duplicated (`MainActivity.kt:82`, `NomadTrackNavHost.kt:272`). Inline fully-qualified
  references (`NomadTrackNavHost.kt:193-195`, `StayDetailViewModel.kt:223-226`,
  `OverviewViewModel.kt:391-413`).
- Detekt thresholds loosened (`LongMethod: 200`, `CyclomaticComplexMethod: 20`,
  `LongParameterList: 8`, `TooManyFunctions` off) — presumably to green-light the 985-line
  `StayDetailScreen.kt`; ratchet back after extractions.

### 5.9 Re-enable SQLDelight migration verification — RESOLVED differently (2026-07-24)
`sharedLogic/build.gradle.kts:74-81` — `verifyMigrations.set(false)` with 11 migration files.
§1.4 is exactly the class of bug verification catches; for an evidentiary-data app,
unverified migrations are the single biggest data-loss vector.

**Resolution**: the Gradle verify task is unfixable on Windows — it runs sqlite-jdbc in a
process-isolated worker whose scrubbed environment resolves `java.io.tmpdir` to the
unwritable `C:\WINDOWS`, so the native DLL never loads (sqldelight/sqldelight#5312; no fork
options exposed). Equivalent coverage now comes from `MigrationEquivalenceTest`
(androidHostTest): replays `1.sqm`..N over the git-recovered v1 schema and structurally
diffs tables/columns/indices/FKs against a fresh `Schema.create()` database. Runs in
`check`, cross-platform, mutation-tested.

### Kept as-is (deliberate)
Typed `@Serializable` routes + `composable<T>`/`toRoute<T>` — current best practice.
`LocationPermissionsState` hand-rolled but small and correct (better than deprecated
Accompanist; moko-permissions only pays off with CMP-on-iOS). `BackupManifest` is a properly
versioned, `@SerialName`-stable wire format. `GeoJsonCountryParser` — small, tested,
allocation-conscious; `spatialk-geojson` exists but isn't worth the swap. WorkManager and FGS
usage patterns are right.

---

## 6. UI/UX

### 6.1 Feedback, states & destructive-action safety (highest impact)
- **Evidence deletion is instant, unconfirmed, irreversible** — `StayDetailScreen.kt:314`
  (via `EvidenceComponents.kt:81-88`), `CrossingsSection.kt:254-257`,
  `VisaDetailScreen.kt:262`. Stay/visa deletes *do* confirm (`StayDetailScreen.kt:409-436`,
  `VisaDetailScreen.kt:156-180`) — evidence is the least-protected data despite being the
  product's core value. Fix: confirm, or soft-delete + undo snackbar (note: only SettingsScreen
  has a `SnackbarHost` at all, `SettingsScreen.kt:105`).
- **Save failures swallowed:** submit paths only close on success — `StaysScreen.kt:122-125`,
  `OverviewScreen.kt:232-235`; failure leaves the sheet open with no message. Thread
  `result.exceptionOrNull()?.message` into `AddStaySheet`'s existing `errorText` slot (:162-168).
- **Add-stay defaults fail validation out of the box:** `AddStaySheet.kt:75-78` — entry defaults
  today-noon, exit today-00:00; untouched Save trips "Exit must be on or after entry" (:178-180).
  Compare at date granularity.
- **Loading vs empty conflated by a 180 ms timer** (`StaysScreen.kt:36,83-99`,
  `VisasScreen.kt:83-101`) — slow emission flashes a false "No stays yet". Model
  `Loading | Empty | Content` explicitly (StayDetail already does the nullable-state version).
- **No error states** in Overview, Stats, CountryDetail, WeakDays.

### 6.2 Text & i18n — every screen string is hardcoded
`values/strings.xml` has only 13 notification/share strings; all screen text is Kotlin literals
(`OverviewScreen.kt:98,180,193,215,262-267,393-399`, ~40 in `SettingsScreen.kt` incl.
`monthName()` :308-322, `AddStaySheet.kt:118-190`, `PermissionOnboardingScreen.kt:79-123`,
dialogs in `StayDetailScreen.kt:412-434,630-644`). Hand-rolled English plurals
(`"day${if (count == 1) "" else "s"}"` — `OverviewScreen.kt:262,344`,
`CountryDetailScreen.kt:179`, `WeakDaysScreen.kt:149`) are untranslatable. Sentence-fragment
concatenation (`"in $name"` `OverviewScreen.kt:103`; `"since "` builder :422-425) breaks under
translation. **Fix:** CMP `composeResources` strings + plurals (or moko-resources) — grows more
expensive every commit; label-building inside ViewModels (`OverviewViewModel.kt:256-259`) must
move out too.

### 6.3 Information hierarchy
Strong Overview foundation (hero card, threshold-tinted StatCards warning at 0.8 / error at
0.95, tappable warning rows). Gaps:
- **Visa expiry never surfaces on Overview** — only a numeric badge on the Visas tab
  (`NomadTrackApp.kt:86,103-109`) and a notification. Reuse
  `BottomNavBadgesViewModel.visasExpiringSoon` for a banner card above the fold.
- Warning rows use alpha-blended `errorContainer.copy(alpha = 0.6f)`
  (`OverviewScreen.kt:250, 281-302`) — non-token colors, unverified dark-mode contrast.
- 183-day projection caption buries the actionable number in `labelMedium` 75 % alpha
  (`OverviewScreen.kt:495-499`, `StatCard.kt:65-69`) — promote days-remaining into the value
  line when ratio ≥ 0.8.
- Top bar `"in $name"` (`OverviewScreen.kt:99-107`) duplicates the hero card below it.

### 6.4 Accessibility
- **Emoji-as-icon everywhere, no semantics:** "⚠️"/"📡"/"📦" (`OverviewScreen.kt:259,285,295,389`),
  Settings row emojis (`SettingsScreen.kt:338,385,429,458`), TrackingHealth status
  (`TrackingHealthScreen.kt:91,108,120`), onboarding (`PermissionOnboardingScreen.kt:80-119`).
  TalkBack reads literal emoji names; no theme tinting. Swap for `Icon(..., contentDescription)`
  or `clearAndSetSemantics` merged rows. Flags (`SharedCountryFlag`,
  `SharedTransitionScopes.kt:49-62`) need `contentDescription = countryName`.
- **Unlabeled text-glyph buttons:** `Text("‹")` (`CountryDetailScreen.kt:59-64`), `Text("←")`
  (`WeakDaysScreen.kt:63-65`) vs the correct `Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")`
  (`StayDetailScreen.kt:145-147`); `Text("🌐")` map action (`StatsScreen.kt:66-73`);
  `Text("+")` FAB (`StaysScreen.kt:78-80`); `Text("×")` in a **28 dp** IconButton
  (`CrossingsSection.kt:254-257`) — under-target *and* unlabeled.
- **Sub-48 dp targets:** TrackingHealth "Fix" clickable Text (`TrackingHealthScreen.kt:269-277`
  → `TextButton`); crossing "tap to edit" 2 dp-padding text (`CrossingsSection.kt:186-195` →
  `AssistChip` with calendar icon).
- **Color-only encoding:** heatmap confidence bands (`DayByDayEvidenceSection.kt:112-135`) —
  add per-cell semantics (`"12 Mar — weak"`) + shape/border difference for LOW.

### 6.5 Consistency
- Three "tappable form field" implementations: shared `PickerField` (`PickerField.kt:30-79`,
  built to replace the ad-hoc pattern per its own doc) vs `FieldRow` (`AddStaySheet.kt:225-245`)
  vs `EditFieldRow` (`StayDetailScreen.kt:844-855`). Migrate both.
- Dialog vs bottom-sheet split for identical single-choice tasks: `OptionsBottomSheet` (visa
  type/tax-year/interval) vs `RadioOptionPickerDialog` (evidence type,
  `StayDetailScreen.kt:322-351`, `VisaDetailScreen.kt:182-194`) vs `AssistChip` grids
  (`ShareReceiverScreen.kt:289-323`). Standardize on the sheet; the share chips should be
  `FilterChip` (manually-overridden `AssistChip` colors :276-284,310-317 lose M3 selected
  semantics and announce wrongly).
- Date formats mixed on the same screen: raw `LocalDate.toString()` in `VisaLinkRow`
  (`StayDetailScreen.kt:569`), `MergeCandidateRow` (:687), crossings
  (`CrossingsSection.kt:181-185`), day-by-day (`DayByDayEvidenceSection.kt:158`),
  `AddStaySheet.kt:131,150` vs friendly `formatDayMonth` in lists. Route through
  `ui/util/DateFormatting.kt`.
- Settings is the only tab without a `LargeTopAppBar` (`SettingsScreen.kt:114-118`).
- `StayRow` LOW-confidence tint inset 16 dp — callers apply `.clickable().padding(16.dp)`
  before the row draws `background(rowBg)` (`StaysScreen.kt:106-110`, `StayRow.kt:33-42`);
  ripple spans full width, tint doesn't. Draw the highlight inside `StayRow` on the full-width
  container.
- FAB covers the last list row (`StaysScreen.kt:101-113`, same on Visas) — add
  `+ PaddingValues(bottom = 88.dp)` to contentPadding.

### 6.6 Theming
- No dynamic color (`NomadTrackTheme.kt:8-17`) — offer `dynamicLight/DarkColorScheme` behind an
  expect/actual flag.
- **Tertiary does "warning" duty with baseline pink:** `Color.kt:17-49` never defines
  `tertiaryContainer`, so it falls to M3 baseline (#FFD8E4 pink) — used semantically as warning
  in `StatCard.kt:38`, `OverviewScreen.kt:292-296, 456`, `VisaDetailScreen.kt:279`,
  `TrackingHealthScreen.kt:177-184`. Approaching 183 days renders *pink*. Define amber tertiary
  pairs (or a custom `warningContainer` CompositionLocal).
- Splash/window theme is pre-M3 and light-only (`themes.xml:3` —
  `Theme.Material.Light.NoActionBar`): white flash before Compose in dark mode;
  `splash_background` (#5664E0, `colors.xml:3`) has no dark variant. Use `Theme.SplashScreen` /
  DayNight + `values-night`.
- Map choropleth hardcodes hex (`MapScreen.kt:250-257`, fallback :242) — unthemed; light-gray
  glow in dark mode. Derive the ramp from `colorScheme` (machinery exists in `argbToCssColor`).
- Recurring `colorScheme.X.copy(alpha)` producing off-token colors (`OverviewScreen.kt:250,288`,
  `StayRow.kt:34`, `CrossingsSection.kt:141`, `ShareReceiverScreen.kt:479-480`,
  `StatCard.kt:51,68`) — prefer `surfaceContainerLow/High` tonal roles (currently unset in
  `Color.kt`).

### 6.7 Navigation UX
- **Stats and Map are hidden:** bottom nav = Today/Stays/Visas/Settings (`NomadTrackApp.kt:48-53`);
  Stats reachable only by tapping stat cards (`NomadTrackNavHost.kt:96-97` — nothing signals
  they navigate); Map behind an unlabeled 🌐 (`StatsScreen.kt:66-73`). On Stats no tab is
  selected — reads as a glitch. Options: 5th tab, or fold Stats into Overview + labeled Map action.
- Tab re-selection `popUpTo(Overview)` without `saveState` (`NomadTrackApp.kt:91-99`) —
  deliberate/documented, but scroll position loss on every switch; consider `restoreState`.
- Deep links for visa detail/editor and share receiver are wired correctly
  (`NomadTrackNavHost.kt:157-179,270-290`).

### 6.8 Missed M3 affordances
Swipe-to-dismiss on stay rows (delete currently = open → trash → confirm); `TooltipBox` on
icon-only actions (Split is cryptic — `StayDetailScreen.kt:150-159`); a Today-tab badge for
weak-days/gaps count; `Icons.Filled.CardMembership` for Visas is semantically odd. Already
right: M3 date pickers with the excellent exclude-covered-days `SelectableDates`
(`AddStaySheet.kt:257-262`); pull-to-refresh correctly absent (Flow-driven local DB).

### 6.9 Top 5 UI/UX priorities
1. Evidence-delete confirmation/undo. 2. Surface save failures + fix default-date validation
trap. 3. String-resource migration for German. 4. Expiring-visa warning on Overview.
5. Replace emoji/text-glyph buttons with labeled `Icon`s (one sweep fixes a11y + RTL + theming).

---

## 7. Feature roadmap ideas (bonus)

Verified absent before proposing: no hashing/tamper-evidence, no widgets/Wear, no calendar/.ics,
no flight/timezone-jump detection, no multi-jurisdiction counting conventions (all counting is
"any presence = a day" in `TimeZone.currentSystemDefault()`), no per-day ledger export, no
evidence photos in the PDF, no what-if simulation beyond Schengen re-entry dates.

1. **SHIPPED 2026-07-25 (plan 8, commits a614c6f/7b66a74/2c7d557 — chain covers canonical pings per UTC day; crossings/evidence deliberately unchained as user-editable interpretation).** **Tamper-evident integrity — hash-chained records + verifiable exports (S/M).** SHA-256
   chain over immutable events (pings, crossings, evidence at ingest); chain head in every
   backup manifest and on the PDF footer; "Verify" action in Diagnostics. Converts "my app says
   so" into "provably not edited after the fact." Supabase sync later gives free external
   timestamp anchoring. Modules: sharedLogic (new `IntegrityChain` usecase), schema migration,
   `StayPdfExporter`, backup, diagnostics.
2. **Jurisdiction rule packs — day-counting conventions + UK SRT / US SPT (M/L).** UK/Ireland
   count *midnights*; US SPT uses the weighted 3-year formula; treaties use arrival/departure
   exemptions. A `DayCountingConvention` (any-presence / midnight / arrival-exempt) on the
   counting core + 2–3 named rule packs as Stats cards. `taxYearWindow`/start-month plumbing
   already anticipates this. Pure commonMain; free on iOS.
3. **Per-jurisdiction tax-year report pack (M).** Day-by-day presence calendar (data exists via
   `calculateDayConfidence`), evidence appendix embedding EXIF-captioned photo thumbnails
   (files in `EvidenceFileStore`, EXIF parsed), methodology page stating convention +
   confidence bands. Pairs multiplicatively with #1 and #2.
4. **What-if trip planner (M).** "3 weeks Spain in Sep + 10 days Germany in Nov — do I break
   90/180? cross 183 in DE? does my visa cover it?" All three engines are pure functions over
   stay lists — append hypothetical stays, re-run, diff. The only *preventive* feature; new
   `SimulateTrips` usecase + Planner screen.
5. **Flight detection via timezone/gap heuristics (M).** Ping gap > N h + device-tz change or
   large geodesic jump → notification "Looks like you flew VIE→BKK on Jul 20 — confirm
   crossing?" One tap creates a `BorderCrossing(source=flight_inferred)`. Attacks the biggest
   weak-day source; builds on `NewCountryPromptCoordinator` + crossing-edit UI.
6. **Boarding-pass parsing in share intake — IATA BCBP (M).** ML Kit barcode scan of shared
   image/PDF, airports→countries, create crossing + attach evidence in one step. Dovetails
   with #5.
7. **Presence widget + status notification (S/M).** Glance widget: current country, day counts,
   tracking health — also the fastest way to notice the tracker silently died. Reuses
   TrackingHealth signals.
8. **Timezone-of-record day attribution (M — actually a bug fix, = §1.10).** Do *before* #1
   freezes hashes and before sync replicates data; schema surgery only gets more expensive.
9. **Bank/KYC address-history letter generator (S).** One-page formal statement (period,
   country, days, generated-on, verification hash from #1) on the existing exporter
   infrastructure — directly serves the "proof for banks" goal.
10. **Calendar integration (M).** (a) Export stays/crossings as .ics; (b) read flight-like
    calendar events as planned trips feeding #4 — (b) is what elevates it.
11. **Residency-certificate workflow tracker (S/M).** Dated document + expiry + evidence +
    reminders = the visa module's exact proven shape; clone-and-adapt.
12. **Encrypted off-device backup — WebDAV/Drive (S/M).** Auto-backup is local-SAF-only today;
    lost phone = lost history until Supabase sync (Phase 4). Encrypt the existing zip + upload
    on the existing worker schedule. Build minimal or skip if sync is imminent.

**Suggested build order:** 8 → 1 → 3 → 2 (data correctness, then trust, then the reports that
exploit both), with 4 as the parallel delight track; 5+6 form an "evidence automation" epic;
7/9/11 are cheap wins to slot between larger items.
