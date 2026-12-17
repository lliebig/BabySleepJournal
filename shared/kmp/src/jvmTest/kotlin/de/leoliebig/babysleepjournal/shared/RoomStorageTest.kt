package de.leoliebig.babysleepjournal.shared

import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RoomStorageTest {
    private val dbFile = File.createTempFile("sleep", ".db").also { it.delete() }

    @AfterTest
    fun cleanUp() {
        dbFile.parentFile.listFiles { f -> f.name.startsWith(dbFile.name) }?.forEach { it.delete() }
    }

    @Test
    fun nightAndSettingsSurviveReopening() = runTest {
        val journal = createSleepJournal(dbFile.absolutePath)
        journal.tracker.startNight()
        journal.tracker.logWakeUp()
        journal.saveFeedbackSettings(FeedbackSettings(vibrationEnabled = false, intensity = VibrationIntensity.HIGH))

        val reopened = createSleepJournal(dbFile.absolutePath)
        val running = assertIs<TrackingState.Running>(reopened.state())
        assertEquals(1, running.night.wakeUps.size)
        assertEquals(FeedbackSettings(false, VibrationIntensity.HIGH), reopened.feedbackSettings())

        reopened.tracker.stopNight()
        assertEquals(1, reopened.journal().size)
    }
}
