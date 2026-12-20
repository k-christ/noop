# poop for Android

The Android app: Kotlin, Jetpack Compose, Room. Application id
`com.kchrist.poop` (debug builds append `.debug`), Kotlin namespace
`com.noop`.

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest   # JVM unit tests, no device needed
```

Requires JDK 17 and the Android SDK (platform 34/35, build-tools 34.0.0),
configured through `local.properties` (`sdk.dir=…`) or `$ANDROID_HOME`.

Full documentation lives in the repository root:

- [docs/ANDROID.md](../docs/ANDROID.md) — app structure, screens, data flow
- [docs/BUILD.md](../docs/BUILD.md) — build, install and troubleshooting
- [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) — layers
- [docs/SCOPE.md](../docs/SCOPE.md) — what the fork supports
