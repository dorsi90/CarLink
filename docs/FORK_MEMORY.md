# Fork maintenance memory

Last sync check: 2026-12-21. This file records how far this fork (`dorsi90/CarLink`) has been
aligned with its upstream projects, so a future session can continue from here instead of
guessing. Update this file after every sync together with `docs/VENDOR_CHANGES.md`,
`CHANGELOG.md` and the engine revisions in `.claude/skills/carlink-dev/SKILL.md`.

## Upstream revisions integrated

| Project | Remote | Revision integrated | Date of revision | How it arrived |
|---|---|---|---|---|
| Original CarLink | https://github.com/F-e-n-y-x/CarLink | `6cc1d4ed06d686dbf0534de154701dde8e36bc3a` (`6cc1d4ed`, merge PR #170) | 2026-12-20 | Merged into the fork by `4d66d944979a9df9817c12c60421d21037308180` ("Merge original CarLink through 6cc1d4ed"); the previous sync point was `725b24e9724d86c7c264b8238209024e1e3f215f` (merge commit `6f37d841`, Release 1.0.22). |
| DiPlay engine (`vendor/diplay`) | https://github.com/shihabal3amri/DiPlay | `573c049d2a05d1908c8dbfdce2c16508c2a9ab75` (`573c049d`) | 2026-12-21 | Updated from the revision original CarLink had recorded, `476e3115daad4727d9c1049a735e3f822841b535` (`476e3115`, tree-equivalent to rewritten `bf1238ee`), with `git apply -3 --directory=vendor/diplay`; commit `398964e6e2b2a06da1eff5370fc370a8b64e1f0e`. Previous fork record was `615b32ce0` (0.2.22). |
| DiAuto engine (`vendor/diauto`) | https://github.com/shihabal3amri/DiAuto | `e11553c9143ea4b63a3edfe9f2b717635fd22fac` (`e11553c91`) | 2026-11-23 | Arrived with the original CarLink merge; the fork's earlier `63bc18f7a` sync and its local CarLink hooks were preserved on top. Latest remote `main` checked on 2026-12-21 is still `e11553c9`. |

Original CarLink's own `vendor/diplay` is still at `476e3115`; this fork intentionally carries the
newer `573c049d` (per `AGENTS.md`: integrate engine updates even when original CarLink uses an
older revision). Its CarLink hooks were kept through the 3-way merge; the only conflict was
`DiPlaySessionService.kt`, resolved by keeping `CarPlayHostIntegration.appName` for the
notification title while taking upstream's localized notification text and channel name.

## Previous fork baseline (before this sync)

- `a7cae315` — Release CarLink 1.0.23 (2026-11-22).
- Original CarLink had been merged through `725b24e9` in `6f37d841` (Release 1.0.22).
- DiAuto had been synced to `63bc18f7a` with local diagnostic changes; DiPlay recorded `615b32ce0`.
- `a7cae315` already carried: Italian UI (`values-it`), manual updates from `dorsi90/CarLink` with
  "Include Beta versions" and the update hold, diagnostics capture opt-in/cleanup, wireless drop
  trace, and removal of the GitHub issue-report button/code/screenshots.

## Fork-specific behaviour that must stay

- Application id `io.github.dorsi90.carlink` (`gradle.properties`, `app/build.gradle.kts`), debug
  suffix `.hudtest`, release repo `dorsi90/CarLink`, pinned fork certificate, release guard checks.
- Updates are manual only (Settings > About), pinned to the fork repository, with Include Beta
  versions/latest-beta label, `holdAutomaticStartsForUpdate`, `UpdateController.show()`, manual
  install button and no automatic checks or ignored-version preferences.
- No GitHub issue report feature: no `GitHubIssueReport`, `IssueReporter`, `ReportProblem` /
  `rememberReportProblem` / `ReportQrDialog` / `ReportButton`, no report screenshots or strings;
  bug reports use Share log and `https://github.com/dorsi90/CarLink/issues`.
- Italian UI: `localeFilters` is `en,it`, every English `values/*.xml` with `<string>`/`<plurals>`
  has a same-key `values-it` file (including `carlink_engine_overrides.xml` and
  `carlink_engine_theme.xml`); run `python scripts/check_italian.py`.
- Diagnostics capture is opt-in, with the clear-data dialog; DiAuto/DiPlay capture hooks
  (`ConnectionLogCapture`, `connectionLogsEnabled`, `canCapture(afterClose)`) must remain.
