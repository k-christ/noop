package com.noop.analytics

import com.noop.ingest.ExerciseTypes

/** One selectable activity. [isDistanceSport] means a route makes sense, so GPS defaults on. */
data class Sport(val name: String, val isDistanceSport: Boolean)

object WorkoutSport {
    // The primary catalogue plus the EXTRA sports, inserted just before "Other" so the picker still
    // ends on the generic catch-all. Shared by the live and manual workout pickers.
    val all: List<Sport> = buildList {
        ExerciseTypes.NAMES.forEach { entry ->
            if (entry.name != "Other") add(Sport(entry.name, isDistanceSport = entry.distance))
        }
        ExerciseTypes.EXTRA.forEach { name -> add(Sport(name, isDistanceSport = false)) }
        add(Sport("Other", isDistanceSport = false))
    }

    /** The default when none is chosen ("Other"). */
    val default: Sport get() = all.first { it.name == "Other" }

    /** Sports where a step count is meaningful — feet on the ground — so the workout summary can show
     *  steps (#398). Deliberately narrow: outdoor + treadmill run/walk and hiking, NOT cycling/rowing/
     *  swimming (no footfalls) or gym/court sports (a step tally would be noise). */
    val ON_FOOT_SPORTS: Set<String> = setOf("Running", "Walking", "Hiking", "Treadmill run", "Treadmill walk")

    /** Whether [sportName] (a catalogue name, possibly free-typed) is an on-foot sport that should show a
     *  step count. Case-insensitive, whitespace-trimmed. */
    fun isOnFoot(sportName: String): Boolean {
        val q = sportName.trim()
        return ON_FOOT_SPORTS.any { it.equals(q, ignoreCase = true) }
    }
}
