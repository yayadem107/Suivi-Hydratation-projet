package com.example.data

import kotlinx.coroutines.flow.Flow

class WaterRepository(private val waterIntakeDao: WaterIntakeDao) {
    val allRecords: Flow<List<WaterIntake>> = waterIntakeDao.getAllRecords()

    suspend fun addRecord(amountMl: Int) {
        waterIntakeDao.insertRecord(WaterIntake(amountMl = amountMl))
    }

    suspend fun deleteRecord(record: WaterIntake) {
        waterIntakeDao.deleteRecord(record)
    }

    suspend fun resetAll() {
        waterIntakeDao.deleteAll()
    }

    suspend fun deleteLastRecord() {
        waterIntakeDao.deleteLastRecord()
    }
}
