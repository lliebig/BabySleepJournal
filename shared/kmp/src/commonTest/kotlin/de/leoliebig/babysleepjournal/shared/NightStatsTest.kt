package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class NightStatsTest {
    private val berlin = TimeZone.of("Europe/Berlin")

    private fun night(id: Long, start: String, end: String?, vararg wakeUps: String) = Night(
        id = id,
        start = Instant.parse(start),
        end = end?.let(Instant::parse),
        timeZone = berlin,
        wakeUps = wakeUps.mapIndexed { i, t -> WakeUp(100L + i, id, Instant.parse(t)) },
    )

    @Test
    fun nightBelongsToTheEveningItStarted() {
        val s = NightStats.summarize(night(1, "2026-12-15T18:42:00Z", "2026-12-16T05:15:00Z"))
        assertEquals(LocalDate(2026, 12, 15), s.date)
        assertEquals(LocalTime(19, 42), s.start)
        assertEquals(LocalTime(6, 15), s.end)
        assertEquals(10.hours + 33.minutes, s.duration)
    }

    @Test
    fun daylightSavingNightUsesRealDuration() {
        // Clocks go back from 03:00 to 02:00 in Berlin on 25 Oct 2026: 19:00 to 06:00 local is 12 h.
        val s = NightStats.summarize(night(1, "2026-10-24T17:00:00Z", "2026-10-25T05:00:00Z"))
        assertEquals(12.hours, s.duration)
        assertEquals(LocalTime(19, 0), s.start)
        assertEquals(LocalTime(6, 0), s.end)
    }

    @Test
    fun longestStretchIncludesStartAndEnd() {
        val s = NightStats.summarize(
            night(1, "2026-12-15T19:00:00Z", "2026-12-16T05:00:00Z", "2026-12-15T21:00:00Z", "2026-12-16T01:10:00Z"),
        )
        assertEquals(4.hours + 10.minutes, s.longestStretch)
        assertEquals(2, s.wakeUpCount)
    }

    @Test
    fun weeklyAverages() {
        val stats = NightStats.weekly(
            listOf(
                night(1, "2026-12-14T19:00:00Z", "2026-12-15T05:00:00Z", "2026-12-14T23:00:00Z"),
                night(2, "2026-12-15T20:00:00Z", "2026-12-16T06:00:00Z"),
                night(3, "2026-12-16T19:00:00Z", null),
            ),
        )!!
        assertEquals(2, stats.nightCount)
        assertEquals(10.hours, stats.averageDuration)
        assertEquals(0.5, stats.averageWakeUps)
        assertEquals(LocalTime(20, 30), stats.averageBedtime)
    }

    @Test
    fun averageBedtimeAcrossMidnight() {
        assertEquals(LocalTime(0, 0), NightStats.averageBedtime(listOf(LocalTime(23, 30), LocalTime(0, 30))))
    }
}
