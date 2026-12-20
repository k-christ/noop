package com.noop.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSportTest {
    @Test fun catalogue_isNonEmpty_andSearchable() {
        assertTrue(WorkoutSport.all.size >= 20)
        assertTrue(WorkoutSport.all.any { it.name == "Running" })
    }

    @Test fun running_isDistanceSport_strength_isNot() {
        assertTrue(WorkoutSport.all.first { it.name == "Running" }.isDistanceSport)
        assertTrue(WorkoutSport.all.first { it.name == "Cycling" }.isDistanceSport)
        assertFalse(WorkoutSport.all.first { it.name == "Strength" }.isDistanceSport)
        assertFalse(WorkoutSport.all.first { it.name == "Yoga" }.isDistanceSport)
    }

    @Test fun default_isOther() {
        assertEquals("Other", WorkoutSport.default.name)
    }

    /** The requested presets are present, spelled byte-for-byte the way the app persists them. */
    @Test fun newPresets_arePresent() {
        val names = WorkoutSport.all.map { it.name }
        listOf(
            "Racquetball", "Volleyball", "Martial arts", "Dancing", "Golf",
            "Climbing", "Stretching", "Skiing", "Snowboarding", "Pickleball",
        ).forEach { assertTrue("$it must be in the catalogue", names.contains(it)) }
    }

    /** Snow sports cover ground, so GPS defaults on; racket/court sports have no route. */
    @Test fun snowSports_areDistance_racketSports_areNot() {
        assertTrue(WorkoutSport.all.first { it.name == "Skiing" }.isDistanceSport)
        assertTrue(WorkoutSport.all.first { it.name == "Snowboarding" }.isDistanceSport)
        assertFalse(WorkoutSport.all.first { it.name == "Racquetball" }.isDistanceSport)
        assertFalse(WorkoutSport.all.first { it.name == "Volleyball" }.isDistanceSport)
    }

    /** Extras (Padel, Pickleball, ...) sit before the generic "Other" catch-all. */
    @Test fun extras_precedeOther() {
        val names = WorkoutSport.all.map { it.name }
        assertTrue(names.indexOf("Pickleball") < names.indexOf("Other"))
        assertEquals("Other", names.last())
    }

    /** Extras carry no route by convention. */
    @Test fun extras_haveNoRoute() {
        for (name in com.noop.ingest.ExerciseTypes.EXTRA) {
            assertFalse(name, WorkoutSport.all.first { it.name == name }.isDistanceSport)
        }
    }

    @Test fun onFoot_sportsAreRecognised_caseInsensitively() {
        assertTrue(WorkoutSport.isOnFoot("running"))
        assertTrue(WorkoutSport.isOnFoot("  Hiking "))
        assertFalse(WorkoutSport.isOnFoot("Cycling"))
    }
}
