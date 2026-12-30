package de.leoliebig.babysleepjournal.shared

import androidx.room.Room
import de.leoliebig.babysleepjournal.shared.data.SleepDatabase

/** JVM entry point, used by tests. */
fun createSleepJournal(databasePath: String): SleepJournal =
    SleepJournal.create(Room.databaseBuilder<SleepDatabase>(name = databasePath))
