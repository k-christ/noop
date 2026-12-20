package com.noop.data

import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File

/**
 * #1014 defence-in-depth: a Room open-helper factory whose ONLY behavioural change is corruption
 * handling. The platform DEFAULT — androidx.sqlite routes SQLITE_CORRUPT to
 * [SupportSQLiteOpenHelper.Callback.onCorruption], whose base implementation mirrors Android's
 * `DefaultDatabaseErrorHandler` — silently DELETES the corrupt database file. For NOOP that means
 * permanently destroying already-acked strap history the strap will never re-send, without the user
 * ever seeing a byte of it. Confirmed absent in this app before #1014: nothing overrode
 * onCorruption, so the delete-on-corruption default applied.
 *
 * The factory wraps the stock [FrameworkSQLiteOpenHelperFactory] and delegates every lifecycle
 * callback (configure/create/migrate/open) to Room's real callback UNCHANGED, so migrations behave
 * exactly as before. Only `onCorruption` is replaced: it logs loudly, closes the handle, and moves
 * the corrupt file aside to a TIMESTAMPED `.corrupt.<epochMillis>` quarantine (best-effort), keeping
 * the newest [MAX_CORRUPT_QUARANTINES] and pruning older ones so a crash loop can't multiply 100 MB
 * files (#661). It never silently discards the newest corrupt copy — repeated corruption preserves
 * the latest (most recovery-worthy) data, not just the first. The trade-off is deliberate and matches
 * [WhoopDatabase]'s no-destructive-fallback doctrine: the app may then fail to open the store (the
 * user sees an error instead of a silently empty app), but the corrupt file survives for
 * backup/recovery instead of vanishing.
 *
 * `allowDataLossOnRecovery` is pinned FALSE for the same reason: androidx's recovery path deletes
 * the file when an open fails, which is exactly the destruction this factory exists to prevent.
 */
class CorruptionPreservingOpenHelperFactory(
    private val delegate: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val preserving = SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
            .name(configuration.name)
            .callback(PreservingCallback(configuration.callback))
            .noBackupDirectory(configuration.useNoBackupDirectory)
            .allowDataLossOnRecovery(false)
            .build()
        return delegate.create(preserving)
    }

    /** Delegates everything to Room's callback except the destructive corruption default. */
    private class PreservingCallback(
        private val roomCallback: SupportSQLiteOpenHelper.Callback,
    ) : SupportSQLiteOpenHelper.Callback(roomCallback.version) {
        override fun onConfigure(db: SupportSQLiteDatabase) = roomCallback.onConfigure(db)
        override fun onCreate(db: SupportSQLiteDatabase) = roomCallback.onCreate(db)
        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
            roomCallback.onUpgrade(db, oldVersion, newVersion)
        override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
            roomCallback.onDowngrade(db, oldVersion, newVersion)
        override fun onOpen(db: SupportSQLiteDatabase) = roomCallback.onOpen(db)

        override fun onCorruption(db: SupportSQLiteDatabase) {
            // Do NOT call super — the base implementation DELETES the file outright (non-resendable strap
            // history gone without a trace). Instead QUARANTINE the corrupt file aside and let the store
            // recreate a fresh one, so the app OPENS instead of crash-looping on every launch. #1014
            // (wanxorg): 8.2.0 preserved the file but left it in place, so the very next open re-hit the
            // same corruption and the app crashed on startup until a reinstall. Moving the original out of
            // the way keeps the crash-recovery the platform default gives (next open finds no file → clean
            // rebuild) WITHOUT the silent data loss — the corrupt copy stays as `*.corrupt` for recovery.
            val path = runCatching { db.path }.getOrNull()
            Log.e(
                "WhoopDatabase",
                "SQLite reported corruption in $path — quarantining it to *.corrupt.<epoch> and recreating " +
                    "a fresh store. The corrupt copy is kept; restore from a backup to get your data back.",
            )
            runCatching { db.close() }
            if (path != null && path != ":memory:") {
                val original = File(path)
                if (original.exists()) {
                    // #661: quarantine under a TIMESTAMPED name and keep the newest few, instead of a
                    // single fixed `.corrupt` slot. The old single-slot logic kept the FIRST corrupt copy
                    // and deleted every later one — but a later corruption is a rebuilt store that has
                    // banked new non-resendable strap history since, so the copy it dropped was the most
                    // recovery-worthy. Keeping the newest N caps disk (a crash loop can't multiply files)
                    // AND preserves the latest data plus a couple of priors for diagnosing a recurring
                    // corruption path.
                    val dir = original.parentFile
                    val dbName = original.name
                    val existing = dir?.listFiles()?.map { it.name }
                        ?.filter {
                            it.startsWith("$dbName.corrupt.") &&
                                it.substringAfterLast(".corrupt.").toLongOrNull() != null
                        } ?: emptyList()
                    val plan = planCorruptQuarantine(dbName, existing, System.currentTimeMillis())
                    val preserved = File(dir, plan.quarantineName)
                    // Move (not copy) so the original is gone and the next open rebuilds clean; fall back
                    // to copy+delete if rename fails (e.g. across a storage boundary).
                    if (!runCatching { original.renameTo(preserved) }.getOrDefault(false)) {
                        // Cross-storage rename fallback. Copy best-effort (overwrite=true so a same-
                        // millisecond re-entry of the same corrupt lineage still lands), then drop the
                        // original EITHER WAY: leaving a corrupt file on the live path re-hits corruption
                        // and crash-loops the app on every launch (#1014). Preservation is best-effort.
                        runCatching { original.copyTo(preserved, overwrite = true) }
                        runCatching { original.delete() }
                    }
                    // Move the WAL/SHM sidecars ALONGSIDE the quarantine rather than deleting them: the WAL
                    // can hold the most recent un-checkpointed writes (the newest strap data). The move
                    // still clears the live path, so the fresh rebuild can't inherit a stale write-ahead log.
                    moveSidecarBesideQuarantine("$path-wal", "${preserved.path}-wal")
                    moveSidecarBesideQuarantine("$path-shm", "${preserved.path}-shm")
                    // Prune the oldest quarantines beyond the cap (+ their moved sidecars).
                    plan.evict.forEach { name ->
                        val stale = File(dir, name)
                        runCatching { stale.delete() }
                        runCatching { File("${stale.path}-wal").delete() }
                        runCatching { File("${stale.path}-shm").delete() }
                    }
                } else {
                    // No original to quarantine — clear any orphan sidecars so the fresh rebuild is clean.
                    runCatching { File("$path-wal").delete() }
                    runCatching { File("$path-shm").delete() }
                }
            }
        }
    }
}

