package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** Storage used by [SleepTracker]. Implemented with Room in [RoomSleepRepository]. */
interface SleepRepository {
    suspend fun runningNight(): Night?
    suspend fun latestNight(): Night?

    /** Nights newest first, with their wake-ups. */
    suspend fun nights(limit: Int): List<Night>
    suspend fun night(id: Long): Night?

    suspend fun insertNight(start: Instant, timeZone: TimeZone): Long
    suspend fun updateNightTimes(id: Long, start: Instant, end: Instant?)
    suspend fun deleteNight(id: Long)

    suspend fun insertWakeUp(nightId: Long, time: Instant): Long
    suspend fun updateWakeUp(id: Long, time: Instant)
    suspend fun deleteWakeUp(id: Long)

    suspend fun feedbackSettings(): FeedbackSettings
    suspend fun saveFeedbackSettings(settings: FeedbackSettings)
}
