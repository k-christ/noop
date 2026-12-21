package com.noop.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Today dashboard / detail split. Pinned as data because the two sides are consumed in different
 * NavHost destinations, where a mistake is invisible until someone scrolls far enough: a section on
 * neither side would be unreachable, and one on both would render twice.
 */
class TodayModeSplitTest {

    /** The exact dashboard half. Everything else is the detail page. */
    @Test
    fun `the dashboard keeps the hero, the live entry, the synthesis and the key metrics`() {
        assertEquals(
            setOf(
                TodaySection.HERO,
                TodaySection.LIVE_SESSION,
                TodaySection.SYNTHESIS,
                TodaySection.KEY_METRICS,
            ),
            primaryTodaySections,
        )
    }

    /** Both pages must have something to draw, and the split must not have dropped a section. */
    @Test
    fun `the split covers every section and leaves both sides non-empty`() {
        val secondary = TodaySection.entries - primaryTodaySections
        assertTrue("the dashboard is empty", primaryTodaySections.isNotEmpty())
        assertTrue("the detail page is empty", secondary.isNotEmpty())
        assertEquals(TodaySection.entries.toSet(), primaryTodaySections + secondary)
    }

    /** The render loop, the detail page and the "More from today" entry all read this one helper. */
    @Test
    fun `the section list applies the mode, the hidden set and the visibility gate`() {
        val order = listOf(
            TodaySection.WORKOUTS,
            TodaySection.HERO,
            TodaySection.HEART_RATE,
            TodaySection.SYNTHESIS,
        )
        assertEquals(
            listOf(TodaySection.HERO, TodaySection.SYNTHESIS),
            todaySectionsFor(TodayMode.Primary, order, hidden = emptySet()),
        )
        assertEquals(
            listOf(TodaySection.WORKOUTS, TodaySection.HEART_RATE),
            todaySectionsFor(TodayMode.Detail, order, hidden = emptySet()),
        )
        assertEquals(
            listOf(TodaySection.HERO),
            todaySectionsFor(TodayMode.Primary, order, hidden = setOf(TodaySection.SYNTHESIS)),
        )
        assertEquals(
            emptyList<TodaySection>(),
            todaySectionsFor(TodayMode.Primary, order, hidden = emptySet(), isVisible = { false }),
        )
    }

    /** A detail entry must not appear when every secondary section is gated off for this day. */
    @Test
    fun `a fully gated detail page is empty`() {
        val secondary = TodaySection.entries - primaryTodaySections
        assertEquals(
            emptyList<TodaySection>(),
            todaySectionsFor(
                TodayMode.Detail,
                order = TodaySection.defaultOrder,
                hidden = emptySet(),
                isVisible = { it !in secondary },
            ),
        )
    }
}
