package de.leoliebig.babysleepjournal.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.leoliebig.babysleepjournal.R
import de.leoliebig.babysleepjournal.TrackingAction
import de.leoliebig.babysleepjournal.shared.toClockText
import de.leoliebig.babysleepjournal.perform
import de.leoliebig.babysleepjournal.sleepJournal
import de.leoliebig.babysleepjournal.shared.NightStats
import de.leoliebig.babysleepjournal.shared.TrackingState
import de.leoliebig.babysleepjournal.shared.toHoursMinutes
import kotlin.time.Clock

/**
 * Home Screen widget with one big button for the next likely action.
 * "Woke up" is only shown while a night is running.
 */
class SleepWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val journal = context.sleepJournal
        val initial = journal.state()
        provideContent {
            // Glance keeps this composition alive between updates and does not run
            // provideGlance again, so the state has to be reloaded inside it. Every
            // action bumps REFRESH_KEY in the widget's state, which reloads it here.
            val refresh = currentState(REFRESH_KEY) ?: 0L
            val state by produceState(initial, refresh) { value = journal.state() }
            GlanceTheme {
                Content(state)
            }
        }
    }

    @Composable
    private fun Content(state: TrackingState) {
        val wide = LocalSize.current.width >= MEDIUM.width
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(24.dp)
                .padding(12.dp),
        ) {
            when (state) {
                is TrackingState.Idle -> Idle(state, wide)
                is TrackingState.Running -> Running(state, wide)
            }
        }
    }

    @Composable
    private fun ColumnScope.Idle(state: TrackingState.Idle, wide: Boolean) {
        val context = LocalContext.current
        val last = state.lastNight
        val info = @Composable {
            Column {
                Text(context.getString(R.string.last_night), style = secondary)
                Text(last?.duration?.toHoursMinutes() ?: context.getString(R.string.no_nights_yet), style = headline)
                if (last != null) Text(context.resources.getQuantityString(R.plurals.wake_ups, last.wakeUpCount, last.wakeUpCount), style = secondary)
            }
        }
        val start = @Composable { modifier: GlanceModifier ->
            BigButton(context.getString(R.string.start_night), actionRunCallback<StartNightAction>(), modifier)
        }
        if (wide) {
            Row(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.defaultWeight()) { info() }
                start(GlanceModifier.width(150.dp).fillMaxHeight())
            }
        } else {
            info()
            Spacer(GlanceModifier.height(6.dp))
            start(GlanceModifier.fillMaxWidth().defaultWeight())
        }
    }

    @Composable
    private fun ColumnScope.Running(state: TrackingState.Running, wide: Boolean) {
        val context = LocalContext.current
        val summary = NightStats.summarize(state.night, Clock.System.now())
        val since = context.getString(R.string.since, summary.start.toClockText())
        val buttons = @Composable { modifier: GlanceModifier ->
            Column(modifier) {
                BigButton(context.getString(R.string.woke_up), actionRunCallback<WokeUpAction>(), GlanceModifier.fillMaxWidth().defaultWeight())
                Spacer(GlanceModifier.height(6.dp))
                SmallButton(context.getString(R.string.stop_night), actionRunCallback<StopNightAction>())
            }
        }
        if (wide) {
            Row(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.defaultWeight()) {
                    Text(context.getString(R.string.night_running), style = secondary)
                    Text(summary.duration.toHoursMinutes(), style = headline)
                    Text(since, style = secondary)
                    Text(context.resources.getQuantityString(R.plurals.wake_ups, summary.wakeUpCount, summary.wakeUpCount), style = secondary)
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        context.getString(R.string.undo_last_tap),
                        style = secondary,
                        modifier = GlanceModifier.clickable(actionRunCallback<UndoAction>()),
                    )
                }
                buttons(GlanceModifier.width(150.dp).fillMaxHeight())
            }
        } else {
            Row(GlanceModifier.fillMaxWidth()) {
                Text(since, style = secondary, modifier = GlanceModifier.defaultWeight())
                Text(context.resources.getQuantityString(R.plurals.wake_ups, summary.wakeUpCount, summary.wakeUpCount), style = secondary)
            }
            Spacer(GlanceModifier.height(6.dp))
            buttons(GlanceModifier.fillMaxWidth().defaultWeight())
        }
    }

    @Composable
    private fun BigButton(label: String, action: androidx.glance.action.Action, modifier: GlanceModifier) {
        Column(
            modifier = modifier
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(16.dp)
                .clickable(action),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onPrimaryContainer))
        }
    }

    @Composable
    private fun SmallButton(label: String, action: androidx.glance.action.Action) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(36.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(12.dp)
                .clickable(action),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.onSecondaryContainer))
        }
    }

    private val headline @Composable get() = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface)
    private val secondary @Composable get() = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant)

    companion object {
        val REFRESH_KEY = longPreferencesKey("refresh")

        /** Reloads every placed widget from the database. Call after each tracking action. */
        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            manager.getGlanceIds(SleepWidget::class.java).forEach { id ->
                updateAppWidgetState(context, id) { prefs -> prefs[REFRESH_KEY] = System.currentTimeMillis() }
                SleepWidget().update(context, id)
            }
        }

        private val SMALL = DpSize(110.dp, 110.dp)
        private val MEDIUM = DpSize(250.dp, 110.dp)
    }
}

class SleepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SleepWidget()
}

class StartNightAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.perform(TrackingAction.START_NIGHT)
    }
}

class WokeUpAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.perform(TrackingAction.WOKE_UP)
    }
}

class StopNightAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.perform(TrackingAction.STOP_NIGHT)
    }
}

class UndoAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.perform(TrackingAction.UNDO)
    }
}
