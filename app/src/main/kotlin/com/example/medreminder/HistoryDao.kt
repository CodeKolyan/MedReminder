package com.example.medreminder

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM reminder_history WHERE timestamp >= :startOfDay")
    fun getHistoryForDay(startOfDay: Long): Flow<List<ReminderHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: ReminderHistoryEntity)
}
