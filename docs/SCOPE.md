# Scope

`poop` is Android-only and WHOOP-only. This file records what that means, so a
feature request can be answered from the repository instead of re-litigated.

## In scope

- **WHOOP 4.0 and WHOOP 5.0/MG** over Bluetooth LE: pairing, bonding, live HR,
  historical offload, clock, alarms, haptics, battery, and the config commands
  the app already uses.
- **On-device analytics** from the strap's own streams: sleep detection and
  staging, recovery (Charge), strain (Effort), Rest, HRV, respiratory rate,
  SpO₂ candidates, skin temperature, stress, readiness, fitness age, vitality,
  workouts and trends.
- **Manual logging**: journal, lifting, hydration, caffeine, mood, and the
  nutrition series.
- **WHOOP CSV import and export**, raw-sensor export, and GPX/FIT route export
  of workouts you recorded.
- **The Android app surface**: Today, Live, Sleep, Stress, Health, Workouts,
  Trends, Explore, Compare, Insights, Breathe, Intervals, Automations, smart
  alarm, notifications, widgets, onboarding, Settings and the Test Centre.

## Out of scope

- **Apple platforms.** No iOS, iPadOS, watchOS or macOS app, no Swift packages,
  no Xcode project.
- **Other wearable brands and drivers**: Oura, Polar, Garmin, Fitbit, Xiaomi /
  Huami / Mi Band / Amazfit, generic BLE heart-rate straps, and FTMS fitness
  machines.
- **Other imports**: Apple Health, Health Connect (including weight sync and
  writeback), Xiaomi band exports, general wearable exports, activity files
  (GPX/TCX/FIT *import*), nutrition CSV, lifting CSV and the Hevy API.
- **AI Coach.**
- **Lab markers / the Lab Book.**
- **Backup and restore**, and the Experimental one-way self-hosted push.
- **The demo build flavor.**

The Android-only decision is deliberate: this fork is maintained as one
codebase with one supported platform, not as a cross-platform parity project.

## Still allowed

- The WHOOP CSV import (the official export) and CSV export.
- GPX/FIT **export** of a recorded workout route.
- The raw-sensor CSV export for diagnostics.
- Widgets, notifications, alarms and the ongoing foreground service, because
  they are part of using the strap on Android.

## Adding something back

A device brand, importer or platform comes back only as a deliberate decision
by the maintainer, with its tests, docs and privacy story. Do not add one in a
drive-by PR.
