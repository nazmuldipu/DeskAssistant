package com.monerbari.deskassistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs

/** Expected times come from the Aladhan API (method 1 = Karachi, school 1 = Hanafi) for Dhaka. */
class PrayerTest {

    private fun timesOn(date: String) =
        prayerTimes(LocalDate.parse(date)).joinToString { "${it.name} ${it.time}" }

    @Test
    fun winter() {
        assertEquals(
            "Fajr 05:18, Dhuhr 11:59, Asr 15:44, Maghrib 17:20, Isha 18:40",
            timesOn("2026-12-27")
        )
    }

    @Test
    fun summer() {
        assertEquals(
            "Fajr 03:44, Dhuhr 12:00, Asr 16:41, Maghrib 18:48, Isha 20:16",
            timesOn("2026-06-21")
        )
    }

    @Test
    fun fridayDhuhrIsJumuah() {
        // 1 January 2027 is a Friday
        val names = prayerTimes(LocalDate.parse("2027-01-01")).map { it.name }
        assertEquals(listOf("Fajr", "Jumu'ah", "Asr", "Maghrib", "Isha"), names)
    }

    /** Open-Meteo gave sunrise 06:39, sunset 17:20 and 38460 s of daylight for this day. */
    @Test
    fun sunMatchesOpenMeteo() {
        val sun = sunTimes(LocalDate.parse("2026-12-27"))
        assertWithinAMinute(LocalDateTime.parse("2026-12-27T06:39:30"), sun.sunrise)
        assertWithinAMinute(LocalDateTime.parse("2026-12-27T17:20:30"), sun.sunset)
        assertEquals(38460.0, sun.daylight.seconds.toDouble(), 90.0)
    }

    private fun assertWithinAMinute(expected: LocalDateTime, actual: LocalDateTime) {
        val off = abs(Duration.between(expected, actual).seconds)
        assertTrue("$actual is $off s from $expected", off <= 60)
    }
}
