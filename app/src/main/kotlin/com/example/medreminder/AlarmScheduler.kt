package com.example.medreminder

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val sdf = SimpleDateFormat("dd.yyyy HH:mm:ss", Locale.getDefault())

    private fun createAlarmIntent(reminder: Reminder, time: ReminderTime, timeIndex: Int, calendar: Calendar? = null): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.medreminder.ALARM_ACTION_${reminder.id}_${timeIndex}"
            // Важно: Uri должен быть таким же при создании и отмене
            val t = calendar?.timeInMillis ?: 0L
            data = Uri.parse("medreminder://reminder/${reminder.id}/${timeIndex}?t=$t")
            putExtra("reminder_id", reminder.id)
            putExtra("reminder_name", reminder.name)
            putExtra("reminder_hour", time.hour)
            putExtra("reminder_minute", time.minute)
            putExtra("notification_type", reminder.notificationType.name)
            putExtra("sound_name", reminder.soundName)
            putExtra("icon_type", reminder.iconType)
            putExtra("doctor_note", reminder.doctorNote)
            setPackage(context.packageName)
        }
    }

    fun scheduleAlarm(reminder: Reminder, time: ReminderTime, timeIndex: Int) {
        val now = Calendar.getInstance()
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, time.hour)
            set(Calendar.MINUTE, time.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (calendar.timeInMillis <= now.timeInMillis) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = createAlarmIntent(reminder, time, timeIndex, calendar)

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val requestCode = reminder.id * 1000 + timeIndex
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, flags)

        try {
            val mainIntent = Intent(context, MainActivity::class.java)
            val mainPI = PendingIntent.getActivity(context, requestCode + 500, mainIntent, (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0))
            
            val alarmInfo = AlarmManager.AlarmClockInfo(calendar.timeInMillis, mainPI)
            alarmManager.setAlarmClock(alarmInfo, pendingIntent)
            Log.d("AlarmScheduler", "Alarm PLANNED: ${reminder.name} at ${sdf.format(calendar.time)} (ID: ${reminder.id})")
        } catch (e: Exception) {
            Log.e("AlarmScheduler", "Error scheduling alarm", e)
        }
    }

    fun snoozeAlarm(reminderId: Int, reminderName: String, soundName: String?, iconType: String, doctorNote: String, hour: Int, minute: Int, notificationType: String = "LOUD") {
        val triggerTime = System.currentTimeMillis() + (10 * 60 * 1000)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.medreminder.SNOOZE_ACTION_$reminderId"
            data = Uri.parse("medreminder://snooze/$reminderId?t=$triggerTime")
            putExtra("reminder_id", reminderId)
            putExtra("reminder_name", reminderName)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
            putExtra("notification_type", notificationType)
            putExtra("sound_name", soundName)
            putExtra("icon_type", iconType)
            putExtra("doctor_note", doctorNote)
            setPackage(context.packageName)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        val pendingIntent = PendingIntent.getBroadcast(context, reminderId + 8000, intent, flags)
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerTime, null), pendingIntent)
    }

    fun cancelAllAlarmsForReminder(reminder: Reminder) {
        // 1. Отмена основных запланированных срабатываний
        reminder.times.forEachIndexed { index, time ->
            // Используем ту же логику создания Intent, что и при планировании
            // Для отмены нам не нужно точное время в Uri, но структура должна быть идентична
            val intent = Intent(context, AlarmReceiver::class.java).apply { 
                action = "com.example.medreminder.ALARM_ACTION_${reminder.id}_${index}"
                // Мы не знаем точно, какое время было в data при создании, 
                // поэтому при планировании я сделал t=0L для отмены (структура совпадает)
                setPackage(context.packageName)
            }
            
            // Пытаемся найти PendingIntent для каждого возможного времени
            // Нам нужно пройтись по широкому диапазону или использовать FLAG_NO_CREATE для проверки
            val requestCode = reminder.id * 1000 + index
            
            // Чтобы отмена сработала на 100%, мы должны создать ПРИМЕРНО такой же PendingIntent и вызвать cancel()
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_NO_CREATE
            
            // В Android для отмены аларма достаточно совпадения RequestCode и базового Intent (без данных)
            val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, flags)
            
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }

        // 2. Отмена отложенного напоминания (Snooze)
        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.medreminder.SNOOZE_ACTION_${reminder.id}"
            setPackage(context.packageName)
        }
        val snoozePI = PendingIntent.getBroadcast(context, reminder.id + 8000, snoozeIntent, PendingIntent.FLAG_NO_CREATE or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0))
        if (snoozePI != null) {
            alarmManager.cancel(snoozePI)
            snoozePI.cancel()
        }

        // 3. Удаление уведомлений
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(reminder.id)
        notificationManager.cancel(reminder.id + 1000)

        // 4. Остановка звука
        context.stopService(Intent(context, ReminderService::class.java))
        SoundManager(context).stopSound()
        
        Log.d("AlarmScheduler", "All alarms and notifications CANCELLED for reminder ID: ${reminder.id}")
    }

    fun scheduleAllAlarmsForReminder(reminder: Reminder) {
        cancelAllAlarmsForReminder(reminder)
        if (reminder.isActive) {
            reminder.times.forEachIndexed { index, time -> scheduleAlarm(reminder, time, index) }
        }
    }
}
