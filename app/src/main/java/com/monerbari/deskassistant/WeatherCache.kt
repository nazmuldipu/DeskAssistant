package com.monerbari.deskassistant

import android.content.Context
import androidx.core.content.edit
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Keeps the last good Open-Meteo answer on the phone, so the screen
 * has weather straight away after a restart instead of waiting for the network.
 */
class WeatherCache(context: Context) {
    private val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    /** The saved forecast, or null if nothing has been saved yet (or it can't be read). */
    fun load(): Forecast? = prefs.getString(KEY_JSON, null)?.let { json ->
        runCatching { parseForecast(json) }.getOrNull()
    }

    /** When the saved forecast was downloaded, or null if there is none. */
    fun savedAt(): LocalDateTime? {
        val millis = prefs.getLong(KEY_SAVED_AT, 0L)
        if (millis == 0L) return null
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
    }

    fun save(json: String) {
        prefs.edit {
            putString(KEY_JSON, json)
            putLong(KEY_SAVED_AT, System.currentTimeMillis())
        }
    }

    private companion object {
        const val KEY_JSON = "json"
        const val KEY_SAVED_AT = "savedAt"
    }
}
