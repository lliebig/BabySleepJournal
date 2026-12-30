package de.leoliebig.babysleepjournal.shared.data

import de.leoliebig.babysleepjournal.shared.FeedbackSettings
import de.leoliebig.babysleepjournal.shared.Night
import de.leoliebig.babysleepjournal.shared.SleepRepository
import de.leoliebig.babysleepjournal.shared.VibrationIntensity
import de.leoliebig.babysleepjournal.shared.WakeUp
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

internal class RoomSleepRepository(private val db: SleepDatabase) : SleepRepository {
    private val dao = db.sleepDao()

    override suspend fun runningNight(): Night? = dao.runningNight()?.let { withWakeUps(listOf(it)).first() }

    override suspend fun latestNight(): Night? = nights(1).firstOrNull()

    override suspend fun nights(limit: Int): List<Night> = withWakeUps(dao.nights(limit))

    override suspend fun night(id: Long): Night? = dao.night(id)?.let { withWakeUps(listOf(it)).first() }

    override suspend fun insertNight(start: Instant, timeZone: TimeZone): Long =
        dao.insertNight(NightEntity(startEpochMs = start.toEpochMilliseconds(), endEpochMs = null, timeZone = timeZone.id))

    override suspend fun updateNightTimes(id: Long, start: Instant, end: Instant?) =
        dao.updateNightTimes(id, start.toEpochMilliseconds(), end?.toEpochMilliseconds())

    override suspend fun deleteNight(id: Long) = dao.deleteNight(id)

    override suspend fun insertWakeUp(nightId: Long, time: Instant): Long =
        dao.insertWakeUp(WakeUpEntity(nightId = nightId, timeEpochMs = time.toEpochMilliseconds()))

    override suspend fun updateWakeUp(id: Long, time: Instant) = dao.updateWakeUp(id, time.toEpochMilliseconds())

    override suspend fun deleteWakeUp(id: Long) = dao.deleteWakeUp(id)

    override suspend fun feedbackSettings(): FeedbackSettings =
        dao.settings()?.let {
            FeedbackSettings(
                vibrationEnabled = it.vibrationEnabled,
                intensity = VibrationIntensity.entries.firstOrNull { level -> level.name == it.vibrationIntensity }
                    ?: VibrationIntensity.LOW,
            )
        } ?: FeedbackSettings()

    override suspend fun saveFeedbackSettings(settings: FeedbackSettings) =
        dao.saveSettings(SettingsEntity(vibrationEnabled = settings.vibrationEnabled, vibrationIntensity = settings.intensity.name))

    private suspend fun withWakeUps(nights: List<NightEntity>): List<Night> {
        if (nights.isEmpty()) return emptyList()
        val wakeUps = dao.wakeUpsFor(nights.map { it.id }).groupBy { it.nightId }
        return nights.map { n ->
            Night(
                id = n.id,
                start = Instant.fromEpochMilliseconds(n.startEpochMs),
                end = n.endEpochMs?.let(Instant::fromEpochMilliseconds),
                timeZone = TimeZone.of(n.timeZone),
                wakeUps = wakeUps[n.id].orEmpty().map { w ->
                    WakeUp(id = w.id, nightId = w.nightId, time = Instant.fromEpochMilliseconds(w.timeEpochMs))
                },
            )
        }
    }
}
