package de.leoliebig.babysleepjournal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.leoliebig.babysleepjournal.shared.Feedback
import de.leoliebig.babysleepjournal.shared.FeedbackSettings
import de.leoliebig.babysleepjournal.shared.NightSummary
import de.leoliebig.babysleepjournal.shared.SleepJournal
import de.leoliebig.babysleepjournal.shared.TrackingState
import de.leoliebig.babysleepjournal.shared.VibrationIntensity
import de.leoliebig.babysleepjournal.shared.WeeklyStats
import de.leoliebig.babysleepjournal.shared.toClockText
import de.leoliebig.babysleepjournal.shared.toHoursMinutes
import kotlinx.coroutines.launch

private data class ScreenData(
    val state: TrackingState,
    val weekly: WeeklyStats?,
    val nights: List<NightSummary>,
    val settings: FeedbackSettings,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(journal: SleepJournal) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<ScreenData?>(null) }

    LaunchedEffect(refresh) {
        data = ScreenData(journal.state(), journal.lastSevenNights(), journal.journal(), journal.feedbackSettings())
    }

    fun run(action: TrackingAction) = scope.launch {
        context.perform(action)
        refresh++
    }

    fun saveSettings(settings: FeedbackSettings) = scope.launch {
        journal.saveFeedbackSettings(settings)
        refresh++
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.journal)) }) }) { padding ->
        val current = data ?: return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { TrackingCard(current.state, ::run) }
            current.weekly?.let { item { WeeklyCard(it) } }
            items(current.nights, key = { it.night.id }) { NightRow(it) }
            item {
                SettingsCard(current.settings, ::saveSettings) {
                    scope.launch { Haptics.play(context, journal.vibrationFor(Feedback.WOKE_UP)) }
                }
            }
        }
    }
}

@Composable
private fun TrackingCard(state: TrackingState, run: (TrackingAction) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                is TrackingState.Idle -> {
                    Button(onClick = { run(TrackingAction.START_NIGHT) }, modifier = Modifier.fillMaxWidth().height(72.dp)) {
                        Text(stringResource(R.string.start_night), style = MaterialTheme.typography.titleLarge)
                    }
                }
                is TrackingState.Running -> {
                    Text(stringResource(R.string.night_running), style = MaterialTheme.typography.labelLarge)
                    Text(
                        pluralStringResource(R.plurals.wake_ups, state.night.wakeUps.size, state.night.wakeUps.size),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = { run(TrackingAction.WOKE_UP) }, modifier = Modifier.fillMaxWidth().height(72.dp)) {
                        Text(stringResource(R.string.woke_up), style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedButton(onClick = { run(TrackingAction.STOP_NIGHT) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.stop_night))
                    }
                    TextButton(onClick = { run(TrackingAction.UNDO) }) { Text(stringResource(R.string.undo_last_tap)) }
                }
            }
        }
    }
}

@Composable
private fun WeeklyCard(stats: WeeklyStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.last_seven_nights), style = MaterialTheme.typography.titleMedium)
            Text("Average night: ${stats.averageDuration.toHoursMinutes()}")
            Text("Average wake-ups: ${"%.1f".format(stats.averageWakeUps)}")
            stats.averageBedtime?.let { Text("Average bedtime: ${it.toClockText()}") }
            Text("Longest stretch: ${stats.longestStretch.toHoursMinutes()}")
        }
    }
}

@Composable
private fun NightRow(summary: NightSummary) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(summary.date.toString(), style = MaterialTheme.typography.titleSmall)
                Text("${summary.start.toClockText()} – ${summary.end?.toClockText() ?: "…"}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(summary.duration.toHoursMinutes(), style = MaterialTheme.typography.titleSmall)
                Text(pluralStringResource(R.plurals.wake_ups, summary.wakeUpCount, summary.wakeUpCount), style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
    }
}

@Composable
private fun SettingsCard(settings: FeedbackSettings, save: (FeedbackSettings) -> Unit, test: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.vibration_feedback), modifier = Modifier.weight(1f))
                Switch(checked = settings.vibrationEnabled, onCheckedChange = { save(settings.copy(vibrationEnabled = it)) })
            }
            if (settings.vibrationEnabled) {
                Text(stringResource(R.string.intensity))
                val labels = listOf(R.string.intensity_low, R.string.intensity_medium, R.string.intensity_high)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                        VibrationIntensity.entries.forEachIndexed { i, level ->
                            SegmentedButton(
                                selected = settings.intensity == level,
                                onClick = { save(settings.copy(intensity = level)) },
                                shape = SegmentedButtonDefaults.itemShape(i, VibrationIntensity.entries.size),
                            ) { Text(stringResource(labels[i])) }
                        }
                    }
                    TextButton(onClick = test) { Text(stringResource(R.string.test_vibration)) }
                }
            }
        }
    }
}

