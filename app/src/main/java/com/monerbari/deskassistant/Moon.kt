package com.monerbari.deskassistant

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class MoonPhase(
    val name: String,
    val emoji: String,
    val percentLit: Int,
    val fractionLit: Float,   // 0 = new moon, 1 = full moon
    val waxing: Boolean       // true while growing towards full
)

/**
 * Moon phase from the date alone, no network needed.
 * Counts days since a known new moon (6 Jan 2000, 18:14 UTC) and takes
 * the remainder of the 29.53-day lunar cycle. Accurate to about a day.
 */
fun moonPhase(at: LocalDateTime): MoonPhase {
    val synodicMonth = 29.530588853
    val knownNewMoon = ZonedDateTime.of(2000, 1, 6, 18, 14, 0, 0, ZoneId.of("UTC"))
    val days = Duration.between(knownNewMoon, at.atZone(ZoneId.systemDefault())).seconds / 86400.0
    val age = ((days % synodicMonth) + synodicMonth) % synodicMonth
    val fraction = (1 - cos(2 * PI * age / synodicMonth)) / 2
    val (name, emoji) = when {
        age < 1.85 -> "New moon" to "🌑"
        age < 5.54 -> "Waxing crescent" to "🌒"
        age < 9.23 -> "First quarter" to "🌓"
        age < 12.92 -> "Waxing gibbous" to "🌔"
        age < 16.61 -> "Full moon" to "🌕"
        age < 20.30 -> "Waning gibbous" to "🌖"
        age < 23.99 -> "Last quarter" to "🌗"
        age < 27.68 -> "Waning crescent" to "🌘"
        else -> "New moon" to "🌑"
    }
    return MoonPhase(
        name = name,
        emoji = emoji,
        percentLit = (fraction * 100).roundToInt(),
        fractionLit = fraction.toFloat(),
        waxing = age < synodicMonth / 2
    )
}

