# Security policy

NomadTrack stores a detailed history of where its user has been, together with personal documents (passports,
visas) and evidence photos. We take reports seriously and appreciate responsible disclosure.

## Reporting a vulnerability

Please **do not open a public issue** for a security problem. Report it privately through GitHub's private
vulnerability reporting:

<https://github.com/Fahrner-Labs/nomad_track/security/advisories/new>

Include, as far as you can:

- the app version and the Android version and device;
- the steps to reproduce, or a proof of concept;
- the impact you see, and any suggested fix.

## What to expect

- We aim to acknowledge a report within **five business days** and to keep you informed while we investigate.
- We will confirm the issue, prepare a fix and credit you in the release notes unless you prefer to stay anonymous.
- Please give us time to release a fix before publishing details, and keep the report private until then.
- We do not run a paid bounty programme.

## What counts

Especially welcome: ways to read NomadTrack's data from another app, data leaving the device without the user's
opt-in, weaknesses in the app lock, in exported backups or in the tamper-evidence of the location record.

## Supported versions

Security fixes go into the latest release only.

## Out of scope

- A device that is rooted, has a compromised OS, or is unlocked and in an attacker's hands.
- Vulnerabilities in third-party libraries — report them upstream; tell us if NomadTrack needs to pin or upgrade.
- Unofficial builds or forks distributed by others.
