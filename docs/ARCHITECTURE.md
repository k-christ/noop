# Architecture

`poop` is a standalone, fully **offline** Android companion for WHOOP 4.0 and
5.0/MG straps. It talks to the strap over Bluetooth LE, stores everything
on-device in SQLite (Room), and computes recovery, strain, HRV, sleep and stress
locally. There is no WHOOP cloud, no account, and no server of our own.

> **Not affiliated with WHOOP.** This is an independent interoperability
> project built on community reverse-engineering of the strap's Bluetooth
> protocol. It is **not a medical device** and produces **approximate**
> physiological estimates that must not be used for diagnosis or treatment.
> See [`DISCLAIMER.md`](../DISCLAIMER.md) and [`ATTRIBUTION.md`](../ATTRIBUTION.md).

## The big picture

The system is a one-directional pipeline. Bytes arrive from the strap (or from
a WHOOP CSV export), get decoded into typed rows, land durably in SQLite, are
read back through a thin repository, are turned into daily metrics by pure
analytics functions, and finally render in Compose. Nothing is sent
off-device.

```
WHOOP strap (4.0 / 5.0 MG)
   BLE GATT notifications
        │
        ▼
WhoopBleClient ──► protocol decoders ──► StreamBatch / Streams
        │                                    │
        │ live HR / events                   ▼
        ▼                          WhoopRepository ──► Room (SQLite)
     LiveState                              │
                                            ▼
                                     AnalyticsEngine / IntelligenceEngine
                                     (sleep, Charge, Effort, Rest, stress…)
                                            │
                                            ▼
                                     AppViewModel ──► Compose screens
```

Three producers converge on the same database: the **live** BLE path, the
**historical** offload path, and the **WHOOP CSV import**. All readers go
through `WhoopRepository`.

## Layers

| Layer | Package | Responsibility |
|---|---|---|
| Protocol | `com.noop.protocol` | Frame parsing, CRC, historical record decoding, command/event schema. Pure Kotlin, no Android types. |
| BLE | `com.noop.ble` | `WhoopBleClient` (connect, bond, live HR, offload routing), `Backfiller` (historical state machine), `WhoopConnectionService` (foreground keep-alive), `HrBroadcaster` (standard 0x180D peripheral). |
| Collection | `com.noop.collect` | Live buffers and the write path into the store. |
| Storage | `com.noop.data` | Room entities/DAOs, `WhoopRepository` (merged reads), `DeviceRegistry`, preferences-backed stores. |
| Ingest | `com.noop.ingest` | `WhoopCsvImporter` / `WhoopCsvExporter`, `RawSensorExport`, `RouteExport` (GPX/FIT). |
| Analytics | `com.noop.analytics` | Pure scoring: HRV, Charge (recovery), Effort (strain), Rest (sleep performance), sleep staging, stress, readiness, fitness age, vitality, calories, fusion. |
| UI | `com.noop.ui` | `MainActivity`, `AppRoot` navigation, `AppViewModel`, Compose screens, design tokens. |
| Background | `com.noop.widget`, `com.noop.notif`, `com.noop.alarm`, `com.noop.location` | Widgets, notifications/wrist alerts, smart alarm, GPS workout sessions. |

## Storage model

Room is the schema of record; there is no cross-platform schema oracle any
more. The database is at **version 1** with no migration history: this fork has
no legacy-data contract and ships under its own application id. The schema
export is committed under
`android/app/src/test/resources/roomSchemas/com.noop.data.WhoopDatabase/1.json`
and byte-checked by `WhoopDatabaseSchemaTest`.

Key tables: raw streams (`hrSample`, `rrInterval`, `gravitySample`, `event`,
`spo2Sample`, `skinTempSample`, `stepSample`, `respSample`, `ppgHrSample`,
`ppgWaveformSample`, `ecgWaveformSample`, `v18AuxSample`), the daily cache
(`dailyMetric`), `sleepSession`, `workout`, `journal`, `metricSeries`,
`scoreInputProvenance`, `pairedDevice`, `dayOwnership`, `liveSession` and the
lifting tables. See [DATA_MODEL.md](DATA_MODEL.md).

Two source ids matter throughout:

- `my-whoop` (or the active strap id, e.g. `whoop-<serial>`) for imported and
  live strap rows;
- `<strap>-noop` for scores poop computed on-device.

`WhoopRepository.importedSourceIdsFor` / `computedSourceIdsFor` define the
active-id ∪ canonical union so a re-added strap never orphans history.

## Scoring flow

1. `WhoopBleClient` offloads history through `Backfiller` into the raw tables.
2. `IntelligenceEngine.analyzeRecent` detects sleep, stages it, computes HRV,
   resting HR, respiration and skin temperature, then folds Charge / Effort /
   Rest and writes computed daily rows plus series points.
3. `AnalyticsEngine` holds the pure maths; `IntelligenceEngine` orchestrates
   persistence and the day-cycle views.
4. `WhoopRepository.daysMergedFlow` merges imported and computed rows for the
   dashboard.

See [ANALYTICS.md](ANALYTICS.md) for the algorithms and
[PROTOCOL_IMPLEMENTATION.md](PROTOCOL_IMPLEMENTATION.md) for the wire side.

## Privacy boundary

All processing is on-device. The only network call is the optional update
check to the public GitHub releases API (switchable in Settings). CSV/route
exports leave the device only when the user shares them. See
[PRIVACY_SECURITY.md](PRIVACY_SECURITY.md).
