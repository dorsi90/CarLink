# Releasing the dorsi90 fork

The Android package is `io.github.dorsi90.carlink`. `gradle.properties` pins the update source to
`dorsi90/CarLink` and the release certificate SHA-256 to
`b0802757432aa4733786eb164a57422118c232df3a272d22d0f8e30c5284baaa`.
Keep that signing key for every update: Android cannot install an APK signed with another key
over an existing installation.

For a new release, increase `versionName` in `app/build.gradle.kts`, add a changelog entry,
then build `:app:assembleRelease` with the signing environment variables described in
`app/build.gradle.kts`. Verify the APK package, version code, certificate and SHA-256. Commit
and push the source to `main` before publishing the matching APK and `.sha256` file as a GitHub
release with tag `vX.Y.Z` in `dorsi90/CarLink`.

The app checks for updates only when **Settings › About › Check for updates** is tapped.
**Include Beta versions** switches the manual check from GitHub's `releases/latest` endpoint
to the published release list, which includes pre-releases. Drafts are invisible to the app.
The latest Beta version shown beneath the switch is filled by that manual check; the switch
does not start a network request.
While a manual update check or installation is open, new automatic phone connections wait;
an existing projection continues until the driver disconnects it.
