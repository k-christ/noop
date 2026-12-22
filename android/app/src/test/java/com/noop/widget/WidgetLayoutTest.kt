package com.noop.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the responsive widget rules. Glance reports [androidx.glance.LocalSize] from the launcher,
 * which can also be zero on an unknown host; these decisions are pure so the degradation order — hide
 * decoration, never the core reading — is testable without a device or a home screen.
 */
class WidgetLayoutTest {

    @Test
    fun `unknown size keeps the full chart layout`() {
        val l = WidgetLayout.chart(0f, 0f)
        assertFalse(l.compact)
        assertTrue(l.showHeaderIcon)
        assertTrue(l.showStatChip)
        assertTrue(l.showScale)
        assertTrue(l.showTimeAxis)
        assertTrue(l.showFooter)
        assertEquals(30f, l.valueSizeSp, 0.001f)
    }

    @Test
    fun `default 4x2 chart keeps headline and decoration`() {
        val l = WidgetLayout.chart(widthDp = 250f, heightDp = 110f)
        assertFalse(l.compact)
        assertTrue(l.showStatChip)
        assertTrue(l.showScale)
        assertTrue(l.showTimeAxis)
        assertTrue(l.showFooter)
    }

    @Test
    fun `small chart drops chip scale and axis before the footer`() {
        val l = WidgetLayout.chart(widthDp = 200f, heightDp = 90f)
        assertTrue(l.compact)
        assertTrue(l.showHeaderIcon)
        assertFalse(l.showStatChip)
        assertFalse(l.showScale)
        assertFalse(l.showTimeAxis)
        assertTrue(l.showFooter)
        assertEquals(24f, l.valueSizeSp, 0.001f)
    }

    @Test
    fun `very small chart drops the icon and footer too but keeps the headline`() {
        val l = WidgetLayout.chart(widthDp = 150f, heightDp = 70f)
        assertTrue(l.compact)
        assertFalse(l.showHeaderIcon)
        assertFalse(l.showFooter)
    }

    @Test
    fun `standard 4x2 score card shows scores HR and status`() {
        val l = WidgetLayout.standardScore(widthDp = 250f, heightDp = 110f)
        assertTrue(l.showActivityRow)
        assertTrue(l.showStatus)
        assertTrue(l.showMeters)
        assertEquals(24f, l.restValueSizeSp, 0.001f)
        assertEquals(30f, l.chargeValueSizeSp, 0.001f)
    }

    @Test
    fun `standard score card hides optional rows in order when cramped`() {
        val noStatus = WidgetLayout.standardScore(widthDp = 250f, heightDp = 90f)
        assertTrue(noStatus.showActivityRow)
        assertFalse(noStatus.showStatus)
        assertTrue(noStatus.showMeters)

        val noActivity = WidgetLayout.standardScore(widthDp = 160f, heightDp = 80f)
        assertFalse(noActivity.showActivityRow)
        assertFalse(noActivity.showStatus)
        assertTrue(noActivity.showMeters)

        val noMeters = WidgetLayout.standardScore(widthDp = 140f, heightDp = 60f)
        assertFalse(noMeters.showMeters)
    }

    @Test
    fun `compact 3x1 score card keeps just the three scores`() {
        val l = WidgetLayout.compactScore(widthDp = 220f, heightDp = 60f)
        assertTrue(l.showMeters)
        assertEquals(18f, l.valueSizeSp, 0.001f)
        assertEquals(9f, l.labelSizeSp, 0.001f)

        val short = WidgetLayout.compactScore(widthDp = 180f, heightDp = 44f)
        assertFalse(short.showMeters)
        assertEquals(16f, short.valueSizeSp, 0.001f)
        assertEquals(8f, short.labelSizeSp, 0.001f)
    }
}
