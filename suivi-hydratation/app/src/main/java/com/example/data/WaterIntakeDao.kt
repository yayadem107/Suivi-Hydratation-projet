package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterIntakeDao {
    @Query("SELECT * FROM water_intake ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<WaterIntake>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: WaterIntake)

    @Delete
    suspend fun deleteRecord(record: WaterIntake)

    @Query("DELETE FROM water_intake")
    suspend fun deleteAll()

    @Query("DELETE FROM water_intake WHERE id = (SELECT id FROM water_intake ORDER BY timestamp DESC LIMIT 1)")
    suspend fun deleteLastRecord()
}
