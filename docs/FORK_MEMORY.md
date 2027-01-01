# Fork maintenance memory

Last sync check: 2026-12-31. This file records how far this fork (`dorsi90/CarLink`) has been
aligned with its upstream projects, so a future session can continue from here instead of
guessing. Update this file after every sync together with `docs/VENDOR_CHANGES.md`,
`CHANGELOG.md` and the engine revisions in `.claude/skills/carlink-dev/SKILL.md`.

## Upstream revisions integrated

| Project | Remote | Revision integrated | Date of revision | How it arrived |
|---|---|---|---|---|
| Original CarLink | https://github.com/F-e-n-y-x/CarLink | `10403a3c1a28db76b448c3a57eb7416e29b1a0b3` (`10403a3c1`, merge PR #138, tag `test-2026-12-31`) | 2026-12-31 | Merged into the fork on branch `sync/upstream-2026-12-31` (merge of `upstream/main` into `d82e9ea6`, Release CarLink 1.0.25). Previous sync point was `6cc1d4ed` (merge `4d66d9449`, 2026-12-20); this merge brought upstream 1.0.19 through 1.1.2 and unreleased work. |
| DiPlay engine (`vendor/diplay`) | https://github.com/shihabal3amri/DiPlay | `573c049d2a05d1908c8dbfdce2c16508c2a9ab75` (`573c049d`) | 2026-12-21 | Fork update `398964e6e`; the 2026-12-31 merge combined it with upstream CarLink's own vendored DiPlay changes through `10403a3c1` (manual ports #1400, #1429, #1468, #1501 hotspot restart and others; see `docs/VENDOR_CHANGES.md`). Previous fork record was `615b32ce0` (0.2.22). |
| DiAuto engine (`vendor/diauto`) | https://github.com/shihabal3amri/DiAuto | `e11553c91` (`e11553c91`) | 2026-11-23 | Fork base plus upstream CarLink's own vendored DiAuto changes through `10403a3c1` merged on 2026-12-31; the fork's CarLink hooks were preserved on top. Latest remote `main` checked on 2026-12-21 was still `e11553c9`. |

