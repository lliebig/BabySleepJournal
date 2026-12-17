package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** One night of sleep. [end] is null while the night is still running. */
data class Night(
    val id: Long,
    val start: Instant,
    val end: Instant?,
    /** Time zone the night was logged in, so travel does not shift past nights. */
    val timeZone: TimeZone,
    /** Wake-ups, oldest first. */
    val wakeUps: List<WakeUp>,
) {
    val isRunning: Boolean get() = end == null

    /** Start as milliseconds since 1970, for Swift's Date. */
    val startEpochMillis: Long get() = start.toEpochMilliseconds()

    /** A night belongs to the evening it started, even when it runs past midnight. */
    val date: LocalDate get() = start.toLocalDateTime(timeZone).date
}

data class WakeUp(
    val id: Long,
    val nightId: Long,
    val time: Instant,
)

/** What the widget and the other capture surfaces should show. */
sealed interface TrackingState {
    /** No night is running. Only "Start night" is offered. */
    data class Idle(val lastNight: NightSummary?) : TrackingState

    /** A night is running. "Woke up" and "Stop night" are offered. */
    data class Running(val night: Night) : TrackingState
}
