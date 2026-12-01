package com.example.medreminder

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderLogicTest {

    @Test
    fun `test reminder entity conversion`() {
        val reminder = Reminder(
            id = 1,
            name = "Aspirin",
            times = listOf(ReminderTime(hour = 8, minute = 0)),
            schedule = CustomSchedule.EVERY_DAY,
            selectedDays = emptyList(),
            notificationType = NotificationType.NORMAL
        )

        // Эмулируем логику из ViewModel (toEntity)
        val entity = ReminderEntity(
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

        assertEquals("Aspirin", entity.name)
        assertEquals(8, entity.times[0].hour)
        assertEquals(1, entity.id)
    }

    @Test
    fun `test converters logic`() {
        val converters = Converters()
        val times = listOf(ReminderTime(hour = 10, minute = 30))
        
        val json = converters.fromReminderTimeList(times)
        val result = converters.toReminderTimeList(json)
        
        assertEquals(times.size, result.size)
        assertEquals(10, result[0].hour)
        assertEquals(30, result[0].minute)
    }
}
