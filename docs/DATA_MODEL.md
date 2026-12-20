# Data model

`poop` stores everything in one Room database, `noop_whoop.db` (the file name is
internal; the app id is `com.kchrist.poop`). The schema is defined by the Room
entities under `android/app/src/main/java/com/noop/data` and is at **version
1**, with no migration history. Room's exported schema is committed at
`android/app/src/test/resources/roomSchemas/com.noop.data.WhoopDatabase/1.json`
and byte-checked by `WhoopDatabaseSchemaTest`.

## Source ids

Every stored row carries a `deviceId`:

| id | Meaning |
|---|---|
| `my-whoop` | the canonical WHOOP source (WHOOP CSV import, and live data before a strap gets its own id) |
| `whoop-<serial>` | a paired strap's own id after identity adoption |
| `<strap>-noop` | a score computed on-device from that strap's streams |
| `noop-mood`, `noop-journal`, … | the user's own check-ins and logs |
| `nutrition-csv` | the nutrition series |

`WhoopRepository.importedSourceIdsFor(active)` returns the active strap id ∪
`my-whoop` (active first), and `computedSourceIdsFor` maps that to the `-noop`
siblings. Reads use the union so a re-added strap never orphans history.

## Tables

### Raw strap streams (one row per sample)

| Entity / table | Key | Contents |
|---|---|---|
| `HrSample` / `hrSample` | (deviceId, ts) | heart rate, bpm |
| `RrInterval` / `rrInterval` | (deviceId, ts, rrMs, seq) | beat-to-beat intervals, source channel, suspect flag |
| `EventRow` / `event` | (deviceId, ts, kind) | strap events, battery, alarms, markers |
| `BatterySample` / `batterySample` | (deviceId, ts) | battery level |
| `Spo2Sample` / `spo2Sample` | (deviceId, ts) | raw red/IR ADC |
| `SkinTempSample` / `skinTempSample` | (deviceId, ts) | raw temperature |
| `StepSample` / `stepSample` | (deviceId, ts) | step counter + activity class |
| `SleepStateSampleEntity` | (deviceId, ts) | raw sleep-state flags |
| `RespSample` / `respSample` | (deviceId, ts) | respiration raw |
| `GravitySample` / `gravitySample` | (deviceId, ts) | motion vector |
| `PpgHrSample`, `PpgWaveformSampleEntity`, `EcgWaveformSampleEntity`, `V18AuxSampleEntity` | (deviceId, ts[, sequence]) | optical HR, PPG/ECG waveforms, v18 aux bytes |

### Derived and cached

| Entity / table | Key | Contents |
|---|---|---|
| `DailyMetric` / `dailyMetric` | (deviceId, day) | the per-day rollup: Charge, Effort, Rest, HRV, RHR, respiration, SpO₂, skin temp, sleep totals/stages, steps, calories |
| `SleepSession` / `sleepSession` | (deviceId, startTs) | one night/nap with stages JSON and edit flags |
| `WorkoutRow` / `workout` | (deviceId, startTs, sport) | sessions: HR, calories, strain, distance, route, zones, steps |
| `MetricSeriesRow` / `metricSeries` | (deviceId, day, key) | long-format derived series (readiness, stress, vitality, …) |
| `ScoreInputProvenanceRow` | (deviceId, day, key) | which source produced a score input |
| `DayOwnershipRow` | day | the locked owner of a day's scores |
| `JournalEntry` / `journal` | (deviceId, day, question) | journal answers |
| `DismissedWorkout`, `DismissedSleep` | natural rows | user dismissals |
| `PairedDeviceRow` / `pairedDevice` | id | the strap registry (brand, model, status, capabilities) |
| `LiveSessionRow` | id | live session snapshots |
| Lifting entities (`LiftExerciseRow`, `LiftProgramRow`, `LiftProgramItemRow`, `LiftSessionRow`, `LiftSetEntity`) | natural keys | saved programs and sessions |

Preferences that are not relational data (units, toggles, profile, calibration)
live in `SharedPreferences` via the `*Prefs` / `ProfileStore` objects.

## Read paths

- `WhoopRepository.daysMerged(deviceId)` merges imported over computed per day.
- `daysMergedFlow` / `recentDaysMergedFlow` are the reactive variants used by
  the dashboard (the recent one is capped).
- `resolvedSeries(key, source, …)` resolves a metric across candidate sources
  in the documented precedence (`sourceCandidates`).
- `WhoopRepository.mergeDaily`, `mergeSleep` and `resolveFirstWins` are the
  pure merge rules, unit-tested on the JVM.
