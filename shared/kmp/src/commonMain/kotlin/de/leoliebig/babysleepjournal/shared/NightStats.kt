package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Instant

data class NightSummary(
    val night: Night,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime?,
    /** Time from start to stop. In v1 awake time is not subtracted. */
    val duration: Duration,
    val wakeUpCount: Int,
    /** Longest time between start, wake-ups and end. */
    val longestStretch: Duration,
) {
    // Text helpers, mainly for Swift where Kotlin's Duration and LocalTime are awkward to use.
    val dateText: String get() = date.toString()
    val durationText: String get() = duration.toHoursMinutes()
    val longestStretchText: String get() = longestStretch.toHoursMinutes()
    val startText: String get() = start.toClockText()
    val endText: String? get() = end?.toClockText()
}

data class WeeklyStats(
    val nightCount: Int,
    val averageDuration: Duration,
    val averageWakeUps: Double,
    val averageBedtime: LocalTime?,
    val longestStretch: Duration,
) {
    val averageDurationText: String get() = averageDuration.toHoursMinutes()
    val averageBedtimeText: String? get() = averageBedtime?.toClockText()
    val longestStretchText: String get() = longestStretch.toHoursMinutes()
}

object NightStats {
    /** For a running night, [now] is used as the end. */
    fun summarize(night: Night, now: Instant? = null): NightSummary {
        val end = night.end ?: now ?: night.start
        // Instants, not wall-clock times, so a daylight saving change gives the real duration.
        val points = buildList {
            add(night.start)
            night.wakeUps.mapTo(this) { it.time }
            add(end)
        }
        val longest = points.zipWithNext { a, b -> b - a }.maxOrNull() ?: ZERO
        return NightSummary(
            night = night,
            date = night.date,
            start = night.start.toLocalDateTime(night.timeZone).time,
            end = night.end?.toLocalDateTime(night.timeZone)?.time,
            duration = end - night.start,
            wakeUpCount = night.wakeUps.size,
            longestStretch = longest,
        )
    }

    /** Averages over finished nights, typically the last 7. */
    fun weekly(nights: List<Night>): WeeklyStats? {
        val finished = nights.filter { !it.isRunning }
        if (finished.isEmpty()) return null
        val summaries = finished.map { summarize(it) }
        val totalDuration = summaries.fold(ZERO) { acc, s -> acc + s.duration }
        return WeeklyStats(
            nightCount = summaries.size,
            averageDuration = totalDuration / summaries.size,
            averageWakeUps = summaries.sumOf { it.wakeUpCount }.toDouble() / summaries.size,
            averageBedtime = averageBedtime(summaries.map { it.start }),
            longestStretch = summaries.maxOf { it.longestStretch },
        )
    }

    /**
     * Bedtimes cluster around midnight, so times before noon count as "late evening"
     * (e.g. 00:30 is treated as 24:30) before averaging.
     */
    internal fun averageBedtime(times: List<LocalTime>): LocalTime? {
        if (times.isEmpty()) return null
        val dayMinutes = 24 * 60
        val avg = times
            .map { it.hour * 60 + it.minute }
            .map { if (it < 12 * 60) it + dayMinutes else it }
            .average()
            .toInt() % dayMinutes
        return LocalTime(avg / 60, avg % 60)
    }
}

/** Formats a duration as "10 h 33 m". */
fun Duration.toHoursMinutes(): String {
    val total = inWholeMinutes
    return "${total / 60} h ${total % 60} m"
}


/** Formats a time as "19:42". */
fun LocalTime.toClockText(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
