package com.example.sports.core.repository

import com.example.sports.core.database.SportRecord
import com.example.sports.core.database.SportRecordDao
import kotlinx.coroutines.flow.Flow

class SportRepository(private val sportRecordDao: SportRecordDao) {
    val allRecords: Flow<List<SportRecord>> = sportRecordDao.getAllRecords()

    suspend fun getRecordById(id: Int): SportRecord? {
        return sportRecordDao.getRecordById(id)
    }

    suspend fun insertRecord(record: SportRecord): Long {
        return sportRecordDao.insertRecord(record)
    }

    suspend fun deleteRecordById(id: Int) {
        sportRecordDao.deleteRecordById(id)
    }

    suspend fun clearAll() {
        sportRecordDao.clearAll()
    }
}
