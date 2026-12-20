# Changelog

## 1.0.0

The first release of `poop`, an Android-only, WHOOP-only hard fork of NOOP.

- Removed the Apple apps, Swift packages and Xcode project.
- WHOOP 4.0 and 5.0/MG are the only supported straps; the Oura, Polar, Garmin,
  Fitbit, Xiaomi/Huami, generic BLE HR and FTMS paths are gone.
- The WHOOP CSV export is the only import (plus WHOOP CSV export). Apple
  Health, Health Connect (including writeback and weight sync), Xiaomi,
  wearable exports, activity-file imports, nutrition CSV, lifting CSV, Hevy,
  the AI Coach, lab markers, backup/restore, self-hosted push and the demo
  flavor are removed.
- The Room schema restarts at version 1 with no migration history.
- New application id `com.kchrist.poop`, version 1.0.0, no launcher icon.
- Kept: live HR, sleep, stress, health, workouts, trends, insights, breathing,
  intervals, automations, smart alarm, notifications, widgets, manual journal /
  lifting / hydration / caffeine / mood / nutrition logging, Test Centre, and
  the on-device analytics engine.

Earlier history belongs to upstream NOOP. See
<https://github.com/ryanbr/noop>.
