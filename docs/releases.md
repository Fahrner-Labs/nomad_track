---
title: Release runbook
summary: How to cut and publish an Android release — tag on main, then dispatch the lane with that tag (DiveHub ADR 0081 model).
status: living
date: 2026-12-11
---

# Release runbook

Releases are **dispatch-triggered**, following DiveHub's model adopted in
[ADR 0004](decisions/0004-releases-follow-divehub.md): a tag push alone starts no workflow run. The tag is still the
only release input, and the lane's `verify` job proves it matches the grammar, exists, and points at a commit on
`main` before anything is built or published.

The lane is one job graph — `verify` → build (APK and AAB, signature checked) → `publish` — and every publish step is
idempotent. Re-dispatching the same tag is the repair path.

## Before tagging

- The owner merged the pull request; releases are cut only on `main`.
- `check` on the merge commit is green.
- The release notes are ready: `--generate-notes` is the changelog, plus a hand-written **Upgrade** section when an
  upgrade needs a note.

## Cutting a release

Tags: `android-vX.Y.Z`, or `android-vX.Y.Z-rcN` for a release candidate (`N` is 1–8; 9 is the final release's
sentinel). The `android-` prefix keeps app releases independent of any other lane.

```sh
git fetch origin main
git tag android-v0.1.0-rc1 origin/main        # or android-v0.1.0 for the final release
git push origin android-v0.1.0-rc1
gh workflow run android-release.yml -f version=android-v0.1.0-rc1
```

In the UI: **Actions → android release → Run workflow → version = the tag**.

`verify` rejects an invalid tag, a tag that does not exist, a commit that is not an ancestor of `origin/main`, or an
rc whose final release tag already exists. Those are guard rails, not something to bypass.

The build job decodes the keystore from the `ANDROID_RELEASE_KEYSTORE_BASE64` secret into `$RUNNER_TEMP` (mode 077),
reads the other three secrets from the environment, and runs `assembleRelease` **and** `bundleRelease`. Both
artefacts report the tag's version. `apksigner` checks the APK's v2+ signature; a build that fell back to the debug
key would fail here.

`publish` attaches the release-signed **APK** and the **AAB** to the GitHub Release as
`NomadTrack-<versionName>.apk` and `NomadTrack-<versionName>.aab` (`android-v0.1.0-rc1` publishes
`NomadTrack-0.1.0-rc1.apk` / `.aab`). An rc is a non-latest prerelease; a stable tag is latest.

## Versioning

`versionName` is the tag without `android-v` (`android-v0.1.0-rc1` → `0.1.0-rc1`). `versionCode` is
`major*100000 + minor*1000 + patch*10 + (rc ? rcN : 9)` (DiveHub ADR 0077 D5), so an rc → final rises monotonically.
The grammar and formula live in `buildSrc` (`AndroidVersion`) with unit tests; `androidApp` takes the version from
the `-PandroidReleaseTag` the lane passes. A local build that names no tag reports `0.1.0-dev` / `1`.

**The scheme changed.** Before this lane the app hard-coded `1.0.0` with `major*1_000_000 + minor*1_000 + patch`
(versionCode `1_000_000`). No release — GitHub or Play — was ever published with it, so the new scheme's first code
(`android-v0.1.0` → `1009`) does not break monotonicity. Play accepts an upload only when its versionCode is higher
than every previously uploaded build; never go back to the old formula.

## Signing

Release builds read four environment variables and fall back to nothing: if any is missing, `preReleaseBuild` fails
with `release signing env vars not set` instead of signing with the debug key.

| Variable | Value |
|---|---|
| `ANDROID_RELEASE_KEYSTORE_PATH` | Absolute path of the JKS keystore |
| `ANDROID_RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_RELEASE_KEY_ALIAS` | Key alias |
| `ANDROID_RELEASE_KEY_PASSWORD` | Key password |

In CI they come from the GitHub Actions secrets `ANDROID_RELEASE_KEYSTORE_BASE64` (the JKS, base64-encoded),
`ANDROID_RELEASE_KEYSTORE_PASSWORD`, `ANDROID_RELEASE_KEY_ALIAS` and `ANDROID_RELEASE_KEY_PASSWORD`.

NomadTrack has its **own** upload key, not shared with DiveHub. The owner generates it as a dedicated self-managed,
exportable JKS and keeps an encrypted cold backup in the password manager before the first release tag. It stays
PEPK-compatible so it can become the Play App Signing upload key later, which keeps the signing identity and avoids
reinstalls. Agents never handle the real key or its secrets.

To check the release build locally, use a throwaway keystore outside the tree — never the release key:

```sh
keytool -genkeypair -keystore /tmp/throwaway.jks -storepass throwaway -keypass throwaway \
  -alias throwaway -keyalg RSA -keysize 2048 -validity 1 -dname 'CN=throwaway'
ANDROID_RELEASE_KEYSTORE_PATH=/tmp/throwaway.jks ANDROID_RELEASE_KEYSTORE_PASSWORD=throwaway \
ANDROID_RELEASE_KEY_PASSWORD=throwaway ANDROID_RELEASE_KEY_ALIAS=throwaway \
  ./gradlew :androidApp:assembleRelease :androidApp:bundleRelease -PandroidReleaseTag=android-v0.1.0-rc1
```

## Android Play upload

There is **no automatic Play upload**. The owner uploads the published AAB by hand after a green publish run. A Play
move needs the app created in Play Console, a Google Payments merchant account (the app is a one-time purchase) and a
privacy-policy URL.

## Watching and repairing

```sh
gh run list --workflow android-release.yml --limit 5
gh run watch <run-id>
```

- A failed run publishes nothing before `publish`; fix the cause, then dispatch the same tag again.
- A crash during `publish` is repaired the same way: the GitHub Release is edited and its assets replaced, not
  recreated.
- Do not delete and re-push a release tag to "retry": the tag is the release identity. Dispatch it again.

## Publishing is not deploying

Merging, uploading to Google Play and announcing a release are the owner's steps. This runbook ends at a green
publish run and a GitHub Release for the tag.
