package de.leoliebig.babysleepjournal.shared.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert

@Dao
internal interface SleepDao {
    @Query("SELECT * FROM nights WHERE end_epoch_ms IS NULL ORDER BY start_epoch_ms DESC LIMIT 1")
    suspend fun runningNight(): NightEntity?

    @Query("SELECT * FROM nights ORDER BY start_epoch_ms DESC LIMIT :limit")
    suspend fun nights(limit: Int): List<NightEntity>

    @Query("SELECT * FROM nights WHERE id = :id")
    suspend fun night(id: Long): NightEntity?

    @Insert
    suspend fun insertNight(night: NightEntity): Long

    @Query("UPDATE nights SET start_epoch_ms = :startEpochMs, end_epoch_ms = :endEpochMs WHERE id = :id")
    suspend fun updateNightTimes(id: Long, startEpochMs: Long, endEpochMs: Long?)

    @Query("DELETE FROM nights WHERE id = :id")
    suspend fun deleteNight(id: Long)

    @Query("SELECT * FROM wake_ups WHERE night_id IN (:nightIds) ORDER BY time_epoch_ms")
    suspend fun wakeUpsFor(nightIds: List<Long>): List<WakeUpEntity>

    @Insert
    suspend fun insertWakeUp(wakeUp: WakeUpEntity): Long

    @Query("UPDATE wake_ups SET time_epoch_ms = :timeEpochMs WHERE id = :id")
    suspend fun updateWakeUp(id: Long, timeEpochMs: Long)

    @Query("DELETE FROM wake_ups WHERE id = :id")
    suspend fun deleteWakeUp(id: Long)

    @Query("SELECT * FROM settings WHERE id = 0")
    suspend fun settings(): SettingsEntity?

    @Upsert
    suspend fun saveSettings(settings: SettingsEntity)
}
