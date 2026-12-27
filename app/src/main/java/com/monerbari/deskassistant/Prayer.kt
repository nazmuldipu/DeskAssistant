package com.monerbari.deskassistant

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/** One prayer: its name (Dhuhr becomes "Jumu'ah" on Fridays) and its start time. */
data class Prayer(val name: String, val time: LocalTime)

/**
 * Today's five prayer times, calculated on the phone (no network).
 *
 * Algorithm from PrayTimes.org, with the settings used in Bangladesh:
 * - Karachi method: Fajr and Isha when the sun is 18° below the horizon
 * - Hanafi Asr: when an object's shadow is twice its length plus its noon shadow
 * - Maghrib at sunset
 *
 * Checked against the Aladhan API (method 1, school 1) for Dhaka.
 */
fun prayerTimes(
    date: LocalDate,
    latitude: Double = Dhaka.LAT,
    longitude: Double = Dhaka.LON,
    utcOffsetHours: Double = 6.0
): List<Prayer> {
    // Julian date at local noon-ish, shifted by longitude, as PrayTimes does
    val jDate = julianDate(date) - longitude / (15 * 24)

    fun midDay(t: Double) = midDayAt(jDate, t)
    fun angleTime(angle: Double, t: Double, beforeNoon: Boolean) =
        angleTimeAt(jDate, latitude, angle, t, beforeNoon)

    // Hanafi Asr: the sun's altitude where the shadow is 2 x length + noon shadow
    fun asr(t: Double): Double {
        val decl = sunPosition(jDate + t).declination
        val angle = -acotD(2 + tanD(abs(latitude - decl)))
        return angleTime(angle, t, beforeNoon = false)
    }

    // Each calculation starts from a rough guess of when it happens (fraction of the day)
    val sunTimes = listOf(
        "Fajr" to angleTime(18.0, 5.0 / 24, beforeNoon = true),
        "Dhuhr" to midDay(12.0 / 24),
        "Asr" to asr(13.0 / 24),
        "Maghrib" to angleTime(0.833, 18.0 / 24, beforeNoon = false),
        "Isha" to angleTime(18.0, 18.0 / 24, beforeNoon = false),
    )

    val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
    return sunTimes.map { (name, sunHours) ->
        // Sun time -> clock time, rounded to the nearest minute
        val clockHours = sunHours + utcOffsetHours - longitude / 15
        val minutes = fix((clockHours * 60).roundToInt().toDouble(), 24.0 * 60).toInt()
        Prayer(
            name = if (name == "Dhuhr" && isFriday) "Jumu'ah" else name,
            time = LocalTime.of(minutes / 60, minutes % 60)
        )
    }
}

/** Sunrise and sunset for one day, to the second. */
data class SunTimes(val sunrise: LocalDateTime, val sunset: LocalDateTime) {
    val daylight: Duration get() = Duration.between(sunrise, sunset)
}

/**
 * Sunrise and sunset, calculated on the phone, so the Sun & Moon card works offline.
 * Same algorithm as the prayer times: the sun's top edge on the horizon,
 * allowing for the air bending its light (0.833° below the true horizon).
 */
fun sunTimes(
    date: LocalDate,
    latitude: Double = Dhaka.LAT,
    longitude: Double = Dhaka.LON,
    utcOffsetHours: Double = 6.0
): SunTimes {
    val jDate = julianDate(date) - longitude / (15 * 24)
    fun clock(sunHours: Double): LocalDateTime {
        val clockHours = sunHours + utcOffsetHours - longitude / 15
        return date.atStartOfDay().plusSeconds((clockHours * 3600).roundToLong())
    }
    return SunTimes(
        sunrise = clock(angleTimeAt(jDate, latitude, 0.833, 6.0 / 24, beforeNoon = true)),
        sunset = clock(angleTimeAt(jDate, latitude, 0.833, 18.0 / 24, beforeNoon = false))
    )
}

/** Solar noon (in hours, "sun time") for a moment t, a fraction of the day. */
private fun midDayAt(jDate: Double, t: Double): Double =
    fix(12 - sunPosition(jDate + t).equationOfTime, 24.0)

/** When the sun is `angle` degrees below the horizon: before noon or after. */
private fun angleTimeAt(
    jDate: Double,
    latitude: Double,
    angle: Double,
    t: Double,
    beforeNoon: Boolean
): Double {
    val decl = sunPosition(jDate + t).declination
    val cosH = (-sinD(angle) - sinD(decl) * sinD(latitude)) / (cosD(decl) * cosD(latitude))
    val hours = acosD(cosH) / 15
    return midDayAt(jDate, t) + if (beforeNoon) -hours else hours
}

private class SunPosition(val declination: Double, val equationOfTime: Double)

/** The sun's declination (degrees) and equation of time (hours) for a Julian date. */
private fun sunPosition(jd: Double): SunPosition {
    val d = jd - 2451545.0
    val g = fix(357.529 + 0.98560028 * d, 360.0)      // mean anomaly
    val q = fix(280.459 + 0.98564736 * d, 360.0)      // mean longitude
    val l = fix(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g), 360.0)  // true longitude
    val e = 23.439 - 0.00000036 * d                   // tilt of the Earth's axis
    val ra = fix(atan2D(cosD(e) * sinD(l), cosD(l)) / 15, 24.0)
    return SunPosition(
        declination = asinD(sinD(e) * sinD(l)),
        equationOfTime = q / 15 - ra
    )
}

private fun julianDate(date: LocalDate): Double {
    var y = date.year
    var m = date.monthValue
    if (m <= 2) {
        y -= 1
        m += 12
    }
    val a = y / 100
    val b = 2 - a + a / 4
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + date.dayOfMonth + b - 1524.5
}

// Degree-based helpers, so the formulas read like the published algorithm
private fun sinD(deg: Double) = sin(Math.toRadians(deg))
private fun cosD(deg: Double) = cos(Math.toRadians(deg))
private fun tanD(deg: Double) = tan(Math.toRadians(deg))
private fun asinD(x: Double) = Math.toDegrees(asin(x))
private fun acosD(x: Double) = Math.toDegrees(acos(x))
private fun acotD(x: Double) = Math.toDegrees(atan(1 / x))
private fun atan2D(y: Double, x: Double) = Math.toDegrees(atan2(y, x))

/** Wraps a value into 0 until [range], e.g. 370° -> 10°, -1 h -> 23 h. */
private fun fix(value: Double, range: Double) = value - range * floor(value / range)
