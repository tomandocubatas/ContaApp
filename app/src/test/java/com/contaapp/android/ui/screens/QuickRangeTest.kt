package com.contaapp.android.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QuickRangeTest {
    @Test
    fun allReturnsNull() {
        assertNull(QuickRange.All.toDates(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun computesRangesAcrossLeapYearAndYearBoundary() {
        val marchLeap = LocalDate.of(2024, 3, 5)
        assertEquals("2024-02-01" to "2024-02-29", QuickRange.LastMonth.toDates(marchLeap))
        assertEquals("2024-03-01" to "2024-03-05", QuickRange.ThisMonth.toDates(marchLeap))
        assertEquals("2024-01-01" to "2024-03-05", QuickRange.ThisQuarter.toDates(marchLeap))

        val jan = LocalDate.of(2026, 1, 15)
        assertEquals("2025-12-01" to "2025-12-31", QuickRange.LastMonth.toDates(jan))
        assertEquals("2025-01-01" to "2025-12-31", QuickRange.LastYear.toDates(jan))
        assertEquals("2026-01-01" to "2026-01-15", QuickRange.ThisYear.toDates(jan))
        assertEquals("2025-12-16" to "2026-01-15", QuickRange.Last30Days.toDates(jan))
    }

    @Test
    fun computesFourthQuarterStartCorrectly() {
        val dec = LocalDate.of(2026, 12, 25)
        assertEquals("2026-10-01" to "2026-12-25", QuickRange.ThisQuarter.toDates(dec))
    }
}
