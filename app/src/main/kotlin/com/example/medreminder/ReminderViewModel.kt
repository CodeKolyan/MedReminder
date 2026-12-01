package com.example.medreminder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class ReminderViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val reminderDao = database.reminderDao()
    private val profileDao = database.profileDao()
    private val historyDao = database.historyDao()
    private val alarmScheduler = AlarmScheduler(application)

    val allReminders: Flow<List<ReminderEntity>> = reminderDao.getAllReminders()
    val medicalProfile: Flow<MedicalProfileEntity?> = profileDao.getMedicalProfile()
    val allWellBeingEntries: Flow<List<WellBeingEntity>> = profileDao.getAllWellBeingEntries()
    
    val todayHistory: Flow<List<ReminderHistoryEntity>> = flow {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        emitAll(historyDao.getHistoryForDay(calendar.timeInMillis))
    }

    // Reminder operations
    fun addReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = reminderDao.insert(reminder)
            val updatedReminder = toReminder(reminder.copy(id = id.toInt()))
            alarmScheduler.scheduleAllAlarmsForReminder(updatedReminder)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderDao.delete(reminder)
            alarmScheduler.cancelAllAlarmsForReminder(toReminder(reminder))
        }
    }

    fun updateReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderDao.update(reminder)
            val reminderObj = toReminder(reminder)
            alarmScheduler.cancelAllAlarmsForReminder(reminderObj)
            alarmScheduler.scheduleAllAlarmsForReminder(reminderObj)
        }
    }

    // Profile operations
    fun updateProfile(profile: MedicalProfileEntity) {
        viewModelScope.launch {
            profileDao.insertOrUpdateProfile(profile)
        }
    }

    // Well-being operations
    fun addWellBeingEntry(rating: Int, note: String) {
        viewModelScope.launch {
            profileDao.insertWellBeing(
                WellBeingEntity(
                    timestamp = System.currentTimeMillis(),
                    rating = rating,
                    note = note
                )
            )
        }
    }

    fun scheduleAllReminders() {
        viewModelScope.launch {
            allReminders.take(1).collect { entities ->
                entities.forEach { entity ->
                    alarmScheduler.scheduleAllAlarmsForReminder(toReminder(entity))
                }
            }
        }
    }

    fun toReminder(entity: ReminderEntity): Reminder {
        return Reminder(
            id = entity.id,
            name = entity.name,
            times = entity.times,
            isActive = entity.isActive,
            schedule = entity.schedule,
            selectedDays = entity.selectedDays,
            notificationType = entity.notificationType,
            soundName = entity.soundName,
            doctorNote = entity.doctorNote,
            iconType = entity.iconType,
            createdAt = entity.createdAt
        )
    }

    fun toEntity(reminder: Reminder): ReminderEntity {
        return ReminderEntity(
            id = reminder.id,
            name = reminder.name,
            times = reminder.times,
            isActive = reminder.isActive,
            schedule = reminder.schedule,
            selectedDays = reminder.selectedDays,
            notificationType = reminder.notificationType,
            soundName = reminder.soundName,
            doctorNote = reminder.doctorNote,
            iconType = reminder.iconType,
            createdAt = reminder.createdAt
        )
    }
}
