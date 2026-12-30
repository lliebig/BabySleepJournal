package de.leoliebig.babysleepjournal

import android.app.Application
import de.leoliebig.babysleepjournal.shared.SleepJournal
import de.leoliebig.babysleepjournal.shared.createSleepJournal

class SleepJournalApp : Application() {
    val journal: SleepJournal by lazy { createSleepJournal(this) }
}

val android.content.Context.sleepJournal: SleepJournal
    get() = (applicationContext as SleepJournalApp).journal
