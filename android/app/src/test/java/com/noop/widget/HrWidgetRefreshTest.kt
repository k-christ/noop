package com.noop.widget

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pins the HR widget worker's retirement rule, matching the score and stress workers. */
class HrWidgetRefreshTest {

    @Test fun `a definite no retires the schedule`() {
        assertEquals(HrWidgetRefresh.Action.Retire, HrWidgetRefresh.action(placed = false))
    }

    @Test fun `a placed widget refreshes`() {
        assertEquals(HrWidgetRefresh.Action.Refresh, HrWidgetRefresh.action(placed = true))
    }

    @Test fun `an unknown host lookup refreshes rather than retiring`() {
        assertEquals(HrWidgetRefresh.Action.Refresh, HrWidgetRefresh.action(placed = null))
    }
}
