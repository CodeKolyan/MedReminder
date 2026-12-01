package com.example.medreminder

import android.util.Log

/**
 * Заглушка для аналитики. 
 * Когда решите подключить Firebase или Sentry, 
 * достаточно будет изменить реализацию только в этом файле.
 */
object AnalyticsHelper {
    private const val TAG = "MedAnalytics"

    fun logEvent(eventName: String, params: Map<String, String> = emptyMap()) {
        // Сейчас просто выводим в лог. В релизе здесь будет вызов Firebase
        Log.d(TAG, "Event: $eventName | Params: $params")
    }

    fun logError(message: String, throwable: Throwable? = null) {
        Log.e(TAG, "Error: $message", throwable)
    }

    // Примеры событий
    fun logReminderAdded(name: String) = logEvent("reminder_added", mapOf("name" to name))
    fun logReminderTaken(name: String) = logEvent("reminder_taken", mapOf("name" to name))
    fun logProfileUpdated() = logEvent("profile_updated")
}
