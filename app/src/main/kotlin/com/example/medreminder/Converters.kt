package com.example.medreminder

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {

    @TypeConverter
    fun fromReminderTimeList(value: List<ReminderTime>): String {
        return Gson().toJson(value)
    }

    @TypeConverter
    fun toReminderTimeList(value: String): List<ReminderTime> {
        val type = object : TypeToken<List<ReminderTime>>() {}.type
        return Gson().fromJson(value, type)
    }

    @TypeConverter
    fun fromIntList(value: List<Int>): String {
        return Gson().toJson(value)
    }

    @TypeConverter
    fun toIntList(value: String): List<Int> {
        val type = object : TypeToken<List<Int>>() {}.type
        return Gson().fromJson(value, type)
    }

    @TypeConverter
    fun fromCustomSchedule(schedule: CustomSchedule): String {
        return schedule.name
    }

    @TypeConverter
    fun toCustomSchedule(value: String): CustomSchedule {
        return CustomSchedule.valueOf(value)
    }

    @TypeConverter
    fun fromNotificationType(type: NotificationType): String {
        return type.name
    }

    @TypeConverter
    fun toNotificationType(value: String): NotificationType {
        return NotificationType.valueOf(value)
    }
}