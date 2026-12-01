package com.example.medreminder

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity

class FullscreenAlertActivity : ComponentActivity() {

    private lateinit var soundManager: SoundManager
    private var isDismissed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Настройка отображения поверх блокировки
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_fullscreen_alert)

        soundManager = SoundManager(this)
        val soundName = intent.getStringExtra("sound_name")
        soundManager.playSound(soundName)

        val reminderId = intent.getIntExtra("reminder_id", -1)
        val name = intent.getStringExtra("reminder_name") ?: "Прием лекарства"
        val hour = intent.getIntExtra("reminder_hour", 0)
        val minute = intent.getIntExtra("reminder_minute", 0)
        val iconType = intent.getStringExtra("icon_type") ?: "pill"
        val doctorNote = intent.getStringExtra("doctor_note") ?: ""
        
        val timeText = String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute)

        val emoji = when(iconType) {
            "pill" -> "💊"
            "tablet" -> "⚪"
            "bottle" -> "🧪"
            "syringe" -> "💉"
            "drops" -> "💧"
            "thermometer" -> "🌡️"
            else -> "💊"
        }

        findViewById<TextView>(R.id.tv_emoji).text = emoji
        findViewById<TextView>(R.id.tv_reminder_name).text = name
        findViewById<TextView>(R.id.tv_reminder_time).text = timeText
        
        val tvNote = findViewById<TextView>(R.id.tv_doctor_note)
        if (doctorNote.isNotBlank()) {
            tvNote.text = "📝 $doctorNote"
            tvNote.visibility = View.VISIBLE
        } else {
            tvNote.visibility = View.GONE
        }

        findViewById<Button>(R.id.btn_take).setOnClickListener {
            if (reminderId != -1) {
                val doneIntent = Intent(this, ReminderActionReceiver::class.java).apply {
                    action = "ACTION_DONE"
                    putExtra("reminder_id", reminderId)
                    putExtra("reminder_hour", hour)
                    putExtra("reminder_minute", minute)
                }
                sendBroadcast(doneIntent)
            }
            dismissAlarm(reminderId)
        }

        findViewById<Button>(R.id.btn_snooze).setOnClickListener {
            if (reminderId != -1) {
                Log.d("FullscreenAlert", "Snoozing reminder ID: $reminderId")
                val scheduler = AlarmScheduler(applicationContext)
                scheduler.snoozeAlarm(reminderId, name, soundName, iconType, doctorNote, hour, minute)
            }
            dismissAlarm(reminderId)
        }

        findViewById<Button>(R.id.btn_skip).setOnClickListener {
            if (reminderId != -1) {
                val skipIntent = Intent(this, ReminderActionReceiver::class.java).apply {
                    action = "ACTION_SKIP"
                    putExtra("reminder_id", reminderId)
                    putExtra("reminder_hour", hour)
                    putExtra("reminder_minute", minute)
                }
                sendBroadcast(skipIntent)
            }
            dismissAlarm(reminderId)
        }
    }

    private fun dismissAlarm(reminderId: Int) {
        if (isDismissed) return
        isDismissed = true
        
        soundManager.stopSound()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (reminderId != -1) {
            notificationManager.cancel(reminderId)
            notificationManager.cancel(reminderId + 1000) // Cancel service notification
        }
        stopService(Intent(this, ReminderService::class.java))
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            finishAndRemoveTask()
        } else {
            finish()
        }
    }

    override fun onDestroy() {
        soundManager.stopSound()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}
}
