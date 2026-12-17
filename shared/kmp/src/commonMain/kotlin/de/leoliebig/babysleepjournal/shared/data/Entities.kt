package de.leoliebig.babysleepjournal.shared.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "nights", indices = [Index("start_epoch_ms")])
internal data class NightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "start_epoch_ms") val startEpochMs: Long,
    @ColumnInfo(name = "end_epoch_ms") val endEpochMs: Long?,
    @ColumnInfo(name = "time_zone") val timeZone: String,
)

@Entity(
    tableName = "wake_ups",
    foreignKeys = [
        ForeignKey(
            entity = NightEntity::class,
            parentColumns = ["id"],
            childColumns = ["night_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("night_id")],
)
internal data class WakeUpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "night_id") val nightId: Long,
    @ColumnInfo(name = "time_epoch_ms") val timeEpochMs: Long,
)

/** Single-row table for app settings. */
@Entity(tableName = "settings")
internal data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    @ColumnInfo(name = "vibration_enabled") val vibrationEnabled: Boolean,
    @ColumnInfo(name = "vibration_intensity") val vibrationIntensity: String,
)
