package com.koidio.app.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class SleepInterval(
    val start: Instant,
    val end: Instant
)

/**
 * Combines overnight sleep (even when bedtime started the previous evening) together with
 * all daytime naps that end on [date], merging any overlapping sessions from multiple
 * trackers so sleep is never clipped at midnight or double-counted.
 */
object SleepSessionAggregator {

    fun totalSleepHoursForDate(
        sessions: List<SleepInterval>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): Double {
        val dayStart = date.atStartOfDay(zone).toInstant()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()

        // Include every sleep session (overnight OR nap) whose wake/end time falls on [date]
        val matching = sessions
            .filter { s ->
                s.end.isAfter(s.start) &&
                    !s.end.isBefore(dayStart) &&
                    s.end.isBefore(dayEnd)
            }
            .sortedBy { it.start }

        if (matching.isEmpty()) return 0.0

        // Merge any overlapping intervals (e.g. phone + watch both recording sleep)
        val merged = mutableListOf<SleepInterval>()
        var currentStart = matching[0].start
        var currentEnd = matching[0].end

        for (i in 1 until matching.size) {
            val next = matching[i]
            if (!next.start.isAfter(currentEnd)) {
                if (next.end.isAfter(currentEnd)) {
                    currentEnd = next.end
                }
            } else {
                merged.add(SleepInterval(currentStart, currentEnd))
                currentStart = next.start
                currentEnd = next.end
            }
        }
        merged.add(SleepInterval(currentStart, currentEnd))

        val totalMinutes = merged.sumOf { Duration.between(it.start, it.end).toMinutes() }
        return totalMinutes / 60.0
    }
}
