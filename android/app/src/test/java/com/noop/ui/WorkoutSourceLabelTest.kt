package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the Workouts "Src" column badge to the real stored origins. The bug (#53): a non-WHOOP workout
 * showed the "Apple" pill because the badge was a binary `isWhoop ? "Whoop" : "Apple"`. In this fork the
 * only device source is WHOOP, and anything unrecognised is honestly "Other" rather than a brand.
 */
class WorkoutSourceLabelTest {

    @Test
    fun whoop_isLabelledWhoop() {
        assertEquals("Whoop", workoutSourceLabel("my-whoop", "my-whoop"))
    }

    @Test
    fun reAddedStrapId_isStillWhoop() {
        assertEquals("Whoop", workoutSourceLabel("whoop-C0FFEE", "my-whoop"))
    }

    @Test
    fun unknownSource_fallsBackToOther() {
        assertEquals("Other", workoutSourceLabel("", ""))
    }
}
