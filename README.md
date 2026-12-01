# SMS Bomb Shield

Android app that detects call/SMS floods ("bombing"), silences them, logs evidence and helps you report.

## Features
- **Flood detection:** 10+ calls/SMS from non-contacts within 5 minutes turns on Bomb Mode (30 min, auto-expires).
- **Bomb Mode:** rejects calls from non-contacts, dismisses SMS-app notifications, and keeps messages in the in-app log.
- **Trusted senders:** allow-list (e.g. `HDFCBK`) is never counted or silenced.
- **Fraud alert:** bank/UPI/login-style SMS during a flood raises a high-priority warning.
- **Evidence log:** CSV export (time, type, sender; no message text) for cybercrime.gov.in / 1930.
- **Reporting:** prefilled SMS to 1909, Sanchar Saathi, cybercrime.gov.in, dial 1930.

Everything runs on-device. No network access, no cloud.

## Build
Requires JDK 17 and the Android SDK (API 34), e.g. via Android Studio.

```
./gradlew testDebugUnitTest assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Setup on the phone
Open the app → Shield tab → grant the three items: permissions, call-screening role, notification access.
(`.tools/` is a gitignored local toolchain folder and is not needed if you use Android Studio.)

## Limits
- Messages are not blocked at the network level. They still reach the inbox; the app only silences alerts.
- OTPs from real services cannot be stopped, only hidden from notifications.
- Google Play restricts SMS permissions; sideload the APK or request a policy exception.
- Android only (iOS does not expose the needed APIs).
