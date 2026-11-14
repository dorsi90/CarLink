# Building and releasing a GitHub fork on Windows

The updater for [dorsi90/CarLink](https://github.com/dorsi90/CarLink) uses the
public GitHub Releases API. Publish stable releases with both assets listed
below. The repository's Gradle properties already identify the update channel
and the public certificate.

## Build tools

Install JDK 25, set `JAVA_HOME`, and install the Android SDK packages listed in
[BUILDING.md](BUILDING.md) plus platform 34 (used by the DiAuto contract). Set `ANDROID_HOME`
to that SDK and open PowerShell in the repository root.

Use the existing PKCS#12 keystore for this fork. On the Windows build PC it
lives at `%LOCALAPPDATA%\CarLinkForkSigning\dorsi90-carlink.p12`, alongside
`password.xml`. The XML password is protected by Windows DPAPI and can be
read by the same Windows user on the same computer. For a portable backup,
keep the keystore and recover its password through that user account into a
password manager. Do not regenerate the key for an existing release channel.

For a new fork only, generate a separate key with the JDK's `keytool`.

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore C:\Keys\carlink-fork.p12 -storetype PKCS12 -alias carlink -keyalg RSA -keysize 3072 -validity 10000
& "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore C:\Keys\carlink-fork.p12 -alias carlink
```

Create the keystore directory first. The second command shows the public
certificate SHA‑256. Configure these Gradle properties for every build of the
fork, for example in the user's Gradle properties. Use the repository's exact
capitalization and choose a permanent application ID distinct from
`com.carlink.app`.

```properties
carlink.releaseRepo=YOUR_GITHUB_USERNAME/CarLink
carlink.applicationId=io.github.your_github_username.carlink
carlink.releaseCertSha256=YOUR_CERTIFICATE_SHA256
```

Use only letters, digits and underscores in the username segment of the
Android application ID, and start the segment with a letter. The fingerprint
may contain colons. These three values are public and may also be saved in the
fork's `gradle.properties`. Keep the keystore passwords out of Gradle
properties tracked in Git.

## Build and verify

In the Windows account that owns the existing keystore, load the signing
variables in PowerShell before running Gradle:

```powershell
$keys = Join-Path $env:LOCALAPPDATA 'CarLinkForkSigning'
$env:ANDROID_KEYSTORE_PATH = Join-Path $keys 'dorsi90-carlink.p12'
$env:ANDROID_KEY_ALIAS = 'carlink'
$secret = Import-Clixml -LiteralPath (Join-Path $keys 'password.xml')
$env:ANDROID_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
$env:ANDROID_KEY_PASSWORD = $env:ANDROID_KEYSTORE_PASSWORD
```

Close that shell after building to discard the environment variables.
An ordinary source build
does Android Auto without any accessory files. CarPlay requires additional
authentication material, so release notes for this build should describe it
as an Android Auto build.

```powershell
python scripts/resource_collisions.py --check
.\gradlew.bat :app:testDebugUnitTest :carlink-core:testDebugUnitTest :androidauto:testGithubDebugUnitTest
.\gradlew.bat :app:assembleRelease
```

Set the version in `app/build.gradle.kts` before each build. It must increase
with each release. From the SDK's Build Tools, use `apksigner verify
--min-sdk-version 27 --print-certs` and `aapt2 dump badging` on the release
APK in `app/build/outputs/apk/release/`. Check the package, version, signing
fingerprint, and the presence of `armeabi-v7a` for the SC7731E. Stop if any
check fails.

## Publish and verify updates

Push the tested source commit to your fork. For the first release, publish
tag `v1.0.17` on that commit and upload `CarLink-1.0.17.apk` and
`CarLink-1.0.17.apk.sha256`. The checksum file can contain just the hex
digest from `Get-FileHash -Algorithm SHA256` of the final, signed APK. Use the
same naming pattern for later versions. The upstream `scripts/release.sh`
is for the upstream release key and CarPlay-enabled build.

Install the first signed fork APK manually. The distinct ID gives it its own
settings. Run only one projection receiver at a time during testing. For the
first update test, publish a higher version with the same signing key and
tap Settings > About > Verifica aggiornamenti with the projection idle.
The app contacts GitHub only when the driver presses that button. CarLink verifies the hash, package, version and
signer before installing, and Android can ask the user to confirm.
