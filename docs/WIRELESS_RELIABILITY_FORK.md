# Wireless recovery and Italian UI — fork 1.0.19

## Findings

The observed FYT/SC7731E head unit runs Android 8.1 (API 27). Disconnections at toll
booths and a tunnel entrance are consistent with interference, but that is an
inference, not a diagnosis. No new vehicle logs or radio measurements were available
for this change.

Primary references consulted on 2026-11-15:

- [AAWireless troubleshooting](https://www.aawireless.io/en/support/topics-faq-aawireless/troubleshooting?locale=en-US)
  recommends changing Wi-Fi channels to reduce interference and audio interruptions.
  Its dongle-specific channel suggestions are not proof of this head unit's capabilities.
- [Android Wi-Fi/cellular coexistence](https://source.android.com/docs/core/connect/wifi-coex-channel-avoidance)
  describes interference avoidance, including P2P, introduced in Android 12. This is
  platform/driver behavior and cannot simply be enabled by an app on Android 8.1.
- [Wi-Fi Direct frequency API](https://developer.android.com/reference/android/net/wifi/p2p/WifiP2pConfig.Builder#setGroupOperatingFrequency(int))
  is available from API 29. A requested unsupported frequency can fail group creation.
- [Wi-Fi locks](https://developer.android.com/reference/android/net/wifi/WifiManager.WifiLock)
  address radio sleep, not external interference. DiAuto already holds a HIGH_PERF
  Wi-Fi lock and enables TCP_NODELAY and TCP keepalive. Duplicating these does not
  improve RF reception.

## Changes

- After a wireless Android Auto session has actually shown video, transient terminal
  link/Bluetooth/network failures can restart the engine automatically. There are at
  most **four recovery attempts**, each scheduled after **10 seconds**.
  Engine teardown must finish before the next start. The host owns the retry budget after video has worked, so engine retry events and
  watchdog restarts use that same budget. The connection handshake still takes time;
  10 seconds is the pause,
  not a promise that navigation returns within 10 seconds.
- After that budget is spent the normal **Try again / Riprova** action appears.
  One minute of stable projection resets the budget. Cancelling, disconnecting,
  switching phones or a clean phone exit cancels recovery. Preflight runs again.
  Initial setup failures, USB, self mode, permissions and boot-loop guards retain
  their existing handling. Checks for app updates remain manual.
- A successful first frame resets stale Wi-Fi refusal, settle, BSSID and Bluetooth
  no-answer counters. Unexpected stream loss is recoverable, without asserting weak RSSI.
- **Settings > Show advanced > Connection > Android Auto > Wi-Fi Direct channel
  (Android 7–9)** offers Automatic, 1/6/11 at 2.4 GHz and 36/40/44/48 at 5 GHz.
  It uses the engine's existing legacy channel request before group creation.
  It does not change a working link in place, scan channels continuously or rotate
  them automatically. Unsupported requests retain the engine's automatic fallback.
  Actual channel acceptance depends on firmware, permissions and radio capabilities.
  Android 10+ keeps its existing band selection. The default stays Automatic.
- Italian host resources, advanced settings and options are included, along with
  existing engine Italian resources. The app follows the system language, including
  on Android 8.1. Android 13+ also lists Italian in the system per-app language picker.
  Technical logs and downloaded release notes retain their source language.

## Vehicle validation still required

At a stop, install the signed fork build and test one channel at a time. Record the
selected channel and the actual `WifiDirectManager` channel-request result in the
diagnostic log. Compare identical routes and picture settings. Do not assume a 5 GHz
radio is present merely because an option is displayed. If a channel prevents
connection, return to Automatic. A lower picture preset/30 fps reduces traffic and
decode load, but is not evidence that the physical Wi-Fi link will stop dropping.

After a reproducible drop, preserve `files/logs/carlink.log` and
`files/diagnostics/current.log`, plus logcat if available. Check stream timeouts,
process deaths, P2P group loss, channel-request refusals, and the timed recovery
messages. Verify cancellation and the final Riprova state without interacting
while driving.

## Wi-Fi Direct stays connected but projection ends

The user subsequently reported that Wi-Fi Direct appears to stay connected and the
OEM Car Link 2 dropped less frequently. This makes an app/session problem a serious
alternative explanation. A P2P group remaining up does not prove that TCP/TLS or the
Android Auto session is healthy, and a TCP read timeout does not prove the group fell.

Code review found that CarLink can stop projection for a 15-second idle header read,
a 10-second incomplete frame read, repeated no-video sessions, or its own watchdog
and retry budget. The video feeder is already separated from the protocol reader,
and audio input queues are bounded; replacing these without evidence is not justified.
The old no-video log wrongly described missing rendered frames as missing incoming
video and suggested Wi-Fi as the cause. It now states what was actually measured.

New saved diagnostics identify header/body/fragment-total timeout and byte counts,
and local decrypt/message-handler work taking 500 ms or more (rate-limited). Logs
contain no payloads or credentials. Read timeouts are unchanged: increasing them
without a trace could only prolong a frozen navigation screen. These diagnostics
help identify a software stall after the drive; they do not establish the cause of
the user's existing disconnections.

## Local validation

- App, core and Android Auto unit suites: 1,510 tests, zero failures/errors,
  two skipped (1,508 passed). Debug APK compilation passed.
- Italian resource validation: 1,088 entries, matching names and format placeholders.
- Resource collision check: 72 reviewed collisions, zero new/unreviewed collisions.
- Sixteen Italian gallery renders at head-unit and phone sizes completed; inspected
  settings/channel selection, recovery, setup and update dialogs for clipping.
- The two unchanged CarPlay unit suites were not rerun for this Android Auto change.
  Actual recovery timing, firmware channel selection and driving stability still
  require a test on the user's head unit.
