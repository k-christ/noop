package com.noop.ingest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RouteExport (GPX/FIT) encoder tests: the GPX document shape, the FIT header/CRC and coordinate
 * rounding, and the pure helpers. Byte-layout regressions are caught off-device.
 */
class RouteExportTest {

    private val route = listOf(
        RouteExport.Point(37.334900, -122.009000),
        RouteExport.Point(37.335200, -122.008400),
        RouteExport.Point(37.335900, -122.007700),
        RouteExport.Point(37.336500, -122.006900),
    )
    private val startTs = 1_723_000_000L
    private val endTs = 1_723_001_800L // +30 min

    @Test fun gpxCarriesEveryPointAsATrackpoint() {
        val gpx = String(
            RouteExport.buildGpx(route, startTs, endTs, "running").toByteArray(Charsets.UTF_8),
        )
        assertEquals(route.size, Regex("<trkpt ").findAll(gpx).count())
        assertTrue(gpx.contains("<trkseg>"))
        for (p in route) {
            val lat = String.format(java.util.Locale.US, "%.6f", p.lat)
            val lon = String.format(java.util.Locale.US, "%.6f", p.lon)
            assertTrue(gpx.contains("lat=\"$lat\" lon=\"$lon\""))
        }
    }

    @Test fun emptyGpxIsStillWellFormed() {
        val gpx = String(RouteExport.buildGpx(emptyList(), startTs, endTs, "run").toByteArray(Charsets.UTF_8))
        assertTrue(gpx.contains("<trkseg>"))
        assertTrue(gpx.trimEnd().endsWith("</gpx>"))
    }

    @Test fun fitHasValidHeaderAndCrc() {
        val bytes = RouteExport.buildFit(route, startTs, endTs, "run")
        // 12-byte header, ".FIT" at offset 8, declared data size fits, trailing CRC matches.
        assertEquals(12, bytes[0].toInt() and 0xFF)
        assertEquals('.'.code, bytes[8].toInt() and 0xFF)
        assertEquals('F'.code, bytes[9].toInt() and 0xFF)
        val dataSize = (bytes[4].toInt() and 0xFF) or ((bytes[5].toInt() and 0xFF) shl 8) or
            ((bytes[6].toInt() and 0xFF) shl 16) or ((bytes[7].toInt() and 0xFF) shl 24)
        assertEquals(12 + dataSize + 2, bytes.size) // header + body + 2-byte CRC
        val crc = (bytes[bytes.size - 2].toInt() and 0xFF) or ((bytes[bytes.size - 1].toInt() and 0xFF) shl 8)
        assertEquals(RouteExport.fitCrc(bytes.copyOfRange(0, bytes.size - 2)), crc)
    }

    @Test fun fitSemicircleHalfTiesRoundAwayFromZeroOnBothPlatforms() {
        // One-point FIT layout: record data starts at byte 50, then local header (1), timestamp (4),
        // and signed little-endian latitude (4). Exercise exact negative half-ties plus positive controls.
        val semicirclesPerDegree = 2_147_483_648.0 / 180.0
        val targets = listOf(-1.5, -0.5, 0.5, 1.5)
        val expectedPositionBytes = listOf(
            listOf(0xfe, 0xff, 0xff, 0xff), listOf(0xff, 0xff, 0xff, 0xff),
            listOf(0x01, 0x00, 0x00, 0x00), listOf(0x02, 0x00, 0x00, 0x00),
        )
        val expectedCrcBytes = listOf(listOf(0xb6, 0xee), listOf(0xda, 0x25), listOf(0x1d, 0xf4), listOf(0xaa, 0xe9))
        val outputs = targets.map { target ->
            val bytes = RouteExport.buildFit(
                listOf(RouteExport.Point(target / semicirclesPerDegree, 0.0)),
                startTs, endTs, "run",
            )
            val raw = (bytes[55].toInt() and 0xFF) or ((bytes[56].toInt() and 0xFF) shl 8) or
                ((bytes[57].toInt() and 0xFF) shl 16) or (bytes[58].toInt() shl 24)
            Triple(raw, bytes.slice(55..58).map { it.toInt() and 0xFF }, bytes.takeLast(2).map { it.toInt() and 0xFF })
        }
        assertEquals(listOf(-2, -1, 1, 2), outputs.map { it.first })
        assertEquals(expectedPositionBytes, outputs.map { it.second })
        assertEquals(expectedCrcBytes, outputs.map { it.third })
    }

    @Test fun interpolatedTimesSpanTheWindow() {
        val t = RouteExport.interpolatedTimes(5, 1000L, 2000L)
        assertEquals(1000L, t.first())
        assertEquals(2000L, t.last())
        assertEquals(1500L, t[2]) // midpoint
        assertTrue((1 until t.size).all { t[it] >= t[it - 1] })
        assertEquals(longArrayOf(500L).toList(), RouteExport.interpolatedTimes(1, 500L, 900L).toList())
    }

    @Test fun canonicalSportCollapsesAliases() {
        assertEquals("run", RouteExport.canonicalSport("Running"))
        assertEquals("cycle", RouteExport.canonicalSport("bike"))
        assertEquals("walk", RouteExport.canonicalSport("Walking"))
        assertEquals("hike", RouteExport.canonicalSport("hiking"))
        assertEquals("other", RouteExport.canonicalSport(null))
    }
}
