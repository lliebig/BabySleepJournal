package de.leoliebig.babysleepjournal.shared

import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Outcome of a tracking action. Every result says which confirmation to play. */
sealed class ActionResult {
    abstract val feedback: Feedback

    data class Done(override val feedback: Feedback) : ActionResult()

    /** A second "Woke up" right after the first. Nothing is stored, but the tap is still confirmed. */
    data object IgnoredDuplicate : ActionResult() {
        override val feedback = Feedback.WOKE_UP
    }

    /** The night was stopped, but it is so short that the app should ask whether to discard it. */
    data class StoppedVeryShort(val nightId: Long) : ActionResult() {
        override val feedback = Feedback.NIGHT_STOPPED
    }

    data class NotAllowed(val reason: Reason) : ActionResult() {
        override val feedback = Feedback.ERROR
    }

    enum class Reason { NO_NIGHT_RUNNING, NIGHT_ALREADY_RUNNING, NOTHING_TO_UNDO }
}

/** The rules of the three tracking actions plus undo. All capture surfaces call these. */
class SleepTracker(
    private val repository: SleepRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend fun state(): TrackingState {
        val running = repository.runningNight()
        if (running != null) return TrackingState.Running(running)
        return TrackingState.Idle(repository.latestNight()?.let { NightStats.summarize(it) })
    }

    suspend fun startNight(): ActionResult {
        if (repository.runningNight() != null) {
            return ActionResult.NotAllowed(ActionResult.Reason.NIGHT_ALREADY_RUNNING)
        }
        repository.insertNight(clock.now(), timeZone())
        return ActionResult.Done(Feedback.NIGHT_STARTED)
    }

    suspend fun logWakeUp(): ActionResult {
        val night = repository.runningNight()
            ?: return ActionResult.NotAllowed(ActionResult.Reason.NO_NIGHT_RUNNING)
        val now = clock.now()
        val last = night.wakeUps.lastOrNull()
        if (last != null && now - last.time < DUPLICATE_WAKE_UP_WINDOW) {
            return ActionResult.IgnoredDuplicate
        }
        repository.insertWakeUp(night.id, now)
        return ActionResult.Done(Feedback.WOKE_UP)
    }

    suspend fun stopNight(): ActionResult {
        val night = repository.runningNight()
            ?: return ActionResult.NotAllowed(ActionResult.Reason.NO_NIGHT_RUNNING)
        val now = clock.now()
        repository.updateNightTimes(night.id, night.start, now)
        return if (now - night.start < VERY_SHORT_NIGHT) {
            ActionResult.StoppedVeryShort(night.id)
        } else {
            ActionResult.Done(Feedback.NIGHT_STOPPED)
        }
    }

    /** Reverts the most recent action if it happened less than [UNDO_WINDOW] ago. */
    suspend fun undoLast(): ActionResult {
        val night = repository.latestNight()
            ?: return ActionResult.NotAllowed(ActionResult.Reason.NOTHING_TO_UNDO)
        val now = clock.now()
        val lastWakeUp = night.wakeUps.lastOrNull()
        val end = night.end
        when {
            end != null -> {
                if (now - end > UNDO_WINDOW) return nothingToUndo()
                repository.updateNightTimes(night.id, night.start, null)
            }
            lastWakeUp != null -> {
                if (now - lastWakeUp.time > UNDO_WINDOW) return nothingToUndo()
                repository.deleteWakeUp(lastWakeUp.id)
            }
            else -> {
                if (now - night.start > UNDO_WINDOW) return nothingToUndo()
                repository.deleteNight(night.id)
            }
        }
        return ActionResult.Done(Feedback.UNDONE)
    }

    suspend fun discardNight(nightId: Long) = repository.deleteNight(nightId)

    /** True when a night has been running so long that the parent probably forgot to stop it. */
    suspend fun needsStopReminder(): Boolean {
        val night = repository.runningNight() ?: return false
        return clock.now() - night.start >= FORGOTTEN_STOP_AFTER
    }

    companion object {
        val DUPLICATE_WAKE_UP_WINDOW: Duration = 2.minutes
        val UNDO_WINDOW: Duration = 10.minutes
        val VERY_SHORT_NIGHT: Duration = 10.minutes
        val FORGOTTEN_STOP_AFTER: Duration = 16.hours
    }

    private fun nothingToUndo() = ActionResult.NotAllowed(ActionResult.Reason.NOTHING_TO_UNDO)
}
