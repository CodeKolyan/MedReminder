package com.example.medreminder

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import java.util.Locale

class ReminderService : Service() {

    private lateinit var soundManager: SoundManager
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        Log.d("ReminderService", "Service Created")
        soundManager = SoundManager(this)
        
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MedReminder:ServiceWakeLock")
        // Держим систему бодрой, пока играет музыка
        wakeLock?.acquire(10 * 60 * 1000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("ReminderService", "Service onStartCommand triggered")
        
        val reminderName = intent?.getStringExtra("reminder_name") ?: "Лекарство"
        val reminderId = intent?.getIntExtra("reminder_id", 0) ?: 0
        val soundName = intent?.getStringExtra("sound_name")
        val hour = intent?.getIntExtra("reminder_hour", 0) ?: 0
        val minute = intent?.getIntExtra("reminder_minute", 0) ?: 0
        val iconType = intent?.getStringExtra("icon_type") ?: "pill"
        val doctorNote = intent?.getStringExtra("doctor_note") ?: ""
        val onlyFullscreen = intent?.getBooleanExtra("ONLY_FULLSCREEN", false) ?: false
        
        val timeText = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

        if (!onlyFullscreen) {
            // 1. СРАЗУ создаем уведомление
            val notificationHelper = NotificationHelper(this)
            val notification = notificationHelper.getReminderNotification(
                reminderName = reminderName,
                timeText = timeText,
                isLoud = true,
                reminderId = reminderId,
                soundName = soundName,
                hour = hour,
                minute = minute,
                iconType = iconType,
                doctorNote = doctorNote
            )

            // 2. СРАЗУ переводим в Foreground (критично для стабильности на Android 13/14)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(reminderId + 1000, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(reminderId + 1000, notification)
                }
            } catch (e: Exception) {
                Log.e("ReminderService", "startForeground failed", e)
            }
        }

        // 3. Запускаем звук (громко и сразу)
        soundManager.playSound(soundName)

        // 4. Показываем полноэкранное окно ТОЛЬКО если экран выключен ИЛИ если пришел флаг ONLY_FULLSCREEN
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val isScreenOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            powerManager.isInteractive
        } else {
            @Suppress("DEPRECATION")
            powerManager.isScreenOn
        }

        if (!isScreenOn || onlyFullscreen) {
            val fullScreenIntent = Intent(this, FullscreenAlertActivity::class.java).apply {
                putExtras(intent ?: Intent())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or 
                         Intent.FLAG_ACTIVITY_CLEAR_TOP or 
                         Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            
            try {
                startActivity(fullScreenIntent)
            } catch (e: Exception) {
                Log.e("ReminderService", "startActivity failed, relying on notification", e)
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        Log.d("ReminderService", "Service Destroyed")
        soundManager.stopSound()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
