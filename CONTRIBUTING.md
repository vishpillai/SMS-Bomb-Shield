# Contributing

Thanks for helping. Keep changes small and focused.

## Setup
JDK 17 and the Android SDK (API 34). Open the folder in Android Studio, or use the Gradle wrapper.

## Before opening a pull request
```
./gradlew testDebugUnitTest assembleDebug
```
Both must pass. Put new detection or classification logic in `core/` as plain Kotlin and cover it with a unit test in `app/src/test`.

## Guidelines
- No network access or analytics. Privacy is a core promise (see [PRIVACY.md](PRIVACY.md)).
- Do not commit keystores, passwords or `local.properties`.
- Ideas welcome: configurable thresholds, a launcher icon, localisation, a self-service "I'm expecting an OTP" window, and call-log export.

## Reporting bugs
Open an issue with your Android version, phone model and what you expected. Do not paste personal messages or OTPs.
