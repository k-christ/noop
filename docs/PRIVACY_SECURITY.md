# Privacy and security

`poop` is offline by default and on-device. This document says exactly what
leaves the phone, what is stored, and what the app asks for.

## 1. What leaves the device

### 1.1 Nothing, by default

There is no account, no server operated by this project, no cloud sync, no
analytics and no crash reporting. Strap data, scores, journal entries, workouts
and settings stay in the app's private storage on the phone.

### 1.1a Bluetooth

The app talks to the WHOOP strap over Bluetooth LE. That is a local radio link
to hardware you own, not an internet connection.

### 1.1b User-initiated exports

- **WHOOP CSV export**, **raw sensor CSV** and **GPX/FIT route export** write
  files that you then share or save. They leave the app only through the
  Android share/open flow you choose.
- The strap log and Test Centre bundles are the same: scrubbed text you
  explicitly share.

### 1.1c Update check

One request to the public GitHub releases API
(`https://api.github.com/...`) reads the latest release version for the
"Check for updates" action and the daily check. It sends no account or device
identifier of yours beyond what any HTTP request carries, and it can be turned
off in Settings. There is no other network caller in the app.

## 2. What is stored

In the app's private SQLite database and SharedPreferences:

- raw strap streams (HR, R-R, motion, SpO₂, skin temperature, step counters,
  respiratory, PPG/ECG waveforms, aux streams), daily scored metrics, sleep
  sessions, workouts, journal answers, mood, hydration, caffeine, lifting
  sessions, paired-device registry rows and settings;
- the strap log ring buffer (PII-scrubbed at write time).

No location history is stored unless you record a GPS workout; then the route
is kept with the workout until you delete it. Uninstalling the app removes all
of it. There is no cloud backup (`allowBackup="false"`).

## 3. Android permissions and why

| Permission | Why |
|---|---|
| `BLUETOOTH_SCAN` / `CONNECT` / `ADVERTISE` (12+) | Find, connect to and broadcast HR from the strap. Scan is marked `neverForLocation`. |
| Legacy `BLUETOOTH` / `BLUETOOTH_ADMIN` (≤11) | Same, on older Android. |
| `ACCESS_FINE_LOCATION` | Required for BLE scans on Android ≤11 and for GPS workouts. |
| `POST_NOTIFICATIONS` | The ongoing strap notification and alerts. |
| `FOREGROUND_SERVICE` (+ connected device/location) | Keep the strap link alive during sync and workouts. |
| `READ_PHONE_STATE` | Optional incoming-call wrist alerts. The app never reads numbers, contacts or call history. |
| `VIBRATE` | Haptic alerts (and the wrist buzz via the strap). |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` | Smart alarm and its re-arm after reboot. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | The one-tap "keep it alive overnight" prompt on aggressive OEM phones. |
| `USE_FULL_SCREEN_INTENT` | Full-screen alarm on a locked screen. |
| `INTERNET` | The update check in §1.1c only. |

The app does **not** request contacts, SMS, microphone, camera, storage, or
Health Connect permissions.

## 4. Security-relevant properties

- **No remote attack surface:** no server, no listening socket, no cloud
  credentials.
- **Device link:** WHOOP bonding/encryption is handled by the OS Bluetooth
  stack; the app never stores bond keys.
- **Import parsing:** WHOOP CSV/ZIP files are parsed in-process. Malformed
  input is rejected; the importer does not execute anything from the file.
- **File sharing:** exports go through a `FileProvider` with the
  application-id authority, not world-readable storage.
- **No secrets:** there are no API keys in the app any more (the AI Coach was
  removed).

## 5. Reporting a vulnerability

Use GitHub's private vulnerability reporting on
<https://github.com/k-christ/noop> (Security → Report a vulnerability), or open
a normal issue for anything low-risk. Please include what guarantee is broken,
how to reproduce it, and the impact. There is no guaranteed response time.

## 6. Limits

This is an unofficial wellness app, not a medical device. Its estimates are
approximate and must not be used for diagnosis or treatment. See
[DISCLAIMER.md](../DISCLAIMER.md).
