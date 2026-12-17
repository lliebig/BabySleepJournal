package de.leoliebig.babysleepjournal.shared.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [NightEntity::class, WakeUpEntity::class, SettingsEntity::class],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(SleepDatabaseConstructor::class)
internal abstract class SleepDatabase : RoomDatabase() {
    abstract fun sleepDao(): SleepDao
}

// Room generates the actual implementations for each platform.
@Suppress("KotlinNoActualForExpect")
internal expect object SleepDatabaseConstructor : RoomDatabaseConstructor<SleepDatabase> {
    override fun initialize(): SleepDatabase
}

internal const val DATABASE_FILE_NAME = "sleep_journal.db"

internal fun RoomDatabase.Builder<SleepDatabase>.buildSleepDatabase(): SleepDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
