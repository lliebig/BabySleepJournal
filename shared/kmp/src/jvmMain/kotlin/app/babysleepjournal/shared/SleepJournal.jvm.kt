package app.babysleepjournal.shared

import androidx.room.Room
import app.babysleepjournal.shared.data.SleepDatabase

/** JVM entry point, used by tests. */
fun createSleepJournal(databasePath: String): SleepJournal =
    SleepJournal.create(Room.databaseBuilder<SleepDatabase>(name = databasePath))
