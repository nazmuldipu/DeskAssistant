package com.monerbari.deskassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

data class DayWeather(
    val date: String,
    val max: Double,
    val min: Double,
    val code: Int
)

fun weatherIcon(code: Int): String = when (code) {
    0 -> "☀️"
    1, 2 -> "⛅"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..67, in 80..82 -> "🌧️"
    in 95..99 -> "⛈️"
    else -> "🌡️"
}

suspend fun fetchWeather(): List<DayWeather> = withContext(Dispatchers.IO) {
    val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=23.81&longitude=90.41" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code" +
            "&timezone=Asia%2FDhaka"
    val json = JSONObject(URL(url).readText())
    val daily = json.getJSONObject("daily")
    val dates = daily.getJSONArray("time")
    val maxes = daily.getJSONArray("temperature_2m_max")
    val mins = daily.getJSONArray("temperature_2m_min")
    val codes = daily.getJSONArray("weather_code")
    List(dates.length()) { i ->
        DayWeather(
            dates.getString(i),
            maxes.getDouble(i),
            mins.getDouble(i),
            codes.getInt(i)
        )
    }
}