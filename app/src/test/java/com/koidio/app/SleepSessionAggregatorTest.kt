package com.koidio.app

import com.koidio.app.data.SleepInterval
import com.koidio.app.data.SleepSessionAggregator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SleepSessionAggregatorTest {

    private val zone = ZoneId.of("America/Los_Angeles")
    private val dec3 = LocalDate.of(2026, 12, 3)

    private fun inst(year: Int, month: Int, day: Int, hour: Int, min: Int) =
        LocalDateTime.of(year, month, day, hour, min).atZone(zone).toInstant()

    @Test
    fun countsFullOvernightSleepStartingPreviousEveningPlusDaytimeNap() {
        val sessions = listOf(
            // Overnight: Dec 2 10:30 PM -> Dec 3 6:00 AM = 7.5 hours
            SleepInterval(inst(2026, 12, 2, 22, 30), inst(2026, 12, 3, 6, 0)),
            // Afternoon nap: Dec 3 2:00 PM -> Dec 3 2:45 PM = 0.75 hours
            SleepInterval(inst(2026, 12, 3, 14, 0), inst(2026, 12, 3, 14, 45)),
            // Next night's sleep: Dec 3 11:00 PM -> Dec 4 7:00 AM (belongs to Dec 4, not Dec 3!)
            SleepInterval(inst(2026, 12, 3, 23, 0), inst(2026, 12, 4, 7, 0))
        )

        val hours = SleepSessionAggregator.totalSleepHoursForDate(sessions, dec3, zone)
        assertEquals(8.25, hours, 0.01)
    }

    @Test
    fun mergesOverlappingSleepSessionsWithoutDoubleCounting() {
        val sessions = listOf(
            // Watch recorded 11:00 PM -> 6:00 AM (7.0h)
            SleepInterval(inst(2026, 12, 2, 23, 0), inst(2026, 12, 3, 6, 0)),
            // Phone also recorded 11:15 PM -> 6:30 AM (overlap -> union is 7.5h total)
            SleepInterval(inst(2026, 12, 2, 23, 15), inst(2026, 12, 3, 6, 30)),
            // Separate 30-min nap (0.5h)
            SleepInterval(inst(2026, 12, 3, 15, 0), inst(2026, 12, 3, 15, 30))
        )

        val hours = SleepSessionAggregator.totalSleepHoursForDate(sessions, dec3, zone)
        assertEquals(8.0, hours, 0.01)
    }
}
