package de.leoliebig.babysleepjournal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.leoliebig.babysleepjournal.ui.theme.BabySleepJournalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BabySleepJournalTheme {
                JournalScreen(sleepJournal)
            }
        }
    }
}
