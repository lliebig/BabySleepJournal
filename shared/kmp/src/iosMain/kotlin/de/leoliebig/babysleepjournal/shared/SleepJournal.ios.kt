package de.leoliebig.babysleepjournal.shared

import androidx.room.Room
import de.leoliebig.babysleepjournal.shared.data.DATABASE_FILE_NAME
import de.leoliebig.babysleepjournal.shared.data.SleepDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

/**
 * Opens the journal in the App Group container, so the app, the widget extension
 * and App Intents all read and write the same database.
 */
@OptIn(ExperimentalForeignApi::class)
fun createSleepJournal(appGroupId: String): SleepJournal {
    val container = NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(appGroupId)
        ?: error("App Group $appGroupId is not configured for this target")
    val path = requireNotNull(container.path) + "/" + DATABASE_FILE_NAME
    return SleepJournal.create(Room.databaseBuilder<SleepDatabase>(name = path))
}
