package app.babysleepjournal.shared

import android.content.Context
import androidx.room.Room
import app.babysleepjournal.shared.data.DATABASE_FILE_NAME
import app.babysleepjournal.shared.data.SleepDatabase

fun createSleepJournal(context: Context): SleepJournal {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(DATABASE_FILE_NAME)
    return SleepJournal.create(Room.databaseBuilder<SleepDatabase>(appContext, dbFile.absolutePath))
}
