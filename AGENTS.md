# AGENTS.md — working on poop

Guidance for anyone (human or AI agent) changing this repository. It is a hard
fork of [NOOP](https://github.com/ryanbr/noop) that keeps the Android app and
WHOOP support only.

## What this project is (and the hard scope limits)

`poop` is an **offline-by-default, on-device** Android companion for the WHOOP
4.0 and 5.0/MG strap. It pairs over Bluetooth LE, stores everything in an
on-device SQLite database (Room) and computes recovery / strain / HRV / sleep
locally. There is **no server, no account, no cloud dependency and no
telemetry**.

Hard constraints, not preferences:

- **Android only.** There is no Apple app, no Swift package and no Xcode
  project in this repository. Do not add one.
- **WHOOP only.** WHOOP 4.0 and 5.0/MG are the only supported straps. No Oura,
  Polar, Garmin, Fitbit, Xiaomi/Huami, generic BLE HR strap or FTMS support.
- **One import: the WHOOP CSV export** (plus WHOOP CSV export out). No Apple
  Health, Health Connect, Xiaomi, Wearable-Export, activity-file (GPX/TCX/FIT),
  nutrition-CSV, lifting-CSV or Hevy import. GPX/FIT route *export* of a
  recorded workout stays.
- No analytics, crash reporting or anything that phones home. The optional
  "Check for updates" request to the public GitHub releases API is the only
  network call, and it is user-switchable.
- **Clean-room interoperability.** Never add WHOOP firmware, decompiled app
  code, logos or DRM circumvention. "WHOOP" is their trademark and is used
  only to name the hardware.

The app is `poop` with application id `com.kchrist.poop`; the **Kotlin
namespace stays `com.noop`**. Versioning restarts at 1.0.0. There is a
pre-fork tag `pre-android-fork` on the upstream-derived history.

## Architecture at a glance

Everything is under `android/` (Kotlin, Jetpack Compose, Room, Gradle).

| Layer | Path | What lives here |
|---|---|---|
| BLE + protocol | `android/app/src/main/java/com/noop/ble`, `com/noop/protocol` | WHOOP transport, bonding, offload, frame decoding |
| Collection | `com/noop/collect` | Live/backfill plumbing into the store |
| Analytics (pure-ish) | `com/noop/analytics` | HRV / recovery / strain / sleep / stress maths |
| Storage | `com/noop/data` | Room entities, DAOs, `WhoopRepository` |
| Ingest | `com/noop/ingest` | WHOOP CSV import/export and raw/route exports |
| UI | `com/noop/ui` | Compose screens, `AppRoot` navigation, `AppViewModel` |
| Design system | `com/noop/ui` (`Palette`, `NoopType`, `Metrics`, shared components) | Tokens and components |
| Widgets / services | `com/noop/widget`, `com/noop/notif`, `com/noop/alarm` | Glance widgets, notifications, alarms |

**Where new code goes:** the more "wire-level" (bytes) or "math-level" a change
is, the more it belongs in `protocol` / `analytics` with a plain JVM unit test
(no app, no strap, no Bluetooth). UI stays thin.

## Build, test and CI

Prerequisites: **JDK 17** and the Android SDK (`platforms;android-34`,
`platforms;android-35`, `build-tools;34.0.0`), configured via
`android/local.properties` (`sdk.dir=…`) or `$ANDROID_HOME`. Gradle 8.7 comes
from `android/gradlew`.

```bash
cd android
./gradlew testDebugUnitTest          # JVM unit tests (no device/strap)
./gradlew compileDebugKotlin         # app module compile
./gradlew assembleDebug             # debug APK
./gradlew assembleRelease           # release APK (needs signing for a real release)
```

There are **no product flavors** any more: tasks are `Debug`/`Release`, not
`FullDebug`.

| Workflow | Covers |
|---|---|
| `android.yml` | `assembleDebug` + `testDebugUnitTest`, path-filtered to `android/**` |
| `tools-python.yml` | Python tooling tests over `Tools/` (runs on every PR) |
| `source-hygiene.yml` | Doc comments that bind to nothing |
| `i18n-coverage.yml` | Diff-scoped translation gate |

CI cannot test BLE. Anything on the Bluetooth path must be validated on a real
strap, and the PR must say what was tested on hardware.

## Branching, Actions minutes and releases

- **Work on feature branches.** Do not push normal development directly to
  `main`; finish and verify the change on a feature branch, then merge it into
  `main`. The only automated direct push to `main` is the release workflow's
  version-bump commit.
- **Conserve Actions minutes.** Every push to `main` triggers several
  workflows (`android.yml`, `tools-python.yml`, `source-hygiene.yml`,
  `i18n-coverage.yml`, and `tools-python-windows.yml` on `Tools/linux-capture`
  changes). On a private repository those consume the Actions quota, so do not
  push WIP or fixup commits to `main`; batch work, run the local checks first,
  and merge once. Pushes to a PR branch also trigger checks, so keep those
  pushes deliberate too.
- **Release notes are mandatory.** Before every release, create and commit
  `docs/releases/v<VER>.md` with the What's New front-matter and release body
  (see `docs/releases/README.md`). Do not dispatch a release without it. The
  v1.0.0 release predates this rule and has no notes file; every later release
  must have one.
- **Expect the release follow-up CI run.** The release workflow bumps the
  version in `android/app/build.gradle.kts` and pushes that commit to `main`
  itself, which triggers the normal push workflows again.

## Hard rules before you touch these areas

- **BLE safety:** never add destructive commands (firmware/DFU, ship-mode,
  power-cycle, force-trim, fuel-gauge reset, anything that can brick, wipe or
  permanently alter the device). A new non-trivial command is issue-first,
  confirmation-gated, never automatic, and documented with its payload and
  on-device verification. CRC-gate every inbound frame. No hardcoded hex frame
  bytes in app code; protocol facts live in the decoders/schema.
- **Bonding:** `didBond` is load-bearing beyond the handshake (bond watchdog,
  never-bonded detection, bond-refusal give-up). A change that legitimately
  leaves a strap unbonded re-arms all of them unless it accounts for each.
- **Diagnostics may only assert what they can attribute.** Name what was
  observed, not what it might mean. Do not claim a strap did something when the
  failure was local. Keep rare-event evidence always-on; gate verbose per-sync
  readouts behind the Test Centre.
- **Two readouts of one fact must not be able to disagree.** Resolve both from
  one gated funnel and one clock. The Alarms screen is the worked example.
- **A gate must be able to fail on the change that caused it.** Do not rely on
  a check whose trigger cannot include what invalidates it.
- **Device family resolution:** map a registry model to WHOOP4/WHOOP5 through
  the ONE canonical resolver (`DeviceFamily.forRegistryModel`), never a
  scattered string compare.
- **Design system is law:** UI uses only the design tokens (`Palette`,
  `NoopType`, `Metrics`, shared components). No hardcoded colours, fonts or
  spacing.
- **Room schema:** the database is at version 1 with **no migration history**.
  Edit the entities, then regenerate and commit the schema export
  (`WhoopDatabaseSchemaTest` byte-checks it). Never reintroduce a migration
  chain without an explicit decision.
- **Physiological signals from raw sensor data** must be validated against a
  varying input, not one matching night. Until then they land as
  instrumentation or behind a default-off Experimental toggle.

## PR and commit conventions

- One concern per PR: a protocol change, a schema change and a UI change stay
  separate.
- Use English for repository-facing text (PRs, commits, issues, review
  comments, docs, code comments). App translations stay in their languages.
- Reference related issues neutrally with `Refs #N`; maintainers decide when an
  issue closes.
- Show your verification: BLE → hardware; analytics → method + test; UI →
  design tokens only.
- Keep generated artifacts out of git (`android/app/build/`, `.gradle/`,
  `*.apk`, `local.properties`).
- Version: bump `versionName`/`versionCode` in
  `android/app/build.gradle.kts` deliberately (SemVer; parts are counters, not
  decimals).

## Docs

- [README.md](README.md) — what the app is and how to build it.
- [docs/SCOPE.md](docs/SCOPE.md) — what the fork deliberately excludes.
- [docs/ANDROID.md](docs/ANDROID.md) — app structure and workflows.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — layers and data flow.
- [docs/BUILD.md](docs/BUILD.md) — building, signing, installing.
- [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md) — the full contributor guide.
- [docs/PROTOCOL_IMPLEMENTATION.md](docs/PROTOCOL_IMPLEMENTATION.md) — the
  Android protocol implementation map.
