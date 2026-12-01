package com.example.medreminder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminder_history")
data class ReminderHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val reminderId: Int,
    val timestamp: Long,
    val hour: Int,
    val minute: Int,
    val status: String // "TAKEN", "SKIPPED", "MISSED"
)
