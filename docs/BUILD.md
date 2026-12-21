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
APK under the `.staging` application id. Never ship the staging APK as the
real app.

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

## Release signing (once)

Release APKs published for Obtainium must all be signed with the same private
key under the real application id `com.kchrist.poop`. If that key is lost,
installed copies cannot be updated; they have to be uninstalled first. Back up
both `release.keystore` and its passwords somewhere safe.

From the `android/` directory:

```bash
keytool -genkeypair -v -keystore release.keystore -alias poop \
  -keyalg RSA -keysize 4096 -validity 10000
```

Create `android/keystore.properties` (gitignored; never commit it):

```properties
storeFile=release.keystore
storePassword=change-me
keyAlias=poop
keyPassword=change-me
```

`storeFile` is resolved relative to `android/` unless it is an absolute path.
The committed `android/fork-debug.keystore` is only for debug and staging
builds; do not use it for the real `com.kchrist.poop` release.

For GitHub Actions, add these repository secrets under **Settings → Secrets
and variables → Actions**:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | `base64 -w0 android/release.keystore` |
| `ANDROID_STORE_PASSWORD` | `storePassword` from `keystore.properties` |
| `ANDROID_KEY_ALIAS` | `keyAlias` from `keystore.properties` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` from `keystore.properties` |

On macOS use `base64 -i android/release.keystore` if `-w0` is not supported.

## Publishing a release

Two equivalent paths produce the same signed `poop-android-v<VER>.apk` asset
on a non-prerelease `v<VER>` GitHub release. A release bumps both `versionName`
and `versionCode` in `android/app/build.gradle.kts`; Obtainium compares the
`versionCode`, so every published release must have a higher one.

### Release notes (required)

Before releasing, create and commit `docs/releases/v<VER>.md`. It is required
for every new release: the release workflow/script uses it as the GitHub
release body, and `Tools/appchangelog-gen.py` updates the in-app What's New
card from its front-matter. The v1.0.0 release predates this rule and has no
notes file; do not repeat that for later releases. See
[docs/releases/README.md](releases/README.md) for the format.

### Option A — GitHub Actions

1. Push `main`.
2. Open **Actions → Release build → Run workflow**.
3. Pick the version bump (`patch`, `minor`, `major`, or `none`) or enter an
   explicit version override, then run it.

`.github/workflows/fork-release.yml` checks the signing secrets first (the
`preflight` job), commits the version bump, creates the release, builds the
signed APK and attaches `poop-android-v<VER>.apk`. Missing secrets fail before
anything is changed. This uses GitHub Actions minutes; on a public repository
they are free.

The separate `fork-testing-build.yml` workflow still publishes a rolling
`testing-latest` prerelease with debug-key `.debug` and `.staging` APKs for
testing. It is not used by Obtainium's normal release update path.

### Option B — Local build and publish

Use this when Actions minutes are unavailable or you prefer building locally.
It needs a clean git working tree, `gh` authenticated against the repository,
`android/keystore.properties` and the release keystore, plus JDK 17 and the
Android SDK in the environment.

```bash
# from the repository root
./android/release.sh --bump patch
# or: ./android/release.sh --version 1.2.0
# or build locally without pushing/publishing:
./android/release.sh --bump patch --build-only
```

The script mirrors the workflow: bumps and commits the version, updates
What's New if notes exist, runs `./gradlew assembleRelease`, verifies the APK
with `apksigner` and `aapt2` (`com.kchrist.poop`, version name/code), pushes
the commit, and creates or refreshes the GitHub release with the APK attached.
`--draft` creates a draft release instead of publishing immediately.

The built asset is also left at
`android/app/build/outputs/apk/release/dist/poop-android-v<VER>.apk` (ignored
by git).

## Obtainium

1. In Obtainium, add `https://github.com/k-christ/noop` as a GitHub source.
2. Set the APK filter to `poop-android-v.*\.apk` (so testing/debug assets can
   never be chosen).
3. Leave prereleases disabled; enable update checking as desired.
4. If you previously installed `com.kchrist.poop.staging` or
   `com.kchrist.poop.debug`, uninstall it first. Obtainium can only update an
   app with the same application id, and only when the signing key matches.

The app's Settings → Check for updates calls
`https://api.github.com/repos/k-christ/noop/releases/latest`, so it reports the
same non-prerelease release that Obtainium sees when the repository is public.
For a private repository, configure a GitHub token in Obtainium; the in-app
check stays unauthenticated and simply reports that the check failed.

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
`tools-python.yml` runs the Python tooling tests. `fork-release.yml` is the
manual release workflow described above. None of them can test Bluetooth;
hardware behaviour must be checked on a real strap.
