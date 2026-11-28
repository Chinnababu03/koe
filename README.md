# Koe (RingDo)

An **offline-first Android app** built with Jetpack Compose that turns reminders into realistic incoming calls and provides discreet, multi-trigger fake calls for personal safety.

> **100% Local & Private:** Koe does not request `INTERNET` permission, includes no analytics SDKs or Firebase, and stores all reminders, presets, and logs locally on your device.

---

## Features

- **Call-Style Reminders**
  - Schedule reminders that ring like a real incoming phone call (`IncomingCallActivity`).
  - Customize caller name, task title, repeat schedule, and a **Text-to-Speech (TTS)** voice message read aloud when you answer.
  - Supports snooze, dismiss, and automatic rescheduling across device reboots (`BootReceiver`).

- **Discreet Fake Call & Triggers**
  - Arm a fake incoming call from the app, the **Home Screen Widget** (`FakeCallWidget`), or the **Quick Settings Tile** (`FakeCallTileService`).
  - Five trigger modes:
    - **Countdown** — ring after a short delay.
    - **Exact Time** — ring at a scheduled time.
    - **Sound Trigger** — ring on two sharp sounds (e.g., claps or snaps) via `SoundTriggerService`.
    - **Shake Trigger** — ring on a double-shake via `ShakeTriggerService`.
    - **Volume Button Trigger** — ring on triple-pressing Volume Down via `VolumeButtonTriggerService`.

- **Safety Share (Optional)**
  - Optionally send an SMS with your last-known GPS location (as a Google Maps link) to a trusted contact when a fake call is triggered (`SafetyShareHelper`).

- **Analytics & Streaks**
  - Track completion rate, current/longest streaks, total completed reminders, and a 7-day activity chart.

- **Themes & OEM Reliability**
  - Supports System, Dark, and Light themes.
  - Built-in battery optimization guidance for aggressive OEMs (`OemBatteryHelper`).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin (`1.9.22`) |
| UI | Jetpack Compose, Material 3, Glance AppWidget, Vico Charts, Coil |
| Architecture | Clean Architecture (`data`, `domain`, `presentation`, `service`, `alarm`, `widget`) |
| Dependency Injection | Hilt (`2.51`) with KSP |
| Local Storage | Room (`2.6.1`), DataStore Preferences (`1.0.0`) |
| Async | Kotlin Coroutines & Flow |
| Min / Target SDK | Android 8.0 (API 26) / Android 15 (API 35) |

---

## Getting Started

### Prerequisites

- **Android Studio** (Iguana / Jellyfish or newer) with **JDK 17**
- **Android SDK Platform 35**

### Build & Run

1. Clone the repository:
   ```bash
   git clone https://github.com/chinnababu03/koe.git
   cd koe
   ```
2. Open the project in Android Studio (it will generate `local.properties` with your local Android SDK path), **or** build from the command line:
   ```powershell
   # Windows
   .\gradlew.bat assembleDebug
   ```
   ```bash
   # macOS / Linux (using your local Gradle installation or Android Studio)
   gradle assembleDebug
   ```
3. Install the debug APK on a connected device or emulator:
   ```powershell
   .\gradlew.bat installDebug
   ```

---

## Permissions Overview

Koe only requests permissions needed for its on-device features:

| Permission | Purpose |
| --- | --- |
| `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT` | Display full-screen incoming call UI and notifications |
| `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` | Fire reminders reliably on time and restore after reboot |
| `FOREGROUND_SERVICE*`, `MANAGE_OWN_CALLS` | Run call audio and background trigger listeners |
| `RECORD_AUDIO` | Optional Sound Trigger mode (processed locally in memory, never recorded or uploaded) |
| `SEND_SMS`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Optional Safety Share SMS alert to your chosen contact |
| `READ_CONTACTS` | Pick a caller or safety contact from your device |
| `BLUETOOTH`, `BLUETOOTH_CONNECT`, `MODIFY_AUDIO_SETTINGS`, `VIBRATE` | Route call audio and vibration |

See [PRIVACY.md](PRIVACY.md) for full details.

---

## Project Structure

```text
app/src/main/java/com/ringdo/app/
├── alarm/          # Exact alarm scheduling, AlarmReceiver, BootReceiver
├── data/           # Room database, DAOs, entities, repositories
├── di/             # Hilt dependency injection modules
├── domain/         # Domain models and use cases
├── presentation/   # Compose screens, ViewModels, activities, theme
├── service/        # Call audio, foreground services, Quick Settings tile, triggers
├── util/           # OEM battery helper, Safety Share SMS/location helper
└── widget/         # Glance home screen widget
```

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Security & Privacy

- Security policy and vulnerability reporting: [SECURITY.md](SECURITY.md)
- Privacy policy: [PRIVACY.md](PRIVACY.md)

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