A 2026-12-31 merge note: the vendored DiPlay tree is now `573c049d` plus original CarLink's
vendored engine edits (and the fork hooks), not a clean upstream commit alone. Git auto-merged
both sides; 7 conflicted DiPlay files were resolved with the upstream CarLink side (it was a
superset that also carried the `// CarLink: upstream #1400` markers and the `restartStuck`
hotspot hook). One duplicate `fitsScreenShape()` in `CarPlayHostActivity.kt` (fork's helper and
upstream's #1468 port) was removed, keeping the fork helper with `!mainDisplayDisableSafeArea`.
A future DiPlay update must compare against the current tree, not just `573c049d`.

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
- Italian UI: `values-it` in `app/` and `carlink-core/` mirrors every translatable English
  `<string>`/`<plurals>` in `values/*.xml` (the upstream `translatable="false"` names stay out);
  run `python -I scripts/check_italian.py`. `carlink-core/res/values-it/carlink_core_settings.xml`
  was added in this sync when upstream moved advanced-setting titles into core resources; the
  fork's old `AdvancedLabels.kt` and `carlink_strings_advanced.xml` are gone. Upstream's own
  Spanish, French, Brazilian Portuguese and Slovenian folders are also kept (the app language
  list is now English, Spanish, French, Italian, Brazilian Portuguese and Slovenian).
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

## Notable merge resolutions (2026-12-31)

- Upstream 1.1.x moved advanced-setting titles/descriptions into `carlink-core` resources and added
  translation validation; fork `AdvancedLabels.kt` and `carlink_strings_advanced.xml` were deleted
  and their Italian moved into `carlink-core/src/main/res/values-it/carlink_core_settings.xml`.
  `scripts/check_italian.py` now skips `translatable="false"` English names, like upstream's rules.
- `InstrumentHome.kt` now reuses `failureFix`/`failureActionsFor` for every failure action instead
  of carrying its own old `FailureAction` switch.
- Fork's manual-only update controller stays; `UpdatePolicy.offerNow` was added only for the merged
  `HomeActivity` and `UpdatePolicy` still exposes no auto-check/ignore logic.
- `ConnectionLog.export` uses all three `readEngines` lists (Android Auto, wireless trace, DiPlay);
  the upstream 2-list destructuring would have dropped every DiPlay line from shared logs.
- `logHeader` is `internal` and read through `AppLanguage.english` for `DeveloperTextsTest`.
- `LogSummary` has local text cleaning/phone helpers (no `GitHubIssueReport`); report rows/tests
  are gone from `FailureScreen`, `FailureScreenTest` and `DeveloperTextsTest`.
- `HardCodedTextTest` normalizes Windows path separators so its allowlist matches.

### Follow-up after clean-context review

- `InstrumentHome` now renders `HomeUi.message` notices (including **Keep using it** for
  `DIRECT_ONCE`) and the `OverlayAsk` prompt, as Flow does; without this INSTRUMENT style silently
  lost notices because HomeMessages suppresses toasts while Home is showing.
- `LogSummary.clean` applies `LogcatRedaction.numbers` as well as `LogMasking` (phone numbers masked).
- Every upstream automatic start path now respects `automaticStartsHeld` (Wi-Fi hold resume,
  privacy/stereo-probe retries, services-refresh engine switch, network-watch recheck, USB phone
  returning after failure); manual Connect/Try again still work. Unit tests added in
  `SessionManagerTest`.
- Restored `UpdatePolicyTest.theOfferWaitsForAFailureAndForOtherQuestions`.
- Removed remaining report/auto-update wording from English/Italian `engine` and
  `bt_unusable` failure strings, `docs/FAILURES.md`, `bug_report.yml`, diagnostics comments and
  flagged the upstream 1.1.x changelog sections in `[Unreleased]`; dropped an unused import.

### Second clean-context review (2027-01-01)

- `switchEngine` now checks `automaticStartsHeld` (the wrong-phone-type auto-switch during an
  attempt was a remaining bypass); test added.
- `InstrumentHome` gates Finish setup with `OverlayAsk.showsIn(mode)` like Flow, and uses
  `usualPhone` for battery/dial/hero fallbacks instead of `defaultPhone`.
- Blocked automatic starts dropped while held are rechecked when the hold ends (unless the
  driver paused auto-connect); test updated to assert release resumes the Wi-Fi-blocked start.
- Spanish, French, Brazilian Portuguese and Slovenian strings for the two failure bodies and
  "full log copied" no longer mention sending GitHub reports; user-facing issue/security/docs
  links and the fork updater/package/certificate in `SECURITY.md` and release footer point to
  the fork.
- Review found no secrets, no report code/API left, manual-only update flow and vendor hooks
  intact.

## Checks run for this sync

- `python -I scripts/resource_collisions.py --check` — passed (89 reviewed collisions, 0 unreviewed).
- `python -I scripts/check_italian.py` — passed (1441 resources checked).
- Unit suites (`.\gradlew.bat :app:testDebugUnitTest :carlink-core:testDebugUnitTest
  :carplay-common:testDebugUnitTest :carplay-shared:testDebugUnitTest
  :androidauto:testGithubDebugUnitTest`) on 2026-12-31, Windows 11, JDK 25:
  - `app` full suite passed after fixes (the first run had 405 tests with 5 failures; all fixed).
  - `carlink-core` and `androidauto` passed.
  - `carplay-common`: 2280 tests, 1 failed (`SettingsBackupServerTest.severalIdleConnectionsDoNotHoldUpTheNextRequestEither`),
    which passed alone on rerun (timing flake under parallel load).
  - `carplay-shared`: 2852 tests, 4 failed: the 3 `AmbientWorkerOwnerLockSymlinkTest` cases
    (Windows cannot create symlinks without Developer Mode/privilege) and
    `CarHotspotAdbFallbackTest.boundedDeadlineAbortsStalledIoWithoutTakingASecondBudget`, which
    passed alone on rerun (timing flake). `ManualInstallIntentTest.opensTheApkWithTheViewIntentOnAContentUri`
    remains skipped on Windows.
- After the clean-context review fixes (same day): `check_italian.py` and
  `resource_collisions.py --check` passed; targeted tests (`FailureScreenTest`, `TranslationsTest`,
  `HardCodedTextTest`, `DeveloperTextsTest`, `UpdatePolicyTest`, `ConnectionLogTest`,
  `SessionManagerTest`) and the full `:app:testDebugUnitTest :carlink-core:testDebugUnitTest` passed.
- Build check (2026-12-31): `:app:assembleDebug` passed (3m17s, `app-debug.apk` 41.9 MB).
  `:app:assembleRelease` was not run because the release signing environment was not set in this
  shell. Use the env variables in `docs/FORK_RELEASE.md` when rebuilding it.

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
