package com.noop.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Local Room database: WHOOP raw streams, the derived daily cache and the user's own saved data.
 *
 * This fork starts its schema at version 1 and carries no migration history: it has no legacy-data
 * compatibility contract, and the app identity changed with the fork, so there is no older database to
 * upgrade. Schema changes are made by editing the entities; Room exports the result and
 * [WhoopDatabaseSchemaTest] byte-checks the committed copy so a change is visible in review.
 */
@Database(
    entities = [
        DeviceRow::class,
        HrSample::class,
        RrInterval::class,
        EventRow::class,
        BatterySample::class,
        Spo2Sample::class,
        SkinTempSample::class,
        StepSample::class,
        SleepStateSampleEntity::class,
        RespSample::class,
        GravitySample::class,
        DailyMetric::class,
        SleepSession::class,
        MetricSeriesRow::class,
        ScoreInputProvenanceRow::class,
        JournalEntry::class,
        WorkoutRow::class,
        DismissedWorkout::class,
        DismissedSleep::class,
        AppleDaily::class,
        PpgHrSample::class,
        PairedDeviceRow::class,
        DayOwnershipRow::class,
        LiveSessionRow::class,
        PpgWaveformSampleEntity::class,
        EcgWaveformSampleEntity::class,
        V18AuxSampleEntity::class,
        AppleStepHour::class,
        LiftExerciseRow::class,
        LiftProgramRow::class,
        LiftProgramItemRow::class,
        LiftSessionRow::class,
        LiftSetEntity::class,
    ],
    version = 1,
    // ON so Room's KSP processor writes the generated schema (every table's exact `CREATE TABLE`,
    // columns in declaration order with affinity/NOT NULL/default, PK and indices) as JSON. That export
    // is what lets a plain JVM test — no device, no Robolectric — read the REAL schema and compare it
    // against the committed copy (`WhoopDatabaseUpgradeTest`). Written to the build directory, not the
    // repo (see `room.schemaLocation` in app/build.gradle.kts). Enabling the export changes NO runtime
    // behaviour: it emits a build artifact and nothing else. In particular it does NOT reinstate a
    // destructive migration fallback — the reasoning below stands unchanged.
    exportSchema = true,
)
abstract class WhoopDatabase : RoomDatabase() {
    abstract fun whoopDao(): WhoopDao

    companion object {
        const val DB_NAME = "noop_whoop.db"
        /** Room schema version — MUST equal the `@Database(version = …)` above. */
        const val SCHEMA_VERSION = 1

        @Volatile
        private var instance: WhoopDatabase? = null

        /** Process-wide singleton. Safe to call from any thread. */
        fun get(context: Context): WhoopDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        /**
         * Close and forget the singleton so all file handles on [DB_NAME] are released.
         * The next [get] call rebuilds against whatever file is on disk.
         */
        fun close() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        private fun build(appContext: Context): WhoopDatabase =
            Room.databaseBuilder(appContext, WhoopDatabase::class.java, DB_NAME)
                // #1014: replace ONLY the corruption handling of the default open-helper. The
                // platform default silently DELETES a corrupt database file (non-resendable strap
                // history gone without a trace); this factory logs + preserves the file instead.
                // Every migration/lifecycle callback is delegated to Room unchanged.
                .openHelperFactory(CorruptionPreservingOpenHelperFactory())
                // A FRESH install builds the schema at version 1 and runs no migrations, so seed the
                // canonical WHOOP registry row on create too (idempotent INSERT OR IGNORE), otherwise a
                // first-ever install would not list its WHOOP in Devices until a scan re-added it.
                // #548: no calibrated SpO₂ in the seed (import-only).
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val now = System.currentTimeMillis() / 1000
                        db.execSQL(
                            "INSERT OR IGNORE INTO `pairedDevice` " +
                                "(`id`, `brand`, `model`, `nickname`, `sourceKind`, `capabilities`, " +
                                "`status`, `addedAt`, `lastSeenAt`) VALUES " +
                                "('my-whoop', 'WHOOP', 'WHOOP', NULL, 'liveBLE', " +
                                "'${WhoopLiveCapabilities.encoded("WHOOP")}', 'active', $now, $now)",
                        )
                    }
                })
                .build()
    }
}
