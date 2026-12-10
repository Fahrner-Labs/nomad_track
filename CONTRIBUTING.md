# Contributing

Thanks for helping. NomadTrack is free software under the [GNU Affero General Public License v3.0](LICENSE). Read
[AGENTS.md](AGENTS.md) and start at [docs/index.md](docs/index.md) for how the repository is organised.

## Contributor License Agreement (CLA)

Before a pull request from an outside contributor can be merged, its author signs the
[NomadTrack Contributor License Agreement](CLA.md). The CLA lets Fahrner Labs distribute your contribution under the
AGPL and under other licenses (for example the builds published in app stores), while you keep the copyright.

Signing is one comment on your first pull request: the CLA check posts instructions and records the signature. You
sign once; it covers later contributions.

## Pull requests

- One task is one branch and one pull request. The owner reviews and merges every pull request.
- Tests first. Run `./gradlew gate` before a commit (the pre-commit hook does this after
  `sh scripts/agent-setup.sh`); CI runs the same gate on every pull request. `gate` is the full
  `./gradlew check` of every module plus the debug build. Fix what Detekt reports; never grow a
  baseline or raise a threshold.
- Changes to `docs/decisions/**`, `LICENSE`, `CLA.md`, database migrations (`*.sqm`), table definitions (`*.sq`) and
  release signing need the owner's explicit approval ([CODEOWNERS](.github/CODEOWNERS)).
- New dependencies must be compatible with the AGPL-3.0 and with distribution in app stores.
- Never include real personal data (locations, documents, names) in tests, fixtures or screenshots.
