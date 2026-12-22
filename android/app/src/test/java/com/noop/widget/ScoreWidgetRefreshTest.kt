package com.noop.widget

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The score widgets' periodic-refresh rule. Both providers share one schedule, so only a settled
 * "neither is placed" may retire it; an unknown host lookup keeps refreshing rather than cancelling
 * the schedule over a transient miss.
 */
class ScoreWidgetRefreshTest {

    @Test
    fun `no score widget placed retires the schedule`() {
        assertEquals(ScoreWidgetRefresh.Action.Retire, ScoreWidgetRefresh.action(placed = false))
    }

    @Test
    fun `a placed score widget refreshes`() {
        assertEquals(ScoreWidgetRefresh.Action.Refresh, ScoreWidgetRefresh.action(placed = true))
    }

    @Test
    fun `an unknown placement refreshes rather than retiring`() {
        assertEquals(ScoreWidgetRefresh.Action.Refresh, ScoreWidgetRefresh.action(placed = null))
    }
}
