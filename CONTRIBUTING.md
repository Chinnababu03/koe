# Contributing to Koe (RingDo)

Thank you for your interest in contributing to Koe!

## Development Setup

1. Fork the repository and clone your fork locally.
2. Open the project in Android Studio (JDK 17, Android SDK 35).
3. Create a feature or fix branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```

## Guidelines

- **Offline-first & privacy-preserving:** Do not add `INTERNET` permissions, analytics SDKs, crash reporters that phone home, or third-party tracking.
- **Code style:** Follow official Kotlin coding conventions (`kotlin.code.style=official` is enabled in `gradle.properties`).
- **No secrets or personal data:** Never commit `local.properties`, keystores (`*.jks`, `*.keystore`), real phone numbers, or personal credentials.
- **Verify builds:** Ensure `.\gradlew.bat assembleDebug` (or `gradle assembleDebug`) succeeds before submitting a pull request.

## Submitting a Pull Request

1. Keep your PR focused on a single bug fix or feature.
2. Describe what changed, why, and how you tested it (device/emulator API level).
3. Include screenshots or screen recordings for UI changes when possible.
