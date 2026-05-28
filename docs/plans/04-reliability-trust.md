# Batch 4 — Reliability & Trust

**Goal:** prevent data loss; make the user confident that their evidence is safe.

## Items

### 11. Backup status on Overview ✅ DONE
A subtle row reminding the user when they last backed up.

- **Data**: extend `UserPreferences` with `lastBackupAt: Instant?`. `BackupController.exportTo(...)` writes this on success.
- **UI**: small status row on `OverviewScreen` (below Schengen/183 row or at the bottom). Color-coded:
  - Never backed up: red — "Back up your data".
  - < 7 days: muted — "Last backup: 3 d ago".
  - 7–30 days: yellow — "Last backup: 12 d ago — back up soon".
  - > 30 days: red — "Last backup: 47 d ago".
  - Tap → existing backup flow.
- **Files**:
  - sharedLogic: `UserPreferences.kt` adds prop.
  - androidApp: `AndroidUserPreferences.kt`, `BackupController.kt` writes on success.
  - sharedUI: `OverviewUiState.kt` adds field, `OverviewScreen.kt` adds row, `OverviewViewModel.kt` wires it.
- **Open Q**: thresholds — keep above defaults, or expose as a setting? Lean defaults; almost no user will care to tune.

### 12. Periodic auto-backup ✅ DONE
A WorkManager job that writes a backup file to a user-chosen folder on a schedule.

- **Tech**: `androidx.work.PeriodicWorkRequest` (WorkManager already in dependencies). User picks a folder via SAF (`ActivityResultContracts.OpenDocumentTree`) → persistable URI permission → worker writes there.
- **Settings**:
  - Toggle: Auto-backup on/off.
  - Frequency picker: daily / weekly / monthly (default weekly).
  - Destination folder chooser (shows current selection).
- **Job behavior**:
  - Skip if no new stays since last successful backup.
  - On failure, log + retry per WorkManager defaults; surface failure state on the backup status row from #11.
- **Files**:
  - androidApp: new `notifications/AutoBackupWorker.kt`, settings UI in `SettingsScreen.kt` + `SettingsViewModel.kt`.
  - sharedLogic: `UserPreferences.kt` adds `autoBackupEnabled`, `autoBackupIntervalDays`, `autoBackupFolderUri`.
  - `NomadTrackApplication.kt` schedules the worker on start when enabled.
- **Open Q**: encryption at rest — `BackupBuilder` produces what format? If plaintext JSON, consider an opt-in passphrase that encrypts the file. Plaintext is fine for v1 if the user picks a cloud-synced folder they already trust.
- **Open Q**: handle SAF permission revocation — when the chosen folder URI no longer grants write, surface in #11's status row.

## Recommended in-batch order

1. **#11 (status row)** — small, fast, immediately useful. Surfaces the risk before fixing it.
2. **#12 (auto-backup)** — the real fix; benefits from #11 already wired for status surfacing.

## Cross-cutting concerns

- Existing `BackupController` is a clean seam — both items hook off success/failure callbacks there.
- This batch is the natural lead-in to Phase 4 of the roadmap (Supabase sync). Keep local-first behavior the default — sync is the upgrade path, not a replacement.
