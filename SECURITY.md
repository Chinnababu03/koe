# Security Policy

## Reporting a Vulnerability

If you discover a security or privacy vulnerability in Koe (RingDo), please **do not** open a public GitHub issue with exploit details.

Instead, please report it privately via GitHub Security Advisories (**Security** tab -> **Advisories** -> **Report a vulnerability**) on this repository.

Please include:
- A clear description of the issue and potential impact
- Steps to reproduce or a minimal proof of concept
- Affected Android version(s) or component(s)

## Security Design Principles

- **Zero network surface:** The app does not declare `android.permission.INTERNET` and sets `android:usesCleartextTraffic="false"`.
- **No cloud backups:** `android:allowBackup="false"` prevents automatic extraction of local reminder and safety-contact databases via ADB/cloud backup.
- **Minimal exported components:** Internal activities (`IncomingCallActivity`, `FakeCallActivity`), `ReminderReceiver`, and background services are marked `android:exported="false"`.
