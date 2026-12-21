# Android app

`poop` ships as one Android app: Kotlin, Jetpack Compose, Room and Gradle.
Application id `com.kchrist.poop`; Kotlin namespace `com.noop`. Minimum SDK 26
(Android 8.0), target SDK 34, compiled against SDK 35.

The module lives in `android/app`.

## Layout

```
android/
├── app/
│   ├── build.gradle.kts        # namespace com.noop, applicationId com.kchrist.poop
│   ├── gradle.lockfile        # pinned dependency graph
│   └── src/
│       ├── main/              # the whole app
│       │   ├── java/com/noop/
│       │   │   ├── analytics/    # scoring maths (HRV, Charge, Effort, Rest, sleep, stress)
│       │   │   ├── ble/          # WHOOP transport, bonding, offload, services
│       │   │   ├── collect/      # live/backfill plumbing
│       │   │   ├── data/         # Room entities, DAOs, repository
│       │   │   ├── ingest/       # WHOOP CSV import/export, raw + route exports
│       │   │   ├── protocol/     # frame decoding, command/event schema
│       │   │   ├── ui/           # Compose screens, navigation, view model
│       │   │   ├── widget/       # Glance widgets
│       │   │   ├── notif/        # notifications and wrist alerts
│       │   │   ├── alarm/        # smart alarm and wind-down scheduling
│       │   │   └── location/     # GPS workout sessions
│       │   └── res/            # resources and translations
│       ├── debug/             # debug-only overrides (launcher label)
│       └── test/              # JVM unit tests
└── gradle/
```

## Build variants

There are no product flavors. Two build types:

| Variant | Application id | Notes |
|---|---|---|
| `debug` | `com.kchrist.poop.debug` | debuggable, installs beside the release app |
| `release` | `com.kchrist.poop` | the shipped app |
| release with `-PstagingRelease` | `com.kchrist.poop.staging` | debug-key staging artifact for fork testing builds |

The app has no launcher icon of its own: the manifest declares no `icon`, so
Android draws its default placeholder.

## Screens and navigation

`AppRoot.kt` owns the `NavHost`, the bottom bar and the More page. The bar
carries Today · Sleep · Trends · More; everything else is reached from More.

- **More** is searchable and grouped into Body, Insights, Data and App.
  Developer surfaces (Test Centre, Ground Truth, Steps Calibration) sit in an
  Advanced group that appears only after Developer mode is enabled in
  Settings → About.
- **Hubs** keep related screens together: Health (monitor, vitals, heart
  rhythm, hydration) and Insights (What Moves You, Explore, Compare, Behaviour
  effects).
- **Today** has two pages: the dashboard (hero scores, quick actions,
  synthesis, key metrics) and a detail page (`today_detail`) with the remaining
  sections. One customization sheet covers section order, dashboard cards, key
  metrics and cards hosted from other tabs.
- **Settings** is a searchable index; each row opens one card group (Profile,
  Appearance, Units, Strap, Charge, Health & Wellness, Data, Advanced, About).

`MainActivity` hosts the Compose tree; `AppViewModel` is the single app-wide
view model over the BLE client and repository.

## Data flow

1. **BLE** (`ble/WhoopBleClient`) connects to the strap, bonds, streams live HR
   and offloads history through `Backfiller`.
2. **Protocol** (`protocol/`) turns frames into typed records.
3. **Store** (`data/`) writes them to Room: raw streams, daily metrics, sleep
   sessions, workouts, journal, devices.
4. **Analytics** (`analytics/`) scores nights and days, writing computed rows
   under the `-noop` source sibling.
5. **UI** (`ui/`) reads merged flows from `WhoopRepository` and renders them.

`WhoopRepository` merges the imported strap source with its computed sibling
per day; imports win field-by-field, computed rows gap-fill.

## Signing and release

- Debug builds use `android/fork-debug.keystore` when present.
- Release builds need `android/keystore.properties` (`storeFile`,
  `storePassword`, `keyAlias`, `keyPassword`) and the private release keystore.
  Without it, a real release build is refused; `-PstagingRelease` builds a
  debug-key staging APK for the testing workflow instead.
- Release publishing works either through the `Release build` GitHub Actions
  workflow (signing material comes from repository secrets) or locally via
  `./android/release.sh` (uses `android/keystore.properties`). Both publish a
  signed `com.kchrist.poop` APK named `poop-android-v<VER>.apk` for Obtainium.
- No Play Store distribution: the app is sideloaded. Setup details are in
  [BUILD.md](BUILD.md).

## Tests

JVM unit tests live in `android/app/src/test` and run without a device:

```bash
cd android
./gradlew testDebugUnitTest
```

Room schema export: `android/app/build/generated/roomSchemas` is byte-checked
against the committed `src/test/resources/roomSchemas` by
`WhoopDatabaseSchemaTest`. After editing entities, copy the regenerated
`1.json` over the committed one.

Instrumented tests, if added, need a device and are not part of CI.

## Troubleshooting

- **Wrong SDK/JDK:** set `JAVA_HOME` to a JDK 17 and point `local.properties`
  (`sdk.dir=…`) or `ANDROID_HOME` at the Android SDK.
- **Dependency verification failure:** update
  `android/gradle/verification-metadata.xml` for the new artifact after
  reviewing the lockfile diff.
- **Lockfile mismatch:** `./gradlew :app:dependencies --write-locks` after an
  intentional dependency change.
- **Room schema test fails:** regenerate the export (a compile does it) and
  copy `1.json` to the test resources.
