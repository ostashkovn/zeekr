# Zeekr HA Bridge

Read-only diagnostic Android application for a privately owned Chinese-market Zeekr 7X outside China. No Zeekr account or OEM cloud connection.

## v0.1.0
- Manually read a fixed allowlist of ECARX telemetry through reflection; show raw results and errors separately. No vehicle commands.
- Show Android firmware/build and active network transport (Wi-Fi, cellular or other).
- Copy a timestamped report for troubleshooting.
- No background polling, wake locks, Internet permission, GPS, VIN collection or external transmission.

Install the APK from the GitHub Actions artifact (unzip first), using a trusted local installer. The repository is private; downloading requires a GitHub account with access. Run while parked. Compare readings with the car dashboard and copy the report. A class missing or permission denied is a valid diagnostic outcome. Network transport is not proof of Internet reachability.

CI uses an ephemeral debug signing key: a subsequent build may require uninstalling the diagnostic app. Before shipping upgrades configure a private persistent signing key; never commit it.

## Build
JDK 17, Gradle 8.9, Android SDK 35. Run `gradle :app:assembleDebug :app:lintDebug`.

## Platform requirements
The Chinese-market head unit must work without Google Mobile Services (GMS), Google Play Store, Google accounts, Firebase/FCM, Google Maps SDK or OEM cloud services. Use standard Android APIs, ECARX read interfaces and, for future networking, direct authenticated TLS transport over Wi-Fi or cellular. Android SDK build tooling and targetSdk do not imply runtime GMS dependencies.

## Roadmap
After real-car verification: authenticated TLS transport to Home Assistant via Wi-Fi/4G, reconnect/availability and sleep testing. No cloud dependency. Do not add remote commands until their safety and support are verified.

## Research
Publicly documented ECARX API names and telemetry IDs: [Zeekr Shortcut](https://github.com/dts88/zeekr-shortcut-car) (GPL-3.0-only); [ZeePlay](https://github.com/iheeleme/ZeePlay). This diagnostic is an independent minimal implementation, not a copy of those apps. Compatibility with this firmware and ordinary sideloading is not established.
