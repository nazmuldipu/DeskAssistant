package com.monerbari.deskassistant

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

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
}
