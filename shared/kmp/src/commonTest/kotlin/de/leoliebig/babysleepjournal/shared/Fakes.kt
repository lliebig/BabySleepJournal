package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class TestClock(var now: Instant) : Clock {
    override fun now(): Instant = now
    fun advance(by: Duration) {
        now += by
    }
}

class InMemorySleepRepository : SleepRepository {
    private val nights = mutableListOf<Night>()
    private var nextId = 1L
    private var settings = FeedbackSettings()

    override suspend fun runningNight() = nights.lastOrNull { it.isRunning }
    override suspend fun latestNight() = nights.maxByOrNull { it.start }
    override suspend fun nights(limit: Int) = nights.sortedByDescending { it.start }.take(limit)
    override suspend fun night(id: Long) = nights.firstOrNull { it.id == id }

    override suspend fun insertNight(start: Instant, timeZone: TimeZone): Long {
        val id = nextId++
        nights += Night(id, start, null, timeZone, emptyList())
        return id
    }

    override suspend fun updateNightTimes(id: Long, start: Instant, end: Instant?) =
        replace(id) { it.copy(start = start, end = end) }

    override suspend fun deleteNight(id: Long) {
        nights.removeAll { it.id == id }
    }

    override suspend fun insertWakeUp(nightId: Long, time: Instant): Long {
        val id = nextId++
        replace(nightId) { it.copy(wakeUps = (it.wakeUps + WakeUp(id, nightId, time)).sortedBy { w -> w.time }) }
        return id
    }

    override suspend fun updateWakeUp(id: Long, time: Instant) {
        val night = nights.first { n -> n.wakeUps.any { it.id == id } }
        replace(night.id) { n -> n.copy(wakeUps = n.wakeUps.map { if (it.id == id) it.copy(time = time) else it }) }
    }

    override suspend fun deleteWakeUp(id: Long) {
        nights.replaceAll { n -> n.copy(wakeUps = n.wakeUps.filterNot { it.id == id }) }
    }

    override suspend fun feedbackSettings() = settings
    override suspend fun saveFeedbackSettings(settings: FeedbackSettings) {
        this.settings = settings
    }

    private fun replace(id: Long, change: (Night) -> Night) {
        val i = nights.indexOfFirst { it.id == id }
        nights[i] = change(nights[i])
    }
}
