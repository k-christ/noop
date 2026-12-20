# Contributing

`poop` is an Android-only, WHOOP-only fork of poop. Contributions that keep it
that way are welcome.

## Before you start

- Read [SCOPE.md](SCOPE.md). A PR that re-adds a platform, a device brand or a
  non-WHOOP import is out of scope.
- Check for an existing issue. Non-trivial work (a new BLE command, a scoring
  change, a schema change) should be discussed in an issue first.
- One concern per PR: keep a protocol change, a schema change and a UI change
  separate.

## Setup

```bash
# JDK 17 + Android SDK (platforms 34/35, build-tools 34.0.0)
cd android
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # or export ANDROID_HOME
./gradlew testDebugUnitTest
```

See [BUILD.md](BUILD.md) for details.

## What CI checks

| Workflow | Check |
|---|---|
| `android.yml` | `assembleDebug` + `testDebugUnitTest` |
| `tools-python.yml` | Python tooling tests under `Tools/` |
| `source-hygiene.yml` | Detached doc comments |
| `i18n-coverage.yml` | Translation coverage on the diff |

Run these locally before pushing:

```bash
cd android && ./gradlew testDebugUnitTest
cd ..
python3 -m unittest discover -s Tools -p 'test_*.py'
python3 Tools/doc_comment_lint.py
python3 Tools/i18n_audit.py --ci HEAD
```

## Code rules

### BLE / strap safety

- Never add a **destructive** command: firmware/DFU, ship mode, power cycle,
  force trim, fuel-gauge reset, or anything that can brick, wipe or
  permanently alter the device.
- A new non-trivial command is issue-first: justify why it is reversible,
  confirmation-gate it, never send it automatically, and document its payload
  and on-device verification.
- CRC-gate every inbound frame. No hardcoded hex frame bytes in app code;
  protocol facts live in the decoders/schema.
- `didBond` is load-bearing beyond the handshake. If you deliberately leave a
  strap unbonded, check the bond watchdog, never-bonded detector and
  bond-refusal give-up.

### Diagnostics

A diagnostic may only assert what it can attribute. Name what was observed,
not what it might mean. Do not blame the strap for a local failure. Keep
rare-event evidence always-on and gate verbose per-sync readouts behind the
Test Centre.

Two readouts of one fact must not be able to disagree: resolve both from one
gated funnel and one clock (the Alarms screen is the worked example).

### Data and analytics

- Physiological signals derived from raw sensor data must be validated against
  a **varying** input, not one matching night. Until then, land them as
  instrumentation or behind a default-off Experimental toggle.
- Analytics maths belongs in `com.noop.analytics` with a pure JVM test.
- Device-family questions go through `DeviceFamily.forRegistryModel`.

### Room schema

The database is at version 1 with no migration history (this fork has no
legacy-data contract). After changing entities:

```bash
cd android && ./gradlew compileDebugKotlin
cp app/build/generated/roomSchemas/com.noop.data.WhoopDatabase/1.json \
   app/src/test/resources/roomSchemas/com.noop.data.WhoopDatabase/1.json
./gradlew testDebugUnitTest --tests "com.noop.data.WhoopDatabaseSchemaTest"
```

Never reintroduce a migration chain without an explicit maintainer decision.

### UI

Use only the design tokens in `com.noop.ui`: `Palette`, `NoopType`, `Metrics`
and the shared components. No hardcoded colours, fonts or spacing.

### Imports and files

- Only the WHOOP CSV import/export is supported (see SCOPE.md).
- Keep generated artifacts out of git (`android/app/build/`, `.gradle/`,
  `*.apk`, `local.properties`).

## Translations

The app ships many languages under `android/app/src/main/res/values-*`. New
user-facing strings go in `values/strings.xml`; run the i18n audit before
pushing. English is the source language.

## Commit and PR conventions

- English for commit messages, PR text, issues, comments and docs.
- Reference issues neutrally (`Refs #123`); maintainers decide when an issue
  closes.
- Say how you verified it: BLE → which strap and what was tested on hardware;
  analytics → the method and its test; UI → tokens only.
- Bump `versionName`/`versionCode` in `android/app/build.gradle.kts` only in a
  release PR.

## License

By opening a PR you agree your contribution is licensed under the repository's
[PolyForm Noncommercial 1.0.0](../LICENSE).