/** #661: at most this many `.corrupt.<epoch>` quarantines survive (newest kept), bounding disk on a
 *  repeated-corruption crash loop while preserving the latest copies for recovery/diagnosis. */
internal const val MAX_CORRUPT_QUARANTINES = 3

internal data class CorruptQuarantinePlan(
    val quarantineName: String,
    val evict: List<String>,
)

/**
 * #661: name the new corrupt-DB quarantine (`<dbName>.corrupt.<epochMillis>`) and decide which OLD
 * quarantines to evict so at most [keep] survive (newest by embedded epoch). Pure / filesystem-free so
 * it is unit-tested directly. [existing] must already be filtered to `<dbName>.corrupt.<digits>` names.
 * The just-created quarantine is never evicted, even if [keep] is 0.
 */
internal fun planCorruptQuarantine(
    dbName: String,
    existing: List<String>,
    nowMillis: Long,
    keep: Int = MAX_CORRUPT_QUARANTINES,
): CorruptQuarantinePlan {
    val quarantineName = "$dbName.corrupt.$nowMillis"
    fun epochOf(name: String): Long = name.substringAfterLast(".corrupt.").toLongOrNull() ?: 0L
    val evict = (existing + quarantineName)
        .distinct()
        .sortedByDescending { epochOf(it) }
        .drop(keep.coerceAtLeast(0))
        .filter { it != quarantineName }
    return CorruptQuarantinePlan(quarantineName, evict)
}

/** Best-effort move of a WAL/SHM sidecar next to its quarantined DB (rename, else copy+delete). */
private fun moveSidecarBesideQuarantine(fromPath: String, toPath: String) {
    val src = File(fromPath)
    if (!src.exists()) return
    val dst = File(toPath)
    if (!runCatching { src.renameTo(dst) }.getOrDefault(false)) {
        // Best-effort preserve, then ALWAYS clear the live sidecar: a stale WAL left on the live path
        // can be applied to the freshly-rebuilt DB (WAL identity is salt-based only), re-injecting
        // corrupt pages. Keeping the rebuild clean wins over preserving an un-movable sidecar.
        runCatching { src.copyTo(dst, overwrite = true) }
        runCatching { src.delete() }
    }
}
