package com.monerbari.deskassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** The one place the app knows about. Used by the weather request and the moon. */
object Dhaka {
    const val LAT = 23.81
    const val LON = 90.41
}

/** One day of the forecast. Times are local Dhaka time, like "2026-12-27T06:39". */
data class DayWeather(
    val date: String,
    val max: Double,
    val min: Double,
    val code: Int,
    val rainChance: Int,       // highest chance of rain that day, 0..100
    val sunrise: String,
    val sunset: String,
    val daylightSeconds: Double,
    val uvMax: Double
)

/** Conditions right now. */
data class CurrentWeather(
    val temp: Double,
    val feelsLike: Double,
    val code: Int
)

/** Everything one fetch returns. */
data class Forecast(
    val current: CurrentWeather,
    val days: List<DayWeather>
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

/** Short words for a WMO weather code, e.g. 51 -> "Light drizzle". */
fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51 -> "Light drizzle"
    53 -> "Drizzle"
    55 -> "Heavy drizzle"
    56, 57 -> "Freezing drizzle"
    61 -> "Light rain"
    63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    in 71..77 -> "Snow"
    80 -> "Light showers"
    81 -> "Showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Storm with hail"
    else -> "—"
}

/** Downloads the forecast and returns Open-Meteo's raw JSON text (so it can also be saved). */
suspend fun downloadWeather(): String = withContext(Dispatchers.IO) {
    val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${Dhaka.LAT}&longitude=${Dhaka.LON}" +
            "&current=temperature_2m,apparent_temperature,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min,weather_code," +
            "precipitation_probability_max,sunrise,sunset,daylight_duration,uv_index_max" +
            "&timezone=Asia%2FDhaka" +
            "&forecast_days=5"
    // Give up after 15 s instead of waiting forever on a bad connection
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    try {
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

/** Turns Open-Meteo's JSON text into a [Forecast]. */
fun parseForecast(text: String): Forecast {
    val json = JSONObject(text)

    val now = json.getJSONObject("current")
    val current = CurrentWeather(
        temp = now.getDouble("temperature_2m"),
        feelsLike = now.getDouble("apparent_temperature"),
        code = now.getInt("weather_code")
    )

    val daily = json.getJSONObject("daily")
    val dates = daily.getJSONArray("time")
    val maxes = daily.getJSONArray("temperature_2m_max")
    val mins = daily.getJSONArray("temperature_2m_min")
    val codes = daily.getJSONArray("weather_code")
    val rain = daily.getJSONArray("precipitation_probability_max")
    val sunrises = daily.getJSONArray("sunrise")
    val sunsets = daily.getJSONArray("sunset")
    val daylight = daily.getJSONArray("daylight_duration")
    val uv = daily.getJSONArray("uv_index_max")
    val days = List(dates.length()) { i ->
        DayWeather(
            date = dates.getString(i),
            max = maxes.getDouble(i),
            min = mins.getDouble(i),
            code = codes.getInt(i),
            rainChance = rain.optInt(i, 0),
            sunrise = sunrises.getString(i),
            sunset = sunsets.getString(i),
            daylightSeconds = daylight.optDouble(i, 0.0),
            uvMax = uv.optDouble(i, 0.0)
        )
    }
    return Forecast(current, days)
}
