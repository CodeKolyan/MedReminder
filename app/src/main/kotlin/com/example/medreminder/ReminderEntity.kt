package com.example.medreminder

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "reminders")
@TypeConverters(Converters::class)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val times: List<ReminderTime>,
    val isActive: Boolean = true,
    val schedule: CustomSchedule,
    val selectedDays: List<Int>,
    val notificationType: NotificationType,
    val soundName: String? = null,
    val doctorNote: String = "",
    val iconType: String = "pill",
    val createdAt: Long = System.currentTimeMillis()
)