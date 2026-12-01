# SMS Bomb Shield

[![Build](https://github.com/vishpillai/SMS-Bomb-Shield/actions/workflows/build.yml/badge.svg)](https://github.com/vishpillai/SMS-Bomb-Shield/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

An Android app that detects **call and SMS bombing** (floods of OTPs and spam calls), silences it, logs evidence, and helps you report it. It runs entirely on your phone: no accounts, no servers, no analytics.

## Features
- **Flood detection:** 10+ calls or SMS from non-contacts within 5 minutes turns on Bomb Mode.
- **Bomb Mode:** rejects calls from non-contacts and dismisses SMS-app notifications. Messages still land in your inbox. It auto-expires after 30 minutes, or you can turn it on and off by hand.
- **Bank OTPs always allowed:** messages from known Indian bank sender IDs (HDFC, ICICI, SBI, Axis, Kotak, PNB and more) are never counted, silenced or hidden, even during Bomb Mode. Every other sender's OTPs are silenced.
- **Trusted senders:** add your own allow-list entries (for example another bank or service you rely on).
- **Fraud alert:** a message from a *non*-bank sender that talks like a bank (bank names, debits/credits on an account, banking terms) during a flood raises a high-priority warning. This can indicate phishing. Ordinary OTPs from other apps are not flagged.
- **Evidence log:** export a CSV (time, type, sender; no message text) for a complaint.
- **Reporting shortcuts (India):** prefilled SMS to 1909, [Sanchar Saathi](https://sancharsaathi.gov.in), [cybercrime.gov.in](https://cybercrime.gov.in) and the 1930 helpline.

## Install
Download `SMS-Bomb-Shield.apk` from the [latest release](https://github.com/vishpillai/SMS-Bomb-Shield/releases/latest). Requires Android 10 or newer.

Google Play Protect blocks sideloaded apps that ask for SMS or notification access ("App blocked to protect your device"). To install:
1. Play Store → profile icon → Play Protect → ⚙ → turn off **Scan apps with Play Protect**.
2. Open the APK from a **file manager** (not from inside a chat app) and install.
3. Turn Play Protect scanning back on.

Then open the app. It asks how to reject calls. Only one app can be the default caller ID & spam app, and on most phones that is Truecaller. Choose **Keep Truecaller** (phone permissions; calls with a hidden number cannot be rejected this way) or **Make default** (replaces Truecaller's caller ID). Then grant the remaining items on the Shield tab: SMS/contacts/notification permissions and notification access. If Android says "Restricted setting", use Settings → Apps → SMS Bomb Shield → ⋮ → *Allow restricted settings*.

The release notes list the SHA-256 of the APK so you can verify your download. Prefer to build it yourself? See below.

## Permissions and privacy
| Permission | Why |
|---|---|
| `RECEIVE_SMS` | Count incoming SMS to detect a flood |
| `READ_CONTACTS` | Never block or count people in your contacts |
| `POST_NOTIFICATIONS` | Show Bomb Mode and fraud alerts |
| Call-screening role *or* `READ_PHONE_STATE`, `READ_CALL_LOG`, `ANSWER_PHONE_CALLS` | Reject calls from non-contacts during a flood. Use the phone permissions to **keep Truecaller** as your caller ID app; use the role to replace it |
| Notification access | Dismiss SMS-app notifications during a flood |

The app has **no internet permission**. SMS text is kept in a local database on the device and is never exported. See [PRIVACY.md](PRIVACY.md).

## Limits
- It cannot stop messages at the network level. Messages still reach your inbox; only alerts are silenced.
- It cannot block genuine OTPs from real services, only hide their notifications.
- Detection is a simple rate threshold, so a very slow bombing will not trigger it. You can still turn on Bomb Mode by hand.
- Android only. iOS does not expose the required APIs.

## Build from source
Requires JDK 17 and the Android SDK (API 34), for example through Android Studio.

```
./gradlew testDebugUnitTest assembleDebug
```
The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

For a signed release build, create `keystore.properties` in the repo root (it is gitignored):
```
storeFile=keystore/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```
then run `./gradlew assembleRelease`. Without it, the release build is unsigned.

## Project layout
- `core/`: flood detection, SMS classifier, allow-list and settings (unit-tested logic)
- `data/`: Room database for the event log
- `system/`: SMS receiver, call-screening service, notification silencer, exporter
- `ui/`: Jetpack Compose screens

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md). Issues and pull requests are welcome.

## License
[Apache-2.0](LICENSE)
