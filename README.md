# poop

An Android-only, WHOOP-only companion app for the WHOOP 4.0 and WHOOP 5.0/MG
strap. It pairs with the band over Bluetooth LE, keeps every reading in an
on-device SQLite database, and computes recovery, strain, HRV and sleep locally.

`poop` is a hard fork of [NOOP](https://github.com/ryanbr/noop). It drops the
Apple apps, the non-WHOOP device drivers and every import except the WHOOP CSV
export, and it keeps the Android WHOOP experience: live heart rate, sleep
staging, stress, workouts, trends, widgets, automations and the on-device
analytics engine.

- **No account, no cloud, no telemetry.** Everything stays on the phone.
- **WHOOP 4.0 and 5.0/MG only.**
- **Android 8.0 (API 26) or newer**, with Bluetooth LE.

The only network call is the optional "Check for updates" request to this
project's public GitHub releases API; it can be switched off in Settings.

## What it does

| Area | Screens and features |
|---|---|
| Today | Charge, Effort and Rest rings, key metrics, your cards, readiness, journal reminders |
| Live | Live heart rate, recording, workout sessions, spot HRV, breathing |
| Sleep | Night detection and staging, sleep detail, naps, smart alarm and wind-down |
| Stress | Daytime stress curve with a personal baseline lens |
| Health | Vitals, SpO₂, skin temperature, respiratory rate, fitness age, vitality |
| Workouts | Manual and detected sessions, editing, merge, route tracking and GPX/FIT export |
| Trends | Trends, Explore, Compare, the Insights hub and the exportable report |
| Intervals | Structured interval sessions |
| Automations | Smart alarm, wind-down, notifications and wrist alerts |
| Widgets | Today, compact, heart-rate and stress home-screen widgets |
| Data | WHOOP CSV import/export, raw sensor export, the Test Centre diagnostics |

Manual logging stays for journal, lifting, hydration, caffeine, mood and
nutrition series. Body weight comes from your profile.

## Build

Requirements: JDK 17 and the Android SDK (platform 34/35, build-tools 34.0.0).

```bash
cd android
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest     # JVM unit tests, no device or strap needed
```

Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. The
application id is `com.kchrist.poop` (debug builds append `.debug`), while the
Kotlin namespace stays `com.noop`.

See [docs/BUILD.md](docs/BUILD.md) and [docs/ANDROID.md](docs/ANDROID.md) for
details, and [docs/SCOPE.md](docs/SCOPE.md) for what this fork deliberately
does not do.

## Releases and Obtainium

Signed release APKs (`poop-android-v<VER>.apk`, application id
`com.kchrist.poop`) are published as GitHub releases. They can be built by the
`Release build` workflow or locally with `./android/release.sh` when GitHub
Actions minutes are unavailable; both require the release keystore described
in [docs/BUILD.md](docs/BUILD.md#release-signing-once).

For Obtainium, add `https://github.com/k-christ/noop` as a GitHub source and
filter assets with `poop-android-v.*\.apk`. Prereleases (`testing-latest`) are
ignored. Uninstall any older `.debug` or `.staging` build before installing the
`com.kchrist.poop` release, since Android cannot update across application ids
or signing keys.

## Privacy

`poop` is offline by default: no server, no account, no analytics and no crash
reporting. WHOOP data is read from the strap you own and stored locally. Import
and export files are only opened where you pick them. See
[docs/PRIVACY_SECURITY.md](docs/PRIVACY_SECURITY.md).

## The strap, and WHOOP

This is an independent interoperability project for hardware you own. It is
**not affiliated with, endorsed by or sponsored by WHOOP, Inc.** "WHOOP" is
their trademark, used only to name the hardware this app talks to. Using this
app may breach WHOOP's Terms of Service; see [DISCLAIMER.md](DISCLAIMER.md) and
[TERMS.md](TERMS.md).

## Licence and attribution

PolyForm Noncommercial 1.0.0 — see [LICENSE](LICENSE). This fork is based on
NOOP by Ryan Belcher and its contributors; the upstream notices are preserved
in [NOTICE](NOTICE) and [ATTRIBUTION.md](ATTRIBUTION.md).

Fork home: <https://github.com/k-christ/noop>
