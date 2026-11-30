package com.marketbrief

import de.jollyday.HolidayCalendar
import de.jollyday.HolidayManager
import de.jollyday.ManagerParameters
import java.time.LocalDate

object ReportCalendar {
    private val germany = HolidayManager.getInstance(ManagerParameters.create(HolidayCalendar.GERMANY))

    fun isReportDay(date: LocalDate): Boolean = date.dayOfWeek.value < 6 && date !in munichHolidays(date.year)

    private fun munichHolidays(year: Int): Set<LocalDate> = germany.getHolidays(year, BAVARIA, MUNICH)
        .map { it.date }
        .toSet()

    private const val BAVARIA = "by"
    private const val MUNICH = "mu"
}
