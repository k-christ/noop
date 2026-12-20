# Build and install

## Requirements

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 | Gradle's `sourceCompatibility`/`jvmTarget` are 17 |
| Android SDK | platform 34 and 35 | `compileSdk = 35`, `targetSdk = 34` |
| Android build-tools | 34.0.0 | |
| Gradle | 8.7 | provided by `android/gradlew`; do not install a system Gradle |
| Device | Android 8.0 (API 26)+ | with Bluetooth LE |

On Linux the Android SDK can come from Android Studio or the command-line
tools. Point the build at it with `android/local.properties` (gitignored):

```properties
sdk.dir=/path/to/Android/Sdk
```

or export `ANDROID_HOME`.

## Build

```bash
cd android
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

For a release build:

```bash
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

A real release requires `android/keystore.properties`; without it the build
refuses unless you pass `-PstagingRelease`, which produces a debug-key staging
APK under the `.staging` application id.

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug builds use `com.kchrist.poop.debug`, so they coexist with a release
install (`com.kchrist.poop`) and keep separate data. Launch with:

```bash
adb shell am start -n com.kchrist.poop.debug/com.noop.ui.MainActivity
```

On the phone, enable Bluetooth and grant the Nearby devices permission when
onboarding asks. Pair the WHOOP strap from the app (Live/Devices), not from the
system Bluetooth list, unless the app tells you to clear a stale pairing.

## Running the tests

```bash
cd android
./gradlew testDebugUnitTest        # all JVM unit tests
./gradlew testDebugUnitTest --tests "com.noop.data.*"   # one package
```

Python tooling tests (from the repository root):

```bash
python3 -m unittest discover -s Tools -p 'test_*.py'
cd Tools/linux-capture && python3 -m unittest discover -p 'test_*.py'
```

## Troubleshooting

- **`sqlite3.h not found` / native SQLite errors:** this project uses Room's
  bundled Android SQLite at runtime; JVM tests should not need a system
  SQLite. If a tool build asks for one, install `libsqlite3-dev`.
- **`aapt2 … Exec format error` on arm64 Linux:** Google's build-tools are
  x86-64 binaries. Install `qemu-user-static` and `binfmt-support`, or build on
  an x86-64 host.
- **Dependency verification failed:** a new artifact needs its checksum in
  `android/gradle/verification-metadata.xml`. Confirm the artifact is
  legitimate, then add it.
- **Lockfile changed:** `./gradlew :app:dependencies --write-locks`, then
  review the diff.

## Continuous integration

`android.yml` runs `assembleDebug` and `testDebugUnitTest` on Ubuntu.
`tools-python.yml` runs the Python tooling tests. Neither can test Bluetooth;
hardware behaviour must be checked on a real strap.