// Degree-based trig, since the published formulas are all in degrees
private fun sinD(deg: Double) = sin(Math.toRadians(deg))
private fun cosD(deg: Double) = cos(Math.toRadians(deg))
private fun atan2D(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
private fun asinD(x: Double) = Math.toDegrees(asin(x))
private fun rev(deg: Double) = ((deg % 360) + 360) % 360   // bring into 0..360

/**
 * How far the top edge of the moon is above the horizon as you see it, in degrees.
 * Positive means the moon is up. Uses Paul Schlyter's method ("How to compute
 * planetary positions"): the moon's orbit plus its main disturbances by the sun,
 * then corrected for viewing from the ground instead of the Earth's centre.
 * Rise and set times come out within a minute or two of published tables.
 */
fun moonAltitude(at: Instant, latitude: Double, longitude: Double): Double {
    val d = (at.epochSecond - 946_598_400L) / 86_400.0   // days since 31 Dec 1999 00:00 UTC

    // The moon's orbit right now (angles in degrees, distance in Earth radii)
    val node = rev(125.1228 - 0.0529538083 * d)          // where the orbit crosses the ecliptic
    val inclination = 5.1454
    val perigee = rev(318.0634 + 0.1643573223 * d)       // closest point of the orbit
    val distanceMean = 60.2666
    val eccentricity = 0.054900
    val meanAnomaly = rev(115.3654 + 13.0649929509 * d)  // how far round the orbit it is

    // Solve Kepler's equation for the eccentric anomaly (a few rounds is plenty)
    var eccAnomaly = meanAnomaly + Math.toDegrees(eccentricity * sinD(meanAnomaly) * (1 + eccentricity * cosD(meanAnomaly)))
    repeat(5) {
        eccAnomaly -= (eccAnomaly - Math.toDegrees(eccentricity * sinD(eccAnomaly)) - meanAnomaly) /
                (1 - eccentricity * cosD(eccAnomaly))
    }
    val xv = distanceMean * (cosD(eccAnomaly) - eccentricity)
    val yv = distanceMean * sqrt(1 - eccentricity * eccentricity) * sinD(eccAnomaly)
    val trueAnomaly = atan2D(yv, xv)
    var distance = sqrt(xv * xv + yv * yv)

    // Position along the sky (ecliptic longitude and latitude)
    val u = trueAnomaly + perigee
    val xh = distance * (cosD(node) * cosD(u) - sinD(node) * sinD(u) * cosD(inclination))
    val yh = distance * (sinD(node) * cosD(u) + cosD(node) * sinD(u) * cosD(inclination))
    val zh = distance * sinD(u) * sinD(inclination)
    var eclLongitude = atan2D(yh, xh)
    var eclLatitude = atan2D(zh, sqrt(xh * xh + yh * yh))

    // The sun pulls the moon around; these are the biggest of those effects
    val sunMeanAnomaly = rev(356.0470 + 0.9856002585 * d)
    val sunLongitude = rev(sunMeanAnomaly + 282.9404 + 4.70935e-5 * d)
    val moonLongitude = rev(node + perigee + meanAnomaly)
    val elongation = rev(moonLongitude - sunLongitude)      // D: angle between moon and sun
    val latArgument = rev(moonLongitude - node)             // F
    val mm = meanAnomaly
    val ms = sunMeanAnomaly
    val dd = elongation
    val f = latArgument
    eclLongitude += -1.274 * sinD(mm - 2 * dd) +   // evection
            0.658 * sinD(2 * dd) -                 // variation
            0.186 * sinD(ms) -                     // yearly equation
            0.059 * sinD(2 * mm - 2 * dd) -
            0.057 * sinD(mm - 2 * dd + ms) +
            0.053 * sinD(mm + 2 * dd) +
            0.046 * sinD(2 * dd - ms) +
            0.041 * sinD(mm - ms) -
            0.035 * sinD(dd) -
            0.031 * sinD(mm + ms) -
            0.015 * sinD(2 * f - 2 * dd) +
            0.011 * sinD(mm - 4 * dd)
    eclLatitude += -0.173 * sinD(f - 2 * dd) -
            0.055 * sinD(mm - f - 2 * dd) -
            0.046 * sinD(mm + f - 2 * dd) +
            0.033 * sinD(f + 2 * dd) +
            0.017 * sinD(2 * mm + f)
    distance += -0.58 * cosD(mm - 2 * dd) - 0.46 * cosD(2 * dd)

    // Convert to the sky as seen from Earth (right ascension, declination)
    val obliquity = 23.4393 - 3.563e-7 * d                // tilt of the Earth's axis
    val xg = cosD(eclLongitude) * cosD(eclLatitude)
    val yg = sinD(eclLongitude) * cosD(eclLatitude)
    val zg = sinD(eclLatitude)
    val ye = yg * cosD(obliquity) - zg * sinD(obliquity)
    val ze = yg * sinD(obliquity) + zg * cosD(obliquity)
    val rightAscension = atan2D(ye, xg)
    val declination = atan2D(ze, sqrt(xg * xg + ye * ye))

    // Height above Dhaka's horizon
    val utcHours = (at.epochSecond % 86_400) / 3600.0
    val siderealTime = rev(sunLongitude + 180 + utcHours * 15 + longitude)
    val hourAngle = siderealTime - rightAscension
    val altitude = asinD(
        sinD(latitude) * sinD(declination) + cosD(latitude) * cosD(declination) * cosD(hourAngle)
    )

    // Seen from the ground the moon sits lower than from the Earth's centre (parallax).
    // It counts as risen when its top edge clears the horizon, and the air lifts
    // everything near the horizon by about 34 arcminutes.
    val parallax = asinD(1 / distance)
    val semiDiameter = 0.2725 * parallax
    return altitude - parallax * cosD(altitude) + semiDiameter + 0.5667
}

/** One trip of the moon across the sky, in local time. */
data class MoonPass(val rise: LocalDateTime, val set: LocalDateTime) {
    /** 0 at moonrise, 1 at moonset, null while the moon is below the horizon. */
    fun progressAt(now: LocalDateTime): Float? =
        if (now.isBefore(rise) || !now.isBefore(set)) null
        else Duration.between(rise, now).seconds.toFloat() / Duration.between(rise, set).seconds
}

/**
 * The moon's current trip across the sky if it is up now, otherwise the next one.
 * Walks through time in 5-minute steps to find where the moon crosses the
 * horizon, then narrows that down to the minute.
 */
fun moonPass(now: LocalDateTime, latitude: Double, longitude: Double): MoonPass? {
    val zone = ZoneId.systemDefault()
    fun isUp(at: Instant) = moonAltitude(at, latitude, longitude) > 0
    val step = Duration.ofMinutes(5)
    val minute = Duration.ofMinutes(1)
    val maxSteps = 12 * 30   // never search more than 30 hours

    // The moment the moon goes from up to down (or down to up), searching
    // forward or backward from [start]. Backward returns the first minute of
    // the current state, i.e. the moonrise of a moon that is up now.
    fun findChange(start: Instant, forward: Boolean): Instant? {
        val wasUp = isUp(start)
        var a = start
        repeat(maxSteps) {
            val b = if (forward) a.plus(step) else a.minus(step)
            if (isUp(b) != wasUp) {
                var m = a
                while (true) {
                    val next = if (forward) m.plus(minute) else m.minus(minute)
                    if (isUp(next) != wasUp) return if (forward) next else m
                    m = next
                }
            }
            a = b
        }
        return null
    }

    val t = now.atZone(zone).toInstant()
    val (rise, set) = if (isUp(t)) {
        val rise = findChange(t, forward = false) ?: return null
        val set = findChange(t, forward = true) ?: return null
        rise to set
    } else {
        val rise = findChange(t, forward = true) ?: return null
        val set = findChange(rise, forward = true) ?: return null
        rise to set
    }
    return MoonPass(LocalDateTime.ofInstant(rise, zone), LocalDateTime.ofInstant(set, zone))
}
