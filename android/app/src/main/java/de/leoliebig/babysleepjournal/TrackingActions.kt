package de.leoliebig.babysleepjournal

import android.content.Context
import androidx.glance.appwidget.updateAll
import de.leoliebig.babysleepjournal.widget.SleepWidget
import de.leoliebig.babysleepjournal.shared.ActionResult
import de.leoliebig.babysleepjournal.shared.SleepTracker

enum class TrackingAction { START_NIGHT, WOKE_UP, STOP_NIGHT, UNDO }

/** Runs an action from any surface, confirms it and refreshes every surface that shows the state. */
suspend fun Context.perform(action: TrackingAction): ActionResult {
    val journal = sleepJournal
    val tracker: SleepTracker = journal.tracker
    val result = when (action) {
        TrackingAction.START_NIGHT -> tracker.startNight()
        TrackingAction.WOKE_UP -> tracker.logWakeUp()
        TrackingAction.STOP_NIGHT -> tracker.stopNight()
        TrackingAction.UNDO -> tracker.undoLast()
    }
    Haptics.play(this, journal.vibrationFor(result.feedback))
    SleepWidget().updateAll(this)
    return result
}
