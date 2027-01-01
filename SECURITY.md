# Security policy

How to report a security problem in CarLink, and what is known and intended about the app's
security.

## Supported versions

Only the latest release on [GitHub Releases](https://github.com/dorsi90/CarLink/releases/latest)
gets fixes. The in-app updater offers new releases to installed copies when the driver checks manually.

## Reporting a vulnerability

Please do not open a public issue for a security problem. Report it privately through GitHub:
**Security › Report a vulnerability** on this repository
([direct link](https://github.com/dorsi90/CarLink/security/advisories/new)). If that is not
available, open an issue that asks for a private contact, without any details.

Include the CarLink version, the device and Android version, what an attacker can do and the
steps to reproduce. Do not include Wi-Fi or hotspot passwords or other personal data.

This is a volunteer project: reports are answered as time allows, and fixes ship as a new
release.

## Known and intended

- **The CarPlay accessory identity is extractable by design.** As in DiPlay's releases, the
  release APK bundles an experimental accessory identity recovered from public Carlinkit
  firmware, including its private key. Anyone with the APK can extract it. It is not a secret,
  and a report that it can be extracted is not a vulnerability. Builds from source contain no
  identity ([docs/BUILDING.md](docs/BUILDING.md#carplay-authentication-files-not-in-git)).
- **Updates are verified before they are installed.** The updater only runs in the release
  package `io.github.dorsi90.carlink` signed with the fork's key, and installs a download only when
  its SHA-256 matches the one GitHub gives for the file (or the release's `.sha256` file), it is
  `io.github.dorsi90.carlink` with a higher version, and its only signer is the pinned certificate
  ([docs/FORK_RELEASE.md](docs/FORK_RELEASE.md)). A way around any of these checks is a
  vulnerability.
- **The release signing key** belongs to the fork maintainer. Its certificate SHA-256 is
  `B0:80:27:57:43:2A:A4:73:37:86:EB:16:4A:57:42:21:18:C2:32:DF:3A:27:2D:22:D0:F8:E3:0C:52:84:BA:AA`.
  An APK signed with another key is not an official fork build.
- **The connection log** hides phone addresses, but it describes your devices and networks. Look
  through it before you post it publicly.
- **GitHub issues are public.** Review any shared log and remove private information before
  attaching it to an issue.
