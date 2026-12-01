package com.marketbrief

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportCalendarTest {
    @Test
    fun `skips nationwide and Munich holidays`() {
        assertFalse(ReportCalendar.isReportDay(LocalDate.parse("2025-10-03")))
        assertFalse(ReportCalendar.isReportDay(LocalDate.parse("2025-06-19")))
        assertFalse(ReportCalendar.isReportDay(LocalDate.parse("2025-08-15")))
        assertFalse(ReportCalendar.isReportDay(LocalDate.parse("2027-11-01")))
    }

    @Test
    fun `does not apply Augsburg Peace Festival to Munich`() {
        assertTrue(ReportCalendar.isReportDay(LocalDate.parse("2025-08-08")))
    }

    @Test
    fun `skips weekends and permits ordinary weekdays`() {
        assertFalse(ReportCalendar.isReportDay(LocalDate.parse("2025-08-09")))
        assertTrue(ReportCalendar.isReportDay(LocalDate.parse("2025-08-11")))
    }
}
