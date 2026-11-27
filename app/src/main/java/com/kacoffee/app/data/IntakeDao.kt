package com.kacoffee.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IntakeDao {
    @Query("SELECT * FROM intake_records WHERE timestampMillis >= :sinceMillis AND countInIntake = 1 ORDER BY timestampMillis DESC")
    fun observeSince(sinceMillis: Long): Flow<List<IntakeEntity>>

    @Query("SELECT * FROM intake_records WHERE isJournal = 1 ORDER BY timestampMillis DESC")
    fun observeJournal(): Flow<List<IntakeEntity>>

    @Query("SELECT * FROM intake_records WHERE timestampMillis >= :dayStartMillis AND countInIntake = 1")
    suspend fun getTodaySync(dayStartMillis: Long): List<IntakeEntity>

    @Query("SELECT * FROM intake_records WHERE timestampMillis >= :sinceMillis AND countInIntake = 1 ORDER BY timestampMillis DESC")
    suspend fun getSinceSync(sinceMillis: Long): List<IntakeEntity>

    @Query("SELECT * FROM intake_records ORDER BY timestampMillis DESC")
    suspend fun getAllSync(): List<IntakeEntity>

    @Insert
    suspend fun insert(record: IntakeEntity): Long

    @Insert
    suspend fun insertAll(records: List<IntakeEntity>)

    @Update
    suspend fun update(record: IntakeEntity)

    @Delete
    suspend fun delete(record: IntakeEntity)

    @Query("DELETE FROM intake_records WHERE timestampMillis >= :dayStartMillis AND countInIntake = 1")
    suspend fun clearToday(dayStartMillis: Long)
}
