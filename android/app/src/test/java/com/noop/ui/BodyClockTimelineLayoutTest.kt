package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The body-clock card is a linear 24-hour instrument, not a circular dial.
 *
 * Two square lanes sit on one axis: the reference window on top and the actual night below. The window
 * splitter must handle nights that cross midnight, and the lane constants must stay non-overlapping so
 * the two fills never collide.
 */
class BodyClockTimelineLayoutTest {

    @Test fun windowsWithinOneDayStayOneSegment() {
        val segments = clockWindowSegments(22.5, 6.0)
        assertEquals(listOf(22.5 to 24.0, 0.0 to 6.0), segments)

        val afternoon = clockWindowSegments(13.0, 15.5)
        assertEquals(listOf(13.0 to 15.5), afternoon)
    }

    @Test fun fullDayWindowSpansTheWholeAxis() {
        assertEquals(listOf(0.0 to 24.0), clockWindowSegments(0.0, 0.0))
    }

    @Test fun segmentsAreOrderedAndInsideTheAxis() {
        for ((from, to) in listOf(23.0 to 7.0, 0.0 to 8.0, 12.0 to 12.25, 18.0 to 6.0)) {
            val segments = clockWindowSegments(from, to)
            assertTrue(segments.isNotEmpty())
            for ((a, b) in segments) {
                assertTrue("segment start $a must be >= 0", a >= 0.0)
                assertTrue("segment end $b must be <= 24", b <= 24.0)
                assertTrue("segment end $b must exceed start $a", b > a)
            }
        }
    }

    @Test fun theTwoLanesDoNotOverlap() {
        val refBottom = BODY_CLOCK_REF_LANE_TOP_DP + BODY_CLOCK_REF_LANE_HEIGHT_DP
        assertFalse(
            "the actual lane overlaps the reference lane",
            refBottom >= BODY_CLOCK_ACTUAL_LANE_TOP_DP,
        )
        val actualBottom = BODY_CLOCK_ACTUAL_LANE_TOP_DP + BODY_CLOCK_ACTUAL_LANE_HEIGHT_DP
        assertFalse(
            "the axis runs into the actual lane",
            actualBottom >= BODY_CLOCK_AXIS_BOTTOM_DP,
        )
    }

    @Test fun theCardUsesNoCircularCanvasPrimitives() {
        val code = cardSource().lines()
            .filterNot { it.trimStart().startsWith("//") }
            .joinToString("\n")
        assertFalse("circular arc still drawn", code.contains("drawArc("))
        assertFalse("circular primitive still drawn", code.contains("drawCircle("))
        assertTrue("timeline height is drawn", code.contains("BODY_CLOCK_CANVAS_HEIGHT_DP.dp"))
    }

    private fun cardSource(): String {
        var root = java.io.File(System.getProperty("user.dir") ?: ".").canonicalFile
        repeat(4) {
            val f = java.io.File(root, "android/app/src/main/java/com/noop/ui/BodyClockTimelineCard.kt")
            if (f.isFile) return f.readText()
            root = root.parentFile ?: root
        }
        throw IllegalStateException("BodyClockTimelineCard.kt not found")
    }
}
