package app.babysleepjournal.android

import android.app.Application
import app.babysleepjournal.shared.SleepJournal
import app.babysleepjournal.shared.createSleepJournal

class SleepJournalApp : Application() {
    val journal: SleepJournal by lazy { createSleepJournal(this) }
}

val android.content.Context.sleepJournal: SleepJournal
    get() = (applicationContext as SleepJournalApp).journal
