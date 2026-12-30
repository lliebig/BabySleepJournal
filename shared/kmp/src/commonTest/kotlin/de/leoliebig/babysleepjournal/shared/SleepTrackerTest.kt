package de.leoliebig.babysleepjournal.shared

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SleepTrackerTest {
    private val berlin = TimeZone.of("Europe/Berlin")
    private val clock = TestClock(Instant.parse("2026-12-15T18:42:00Z")) // 19:42 in Berlin
    private val repo = InMemorySleepRepository()
    private val tracker = SleepTracker(repo, clock) { berlin }

    @Test
    fun fullNight() = runTest {
        assertEquals(ActionResult.Done(Feedback.NIGHT_STARTED), tracker.startNight())
        clock.advance(3.hours)
        assertEquals(ActionResult.Done(Feedback.WOKE_UP), tracker.logWakeUp())
        clock.advance(8.hours)
        assertEquals(ActionResult.Done(Feedback.NIGHT_STOPPED), tracker.stopNight())

        val state = assertIs<TrackingState.Idle>(tracker.state())
        val summary = state.lastNight!!
        assertEquals(11.hours, summary.duration)
        assertEquals(1, summary.wakeUpCount)
        assertEquals(8.hours, summary.longestStretch)
    }

    @Test
    fun wakeUpWithoutNightIsRejected() = runTest {
        val result = tracker.logWakeUp()
        assertEquals(ActionResult.NotAllowed(ActionResult.Reason.NO_NIGHT_RUNNING), result)
        assertEquals(Feedback.ERROR, result.feedback)
    }

    @Test
    fun cannotStartTwoNights() = runTest {
        tracker.startNight()
        assertEquals(ActionResult.NotAllowed(ActionResult.Reason.NIGHT_ALREADY_RUNNING), tracker.startNight())
    }

    @Test
    fun doubleTapWithinTwoMinutesCountsOnce() = runTest {
        tracker.startNight()
        clock.advance(2.hours)
        tracker.logWakeUp()
        clock.advance(30.seconds)
        assertEquals(ActionResult.IgnoredDuplicate, tracker.logWakeUp())
        assertEquals(1, repo.runningNight()!!.wakeUps.size)
    }

    @Test
    fun veryShortNightAsksToDiscard() = runTest {
        tracker.startNight()
        clock.advance(5.minutes)
        assertIs<ActionResult.StoppedVeryShort>(tracker.stopNight())
    }

    @Test
    fun undoRevertsLastActionWithinTenMinutes() = runTest {
        tracker.startNight()
        clock.advance(2.hours)
        tracker.logWakeUp()
        clock.advance(5.minutes)
        assertEquals(ActionResult.Done(Feedback.UNDONE), tracker.undoLast())
        assertEquals(0, repo.runningNight()!!.wakeUps.size)

        clock.advance(6.hours)
        tracker.stopNight()
        tracker.undoLast()
        assertTrue(repo.runningNight() != null, "undo of stop reopens the night")
    }

    @Test
    fun undoTooLateDoesNothing() = runTest {
        tracker.startNight()
        clock.advance(11.minutes)
        assertEquals(ActionResult.NotAllowed(ActionResult.Reason.NOTHING_TO_UNDO), tracker.undoLast())
    }

    @Test
    fun undoOfStartRemovesNight() = runTest {
        tracker.startNight()
        clock.advance(1.minutes)
        tracker.undoLast()
        assertNull(repo.latestNight())
    }

    @Test
    fun forgottenStopReminderAfterSixteenHours() = runTest {
        tracker.startNight()
        clock.advance(15.hours)
        assertEquals(false, tracker.needsStopReminder())
        clock.advance(1.hours)
        assertEquals(true, tracker.needsStopReminder())
    }
}
