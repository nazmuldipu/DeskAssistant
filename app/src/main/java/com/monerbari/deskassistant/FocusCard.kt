package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
private val ButtonShape = RoundedCornerShape(12.dp)
private val PinkTint = Color(0xFF3A1F2E)

/**
 * Top-right card: the day's prayer times (next one highlighted) and the focus buttons.
 * The buttons don't do anything yet; the caller passes what should happen.
 */
@Composable
fun FocusCard(
    now: LocalDateTime,
    onStart: (minutes: Int) -> Unit,
    onOpenOffice: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Recalculate only when the minute changes
    val upcoming = remember(now) { upcomingPrayers(now) }

    val next = upcoming.prayers[upcoming.nextIndex]

    DeskCard(modifier = modifier) {
        PrayerRow(
            prayers = upcoming.prayers,
            nextIndex = upcoming.nextIndex,
            countdown = timeUntil(now, next)
        )
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FocusButton("▶  25 min", DeskColors.Pink, Modifier.weight(1f)) { onStart(25) }
            FocusButton("▶  50 min", DeskColors.Pink, Modifier.weight(1f)) { onStart(50) }
            FocusButton("Office  →", DeskColors.TextDim, Modifier.weight(1f), onOpenOffice)
        }
    }
}

/** The prayers to show (today's, or tomorrow's after Isha) and which one comes next. */
private class UpcomingPrayers(val prayers: List<Prayer>, val nextIndex: Int)

private fun upcomingPrayers(now: LocalDateTime): UpcomingPrayers {
    val today = prayerTimes(now.toLocalDate())
    val next = today.indexOfFirst { it.time.isAfter(now.toLocalTime()) }
    return if (next >= 0) {
        UpcomingPrayers(today, next)
    } else {
        // After Isha: show tomorrow, with Fajr next
        UpcomingPrayers(prayerTimes(now.toLocalDate().plusDays(1)), 0)
    }
}

@Composable
private fun PrayerRow(prayers: List<Prayer>, nextIndex: Int, countdown: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        prayers.forEachIndexed { index, prayer ->
            val isNext = index == nextIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(ButtonShape)
                    .background(if (isNext) PinkTint else Color.Transparent)
                    .padding(vertical = 4.dp)
            ) {
                // lineHeight keeps each line as tall as its text; the theme's default is taller
                Text(
                    prayer.name,
                    color = if (isNext) DeskColors.Pink else DeskColors.TextDim,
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
                // Countdown sits right under the time it counts down to.
                // Every cell gets this line (empty for the others) so all times stay aligned.
                Text(
                    if (isNext) countdown else "",
                    color = DeskColors.Pink,
                    fontSize = 11.sp,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

/** "in 1 h 12 m" or "in 12 m" until the prayer (which may be tomorrow's Fajr). */
private fun timeUntil(now: LocalDateTime, prayer: Prayer): String {
    var at = now.toLocalDate().atTime(prayer.time)
    if (!at.isAfter(now)) at = at.plusDays(1)
    // Round up, so "in 0 m" never shows while the prayer is still ahead
    val minutes = (Duration.between(now, at).seconds + 59) / 60
    return if (minutes >= 60) "in ${minutes / 60} h ${minutes % 60} m" else "in $minutes m"
}

@Composable
private fun FocusButton(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(ButtonShape)
            .background(DeskColors.CardRaised)
            .border(1.dp, accent.copy(alpha = 0.5f), ButtonShape)
            .clickable(onClick = onClick)
    ) {
        Text(text, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Preview(widthDp = 500, heightDp = 170)
@Composable
private fun FocusCardPreview() = DeskAssistantTheme {
    Box(Modifier.background(DeskColors.Background).padding(10.dp)) {
        FocusCard(
            now = LocalDateTime.of(2026, 12, 27, 17, 28),
            onStart = {},
            onOpenOffice = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        )
    }
}
