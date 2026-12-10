# NomadTrack

NomadTrack records which country you were in on which day, automatically and offline, so you can prove it to tax
authorities and banks. It is built for perpetual travellers and digital nomads who need to track 183-day rules, the
Schengen 90/180 limit, visas and their travel documents.

- **Automatic:** a battery-friendly background service and geofences, no manual trip entry.
- **Offline:** reverse geocoding against bundled country boundaries; works in flight mode and while roaming.
- **Evidence:** attach boarding passes, passport stamps and receipts to the days they prove; export CSV and PDF.
- **Android first**, iOS later (Kotlin Multiplatform).

## Privacy

NomadTrack produces a detailed record of where you have been. That data stays on your device: there is no account,
no analytics and no server. Sync and backup to a server, when they exist, are opt-in. Backups you export are files
you control; treat them as sensitive.

## Building

Requires JDK 21 and the Android SDK.

```sh
sh scripts/agent-setup.sh     # once per clone: git hooks, local.properties
./gradlew gate                # full check of every module + debug build
./gradlew :androidApp:assembleDebug
```

See [docs/development.md](docs/development.md). The project's documentation starts at [docs/index.md](docs/index.md);
rules for contributors and AI agents are in [AGENTS.md](AGENTS.md) and [CONTRIBUTING.md](CONTRIBUTING.md).

## License

NomadTrack is free software under the [GNU Affero General Public License v3.0](LICENSE). Contributions require
signing the [Contributor License Agreement](CLA.md).

## Trademark

The name "NomadTrack", its logo and app icon are not licensed under the AGPL. You may build, modify and redistribute
the code under the license, but a fork or redistributed build must use a different name and icon and must not suggest
it is the official app. The official app is published only by Fahrner Labs.

## Security

Please report vulnerabilities privately; see [SECURITY.md](SECURITY.md).
