# OEM Car Link 2 wireless comparison (15 November 2026)

The user's FYT SC7731E Android 8.1 stereo has `com.syu.carlink` 2.24.1008.1627 in
`/oem/app`. The locally inspected APK SHA-256 is
`81ce7fb32c3106e546704e41078710559aaa27d849ead63e445ea6be9aa3a018`.
The APK and decompiled output stay in ignored `dist/oem-carlink2-analysis/`; no
proprietary source or binaries are incorporated into this fork.

## Findings

- The installed OEM app has the `SYSTEM` package flag and is actually granted
  `NETWORK_STACK`, `WRITE_SECURE_SETTINGS`, `READ_LOGS` and `DUMP`. Our ordinary APK
  has no equivalent privileges. The OEM's calls therefore cannot be assumed to
  work for this fork merely by copying them.
- The OEM package includes a Google Android Auto projection sink and native
  CarPlay components. `BackgroundService.connect` starts its `WiFiAccessPoint`
  before Bluetooth projection. That component reads/updates the head unit's
  Soft AP configuration, checks 5 GHz capability, selects channel 36 when
  supported or channel 1 otherwise, starts the AP/tethering through hidden
  system APIs, then supplies the network to the phone. This is an AP route,
  distinct from the fork's usual Wi-Fi Direct route.
- The fork already supports `ConnectionMethod.CAR_HOTSPOT` and writes the
  corresponding Android Auto engine settings (`native-ap-transport=1`,
  hotspot SSID/password). Its automatic policy prefers Wi-Fi Direct for Android
  Auto. It deliberately leaves the driver's hotspot on/off state alone. The
  system hotspot's details can be read where the firmware permits, or entered
  in Settings.
- The observed difference is **a plausible stability hypothesis**, not proof
  that AP mode is better on this unit. The OEM uses a different projection
  engine too. The existing P2P snapshot showed 0/20 lost ICMP packets, so the
  troublesome event must be measured as it happens.
- The OEM package's decompiled output has 28 JADX errors, including a complex
  `CarLinkService` wireless method. No reliable conclusion about its retry
  count or exact session timeout can be drawn from that part.
- Z-Link is not installed on this radio. Its vendor documents wired and Wi-Fi
  wireless projection but does not publish implementation details. We cannot
  attribute its stability to a particular channel, retry or socket policy
  without a lawful local test or APK from a device where it is installed.

## Next controlled comparison

When stopped, record the current path, hotspot SSID/band/channel and projection
settings. Select **Settings > Connection > Connection method > Car hotspot**;
enable/configure the head unit's own hotspot if needed. The switch may interrupt
the present navigation session and the radio's internet/ADB connection, so do
not switch during a drive. Compare the same phone and route with P2P versus the
car hotspot, recording reconnection time, drop count and saved diagnostics.
If the AP path is measurably better, consider making it the preferred automatic
path on this head unit only. If both drop while their Wi-Fi link stays up,
investigate protocol/session and decoder logs before changing radio code.

Do not use the OEM's hidden `startSoftAp`/tethering calls in the ordinary APK:
they rely on system privileges and can disturb the vehicle hotspot. Avoid
copying the OEM's embedded projection implementation.