- Fork engine hooks/features: `WirelessDropTrace`, `WheelMediaLearning`, DiAuto
  `SKIPPED_BY_HOST` / `manualPoke(address, userAsked)` / `EXTRA_USER_REQUESTED_POKE`, listener
  generation/lock guards in `NativeAaHandshakeManager`, fork `AapProjectionActivity`/window-shape
  behaviour (now aligned with upstream's newer implementation), DiPlay app-name/connection-log
  hooks, P2P channel selection, fork docs (`AGENTS.md`, `docs/FORK_*.md`, this file).
- Existing uncommitted user docs in the `main` worktree (`docs/README.md` extra row and the two
  `docs/*.zh-CN.md` quick-reference files) are user changes: do not lose them when fast-forwarding
  `main` or switching worktrees.

## Checks run for this sync

- `python scripts/resource_collisions.py --check` — passed (76 reviewed collisions, 0 unreviewed).
- `python scripts/check_italian.py` — passed (1262 resources checked).
- Unit suites (`.\gradlew.bat :app:testDebugUnitTest :carlink-core:testDebugUnitTest
  :androidauto:testGithubDebugUnitTest :carplay-common:testDebugUnitTest
  :carplay-shared:testDebugUnitTest`):
  - `app` 217 tests, 0 failed; `carlink-core` 718 tests, 0 failed; `androidauto` 1074 tests, 0 failed.
  - `carplay-common`: the classes touched or related to this sync pass (`AppLocaleTest`,
    `CarPlayBonjourDualStackTest`, `ConnectionFailureGuidanceTest`, `CarHotspotFallbackTest`,
    `ReportEvidenceRedactionTest`, `SettingsTranslationsTest`, `CarPlayHostCutoutModeTest`,
    `NavigationWidgetDistanceTest`, `FrenchTranslationsTest`). The full `carplay-common` suite
    exceeds the 10-minute command window on this PC because Robolectric is slow; the class that was
    still running, `WifiP2pGroupManagerTest`, was checked alone and passes (39 tests, 0 failed,
    about 109 s), so it was not a hang. Rerun the full suite with extra time when needed.
  - `carplay-shared`: 2617 tests, 4 failed, 2 skipped — the 3 `AmbientWorkerOwnerLockSymlinkTest`
    cases (Windows cannot create symlinks without Developer Mode/privilege) and the
    timing/loopback flaky `AirPlayAcceptLimitsTest.idleConnectionsFromOneAddressAreCapped` (it had
    passed in an earlier run on the same code). `CarHotspotTetheringTest` was timing-flaky once
    and passed on rerun; the changed `ManualHotspot*` and `BydAmapAdapter` tests pass.
- Known Windows-only environment failures: `carplay-shared` `AmbientWorkerOwnerLockSymlinkTest`
  (3 tests) cannot create symbolic links without Windows Developer Mode/privilege;
  `ManualInstallIntentTest.opensTheApkWithTheViewIntentOnAContentUri` is skipped on Windows
  because AndroidX FileProvider path matching uses `/`.
- Build check (2026-12-21): `:app:assembleDebug` passed; `:app:assembleRelease` signed with the
  fork keystore also passed (`app/build/outputs/apk/release/app-release.apk`, 13.9 MB, after
  R8/`lintVitalRelease`). Use the env variables in `docs/FORK_RELEASE.md` when rebuilding it.

## Tests still to do on the real stereo/tablet

The emulator and unit tests cannot prove connection changes. On the user's head unit/tablet verify
USB and wireless CarPlay and Android Auto, the fork's manual update flow, Diagnostics capture
toggle/clear/share, steering-wheel learning, and the new upstream features (new setup flow,
failure screens, battery sharing if used). Record what was and was not verified.

- **Android Auto restart on Monday 7 December (log analysis done 2026-12-22)**: raw logs were
  pulled from the radio to `dist/vehicle-logs-2026-12-07/raw/` (ignored by git; `previous.log`,
  `current.log`, `carlink.log`, `wireless-trace.log`). The session started 08:50:27 on Wi-Fi Direct
  and was fine until about 09:21, when the inbound link began going quiet for stretches: 09:21:56
  and 09:22:26 `AapTransport: inbound link quiet` (4.3 s dead in 30 s, 14%; FPS fell from ~29 to
  14–17), further dips at 09:32 and 09:36 (8–15 FPS), 09:40:57 a 7.4 s gap with 0 FPS, then
  09:42:34 3 quiet periods in 37 s (16.1 s dead, 43%, longest 8.0 s). At 09:43:14 the picture had
  been idle 13.4 s and the link silent 12.0 s, so DiAuto declared the connection lost; at
  09:43:17.962 `AapRead` timed out on the header after 15 s and CarLink stopped/reconnected. There
  was no user exit (`userExit=false`), no Bluetooth-off or CarLink error: it was a stalled Wi-Fi
  Direct data stream, not an app crash. Reconnects at 09:43:34 and 09:46:24 were followed by more
  timeouts (09:46:05 header, 09:46:43 body). App logs cannot say why the Wi-Fi Direct link degraded
  (RF/interference, phone Wi-Fi power saving or head-unit Wi-Fi chip); that needs phone-side Wi-Fi
  logs or head-unit Wi-Fi driver/RSSI logs. The downloaded logs are enough to continue on the PC
  without the radio.
- **Rear camera delay in reverse (not CarLink; user confirmed 2026-12-22)**: when reverse gear is
  engaged, the head unit itself takes several seconds to show the rear camera, independently of
  CarLink. CarLink does not handle reverse gear or the camera, so it cannot speed this up. To
  narrow it down on the head unit/camera: separate camera start/lock time (black screen immediately,
  image later: camera powered from the reverse lamp, format/AHD-CVBS mismatch) from reverse trigger
  or video switch time (projection stays up before switching: CAN adapter setting, direct reverse
  wire vs CAN, MCU/firmware, head-unit "reverse camera delay/type" setting); keeping the camera
  powered from ACC via a relay is the usual workaround when the camera boot is the delay.

## How to continue next time

1. Fetch and compare the three upstream `main` branches:
   `git fetch upstream main`, `git log --oneline HEAD..upstream/main`, and
   `git ls-remote https://github.com/shihabal3amri/DiAuto.git refs/heads/main` /
   `.../DiPlay.git refs/heads/main`.
2. Merge original CarLink (`git merge upstream/main`), resolving conflicts by preserving every
   invariant above; run `check_italian.py`, the unit suites and a build.
3. Update `vendor/diplay` with the diff from the recorded DiPlay revision in
   `docs/VENDOR_CHANGES.md` (`git apply -3 --directory=vendor/diplay`), and likewise DiAuto from
   its recorded revision when it advances; keep fork hooks and update `docs/VENDOR_CHANGES.md`.
4. Update the table above, `CHANGELOG.md`, `.claude/skills/carlink-dev/SKILL.md` engine revisions,
   and this file. Do not commit auth files or release keys; do not lose the user's uncommitted
   docs in `CarLink-fork`.
