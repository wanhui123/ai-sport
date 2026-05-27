package com.example.sports.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SportRecordDao {
    @Query("SELECT * FROM sport_records ORDER BY startTime DESC")
    fun getAllRecords(): Flow<List<SportRecord>>

    @Query("SELECT * FROM sport_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: Int): SportRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: SportRecord): Long

    @Query("DELETE FROM sport_records WHERE id = :id")
    suspend fun deleteRecordById(id: Int)

    @Query("DELETE FROM sport_records")
    suspend fun clearAll()
}
