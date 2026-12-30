package de.leoliebig.babysleepjournal.shared

import de.leoliebig.babysleepjournal.shared.data.RoomSleepRepository
import de.leoliebig.babysleepjournal.shared.data.SleepDatabase
import de.leoliebig.babysleepjournal.shared.data.buildSleepDatabase
import androidx.room.RoomDatabase
import kotlin.time.Clock

/**
 * Entry point for the native apps. Create one per process with the platform's
 * `createSleepJournal(...)` function and keep it for the process lifetime.
 */
class SleepJournal internal constructor(
    private val repository: SleepRepository,
    private val clock: Clock = Clock.System,
) {
    val tracker = SleepTracker(repository, clock)

    suspend fun state(): TrackingState = tracker.state()

    /** Past nights, newest first, for the journal list. */
    suspend fun journal(limit: Int = 60): List<NightSummary> {
        val now = clock.now()
        return repository.nights(limit).map { NightStats.summarize(it, now) }
    }

    suspend fun lastSevenNights(): WeeklyStats? =
        NightStats.weekly(repository.nights(8).filter { !it.isRunning }.take(7))

    suspend fun night(id: Long): Night? = repository.night(id)

    suspend fun feedbackSettings(): FeedbackSettings = repository.feedbackSettings()

    suspend fun saveFeedbackSettings(settings: FeedbackSettings) = repository.saveFeedbackSettings(settings)

    /** The vibration to play for [feedback] with the saved settings, or null when vibration is off. */
    suspend fun vibrationFor(feedback: Feedback): VibrationPattern? =
        vibrationPatternFor(feedback, repository.feedbackSettings())

    internal companion object {
        fun create(builder: RoomDatabase.Builder<SleepDatabase>): SleepJournal =
            SleepJournal(RoomSleepRepository(builder.buildSleepDatabase()))
    }
}
