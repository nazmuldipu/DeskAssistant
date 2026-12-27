package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")
private val CellShape = RoundedCornerShape(12.dp)

/** Today's prayer times in one strip, the next one highlighted in teal with a countdown. */
@Composable
fun PrayerCard(now: LocalDateTime, modifier: Modifier = Modifier) {
    // Recalculate only when the minute changes
    val upcoming = remember(now) { upcomingPrayers(now) }
    val next = upcoming.prayers[upcoming.nextIndex]

    DeskCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            upcoming.prayers.forEachIndexed { index, prayer ->
                val isNext = index == upcoming.nextIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CellShape)
                        .background(if (isNext) DeskColors.PrayerTint else Color.Transparent)
                        .padding(vertical = 4.dp)
                ) {
                    // lineHeight keeps each line as tall as its text; the theme's default is taller
                    Text(
                        prayer.name,
                        color = if (isNext) DeskColors.Prayer else DeskColors.TextDim,
                        fontSize = 12.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        prayer.time.format(hourMinute),
                        color = DeskColors.Text,
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal
                    )
                    // Countdown under the time it counts down to. Every cell gets this line
                    // (empty for the others) so all the times stay on one level.
                    Text(
                        if (isNext) timeUntil(now, next) else "",
                        color = DeskColors.Prayer,
                        fontSize = 11.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }
    }
}

/** The prayers to show (today's, or tomorrow's after Isha) and which one comes next. */
class UpcomingPrayers(val prayers: List<Prayer>, val nextIndex: Int) {
    val next: Prayer get() = prayers[nextIndex]
}

/** Also used by the night screen. */
fun upcomingPrayers(now: LocalDateTime): UpcomingPrayers {
    val today = prayerTimes(now.toLocalDate())
    val next = today.indexOfFirst { it.time.isAfter(now.toLocalTime()) }
    return if (next >= 0) {
        UpcomingPrayers(today, next)
    } else {
        // After Isha: show tomorrow, with Fajr next
        UpcomingPrayers(prayerTimes(now.toLocalDate().plusDays(1)), 0)
    }
}

/** "in 1 h 12 m" or "in 12 m" until the prayer (which may be tomorrow's Fajr). */
fun timeUntil(now: LocalDateTime, prayer: Prayer): String {
    var at = now.toLocalDate().atTime(prayer.time)
    if (!at.isAfter(now)) at = at.plusDays(1)
    // Round up, so "in 0 m" never shows while the prayer is still ahead
    val minutes = (Duration.between(now, at).seconds + 59) / 60
    return if (minutes >= 60) "in ${minutes / 60} h ${minutes % 60} m" else "in $minutes m"
}

@Preview(widthDp = 500, heightDp = 100)
@Composable
private fun PrayerCardPreview() = DeskAssistantTheme {
    Box(Modifier.background(DeskColors.Background).padding(10.dp)) {
        PrayerCard(
            now = LocalDateTime.of(2026, 12, 27, 17, 28),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
