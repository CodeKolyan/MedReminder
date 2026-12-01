package com.example.medreminder

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync() // Crucial for async work in BroadcastReceiver
        val action = intent.action
        val reminderId = intent.getIntExtra("reminder_id", -1)
        val reminderName = intent.getStringExtra("reminder_name") ?: ""
        val hour = intent.getIntExtra("reminder_hour", -1)
        val minute = intent.getIntExtra("reminder_minute", -1)
        val soundName = intent.getStringExtra("sound_name")
        val iconType = intent.getStringExtra("icon_type") ?: "pill"
        val doctorNote = intent.getStringExtra("doctor_note") ?: ""

        Log.d("ReminderAction", "Action received: $action for ID: $reminderId")

        // 1. Stop active services and sound
        try {
            val soundManager = SoundManager(context)
            soundManager.stopSound()
            
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (reminderId != -1) {
                notificationManager.cancel(reminderId)
                notificationManager.cancel(reminderId + 1000)
            }
            
            context.stopService(Intent(context, ReminderService::class.java))
        } catch (e: Exception) {
            Log.e("ReminderAction", "Error stopping services: ${e.message}")
        }

        // 2. Perform action in background
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    "ACTION_DONE" -> {
                        saveHistoryInternal(context, reminderId, hour, minute, "TAKEN")
                    }
                    "ACTION_SKIP" -> {
                        saveHistoryInternal(context, reminderId, hour, minute, "SKIPPED")
                    }
                    "ACTION_SNOOZE" -> {
                        if (reminderId != -1) {
                            val scheduler = AlarmScheduler(context)
                            scheduler.snoozeAlarm(reminderId, reminderName, soundName, iconType, doctorNote, hour, minute)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun saveHistoryInternal(context: Context, reminderId: Int, hour: Int, minute: Int, status: String) {
        if (reminderId != -1 && hour != -1) {
            val database = AppDatabase.getDatabase(context)
            database.historyDao().insert(ReminderHistoryEntity(
                reminderId = reminderId,
                timestamp = System.currentTimeMillis(),
                hour = hour,
                minute = minute,
                status = status
            ))
        }
    }
}
