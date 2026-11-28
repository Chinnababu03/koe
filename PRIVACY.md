# Privacy Policy

**Koe (RingDo)** is an offline-first, open-source Android application.

## Data Collection

- **We collect zero data.** Koe does not include analytics, advertising SDKs, telemetry, or remote servers.
- The app does **not** request the `INTERNET` permission.

## Data Stored on Your Device

All data you create stays strictly on your device in local Room/DataStore storage:
- Reminder titles, caller names, schedules, and completion logs
- Fake call presets
- Optional Safety Share contact name and phone number

## Permissions Usage

- **Microphone (`RECORD_AUDIO`):** Used *only* when you explicitly arm the **Sound Trigger** mode to detect sudden amplitude spikes (such as claps or snaps) in real time. Audio is never recorded to disk or transmitted anywhere.
- **Location & SMS (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `SEND_SMS`):** Used *only* when you explicitly enable **Safety Share** and configure a trusted contact. When a fake call is triggered, your device sends an SMS directly to your chosen contact with your last-known coordinates.
- **Contacts (`READ_CONTACTS`):** Used *only* when you choose to pick a contact from your phonebook inside the app.
