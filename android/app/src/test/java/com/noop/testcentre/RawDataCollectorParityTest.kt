package com.noop.testcentre

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Android half of the shared feature-level raw-data collector parity guard. */
class RawDataCollectorParityTest {
    private val oracleBytes: ByteArray
        get() = requireNotNull(javaClass.classLoader!!.getResourceAsStream("raw_data_collector_parity.json"))
            .use { it.readBytes() }

    private fun repoRoot(): File {
        var cursor = File(System.getProperty("user.dir") ?: ".").canonicalFile
        repeat(4) {
            if (File(cursor, "android/app/src/main").isDirectory) return cursor
            cursor = cursor.parentFile ?: cursor
        }
        error("repository root not found from ${System.getProperty("user.dir")}")
    }

    @Test fun androidSurfaceStillImplementsEveryDeclaredCapability() {
        val root = repoRoot()
        val source = listOf(
            "android/app/src/main/java/com/noop/testcentre/GroundTruthCollector.kt",
            "android/app/src/main/java/com/noop/testcentre/ImuSessionFileStore.kt",
            "android/app/src/main/java/com/noop/testcentre/ImuSessionFileStore.kt",
            "android/app/src/main/java/com/noop/data/WhoopDatabase.kt",
            "android/app/src/main/java/com/noop/data/Entities.kt",
            "android/app/src/main/java/com/noop/data/WhoopRepository.kt",
            "android/app/src/main/java/com/noop/ui/GroundTruthCollectorScreen.kt",
            "android/app/src/main/java/com/noop/ble/WhoopBleClient.kt",
            "android/app/src/main/res/values/strings.xml",
        ).joinToString("\n") { File(root, it).readText() }
        val capabilities = JSONObject(oracleBytes.toString(Charsets.UTF_8)).getJSONObject("capabilities")
        for (name in capabilities.keys()) {
            val markers = capabilities.getJSONObject(name).getJSONArray("kotlin")
            for (index in 0 until markers.length()) {
                val marker = markers.getString(index)
                assertTrue("Android collector lost $name marker: $marker", source.contains(marker))
            }
        }
    }

    @Test fun androidExemptsALiveEcgRecordFromTheImuFailSafe() {
        val source = File(repoRoot(), "android/app/src/main/java/com/noop/ble/WhoopBleClient.kt").readText()
        val signature = source.indexOf("private fun stopUnexpectedRealtimeImu")
        assertTrue("stopUnexpectedRealtimeImu not found", signature >= 0)
        val logLine = source.indexOf("log(\"Raw IMU fail-safe:", signature)
        assertTrue("the fail-safe's log line not found after its signature", logLine > signature)
        val body = source.substring(signature, logLine)
        assertTrue(
            "the fail-safe must still key on the realtime types the exemption narrows",
            body.contains("if (type != 43 && type != 51) return"),
        )
        assertTrue(
            "the ECG exemption must sit INSIDE stopUnexpectedRealtimeImu, not merely in the file",
            body.contains("if (Whoop5Ecg.r17FromFrame(frame) != null) return"),
        )
    }
}
