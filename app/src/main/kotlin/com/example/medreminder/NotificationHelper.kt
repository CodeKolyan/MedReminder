package com.example.medreminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationHelper(private val context: Context) {

    companion object {
        // Версия v17 для полной очистки и использования ic_stat_name.png
        const val LOUD_CHANNEL_PREFIX = "med_rem_loud_v17_"
        const val NORMAL_CHANNEL_PREFIX = "med_rem_norm_v17_"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val sounds = listOf(null, "piano", "nature", "chime", "soft")

            sounds.forEach { soundName ->
                val normId = "$NORMAL_CHANNEL_PREFIX${soundName ?: "default"}"
                val normName = "Напоминания (Обычные)"
                val normChannel = NotificationChannel(normId, normName, NotificationManager.IMPORTANCE_HIGH).apply {
                    val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    setSound(defaultSoundUri, null)
                    enableVibration(true)
                }
                manager?.createNotificationChannel(normChannel)

                val loudId = "$LOUD_CHANNEL_PREFIX${soundName ?: "default"}"
                val loudName = "Будильник (${getDisplayName(soundName)})"
                val loudChannel = NotificationChannel(loudId, loudName, NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 500, 200, 500)
                    setBypassDnd(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager?.createNotificationChannel(loudChannel)
            }
        }
    }

    private fun getDisplayName(soundName: String?): String {
        return when(soundName) {
            "piano" -> "Пианино"
            "nature" -> "Природа"
            "chime" -> "Звон"
            "soft" -> "Мягкий"
            else -> "По умолчанию"
        }
    }

    fun getReminderNotification(
        reminderName: String,
        timeText: String,
        isLoud: Boolean,
        reminderId: Int,
        soundName: String? = null,
        hour: Int = 0,
        minute: Int = 0,
        iconType: String = "pill",
        doctorNote: String = ""
    ): Notification {
        val channelId = if (isLoud) {
            "$LOUD_CHANNEL_PREFIX${soundName ?: "default"}"
        } else {
            "$NORMAL_CHANNEL_PREFIX${soundName ?: "default"}"
        }

        val baseCode = reminderId * 1000 + hour * 60 + minute
        val uniqueUri = Uri.parse("medreminder://notification/$reminderId/$hour/$minute")

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val fullScreenIntent = Intent(context, FullscreenAlertActivity::class.java).apply {
            action = "com.example.medreminder.FULL_SCREEN_ACTION_$baseCode"
            data = uniqueUri
            putExtra("reminder_id", reminderId)
            putExtra("reminder_name", reminderName)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
            putExtra("sound_name", soundName)
            putExtra("icon_type", iconType)
            putExtra("doctor_note", doctorNote)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(context, baseCode + 10, fullScreenIntent, pendingIntentFlags)

        val doneIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "ACTION_DONE"
            data = uniqueUri
            putExtra("reminder_id", reminderId)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
        }
        val donePendingIntent = PendingIntent.getBroadcast(context, baseCode + 20, doneIntent, pendingIntentFlags)

        val skipIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "ACTION_SKIP"
            data = uniqueUri
            putExtra("reminder_id", reminderId)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(context, baseCode + 30, skipIntent, pendingIntentFlags)

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "ACTION_SNOOZE"
            data = uniqueUri
            putExtra("reminder_id", reminderId)
            putExtra("reminder_name", reminderName)
            putExtra("reminder_hour", hour)
            putExtra("reminder_minute", minute)
            putExtra("notification_type", if (isLoud) "LOUD" else "NORMAL")
            putExtra("sound_name", soundName)
            putExtra("icon_type", iconType)
            putExtra("doctor_note", doctorNote)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(context, baseCode + 40, snoozeIntent, pendingIntentFlags)

        val emoji = when(iconType) {
            "pill" -> "💊"
            "tablet" -> "⚪"
            "bottle" -> "🧪"
            "syringe" -> "💉"
            "drops" -> "💧"
            "thermometer" -> "🌡️"
            else -> "💊"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            // Использование вашего файла ic_stat_name.png
            .setSmallIcon(R.drawable.ic_stat_name)
            .setContentTitle("$emoji ПОРА ПРИНЯТЬ: $reminderName")
            .setContentText("Назначено на $timeText")
            .setPriority(if (isLoud) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isLoud) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isLoud)
            .setAutoCancel(true)
            .setColor(context.getColor(R.color.primaryMain))
            .addAction(0, "ПРИНЯЛ", donePendingIntent)
            .addAction(0, "ПРОПУСК", skipPendingIntent)
            .addAction(0, "+10 МИН", snoozePendingIntent)

        if (isLoud) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
            builder.setVibrate(longArrayOf(0, 500, 200, 500))
        }

        return builder.build()
    }

    fun showReminderNotification(reminderName: String, timeText: String, isLoud: Boolean, reminderId: Int, soundName: String? = null, hour: Int = 0, minute: Int = 0, iconType: String = "pill", doctorNote: String = "") {
        val notification = getReminderNotification(reminderName, timeText, isLoud, reminderId, soundName, hour, minute, iconType, doctorNote)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(reminderId, notification)
    }
}
