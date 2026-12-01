package com.example.medreminder

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.util.Log

class SoundManager(private val context: Context) {

    companion object {
        @Volatile
        private var mediaPlayer: MediaPlayer? = null
        @Volatile
        private var isPlaying = false
        @Volatile
        private var currentSoundName: String? = "__init__"
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun playSound(soundName: String?, volume: Float = 1.0f) {
        synchronized(SoundManager::class.java) {
            try {
                // Если уже играет этот же звук, не перезапускаем его
                if (isPlaying && currentSoundName == soundName) {
                    Log.d("SoundManager", "Sound $soundName already playing, skipping restart")
                    return
                }

                stopSoundInternal()

                Log.d("SoundManager", "Starting loud sound: $soundName")
                
                // 1. Принудительно устанавливаем громкость БУДИЛЬНИКА на максимум
                val maxAlarmVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxAlarmVolume, 0)

                // 2. Запрашиваем аудиофокус, чтобы заглушить музыку/видео
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                        .build()
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                }

                val resId = when (soundName) {
                    "piano" -> R.raw.notification_piano
                    "nature" -> R.raw.notification_nature
                    "chime" -> R.raw.notification_chime
                    "soft" -> R.raw.notification_soft
                    else -> null
                }

                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val newPlayer = MediaPlayer()
                newPlayer.setAudioAttributes(audioAttributes)
                // Устанавливаем громкость плеера на максимум (1.0f), 
                // реальная громкость будет зависеть от STREAM_ALARM, который мы уже выкрутили
                newPlayer.setVolume(1.0f, 1.0f)
                newPlayer.isLooping = true

                if (resId != null) {
                    val afd = context.resources.openRawResourceFd(resId)
                    newPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                } else {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    newPlayer.setDataSource(context, uri!!)
                }

                newPlayer.prepare()
                newPlayer.start()
                
                mediaPlayer = newPlayer
                isPlaying = true
                currentSoundName = soundName

            } catch (e: Exception) {
                Log.e("SoundManager", "Critical error in playSound: ${e.message}", e)
                isPlaying = false
                currentSoundName = null
            }
        }
    }

    fun stopSound() {
        synchronized(SoundManager::class.java) {
            stopSoundInternal()
        }
    }

    private fun stopSoundInternal() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Error stopping sound: ${e.message}")
        }
        mediaPlayer = null
        isPlaying = false
        currentSoundName = null
        
        // Освобождаем фокус
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }
}
