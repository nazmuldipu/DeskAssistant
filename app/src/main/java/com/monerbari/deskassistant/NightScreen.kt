package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")

/** The night view starts at this time and ends at Fajr. */
private val NightStart = LocalTime.of(22, 0)

/** From 22:00 until today's Fajr. */
fun isNightTime(now: LocalDateTime): Boolean {
    val time = now.toLocalTime()
    val fajr = prayerTimes(now.toLocalDate()).first().time
    return !time.isBefore(NightStart) || time.isBefore(fajr)
}

/**
 * Quiet night view: only the clock, the next prayer and the next meeting,
 * in a warm muted colour on black. A tap anywhere shows the full Home page again.
 */
@Composable
fun NightScreen(
    time: String,
    now: LocalDateTime,
    meeting: Meeting?,
    onWake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val upcoming = remember(now) { upcomingPrayers(now) }
    val prayer = upcoming.next

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeskColors.NightBackground)
            // A plain tap, without the ripple a clickable would draw over the dark screen
            .pointerInput(Unit) { detectTapGestures { onWake() } },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Text(
            time,
            color = DeskColors.Night,
            fontSize = 140.sp,
            lineHeight = 140.sp,
            fontWeight = FontWeight.Thin
        )
        Text(
            "${prayer.name} ${prayer.time.format(hourMinute)} · ${timeUntil(now, prayer)}",
            color = DeskColors.Night,
            fontSize = 18.sp,
            lineHeight = 22.sp
        )
        if (meeting != null) {
            Text(
                "${meeting.title} · ${whenText(meeting, now, running = false)}",
                color = DeskColors.NightDim,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun NightScreenPreview() {
    val now = LocalDateTime.of(2026, 12, 27, 23, 42)
    NightScreen(
        time = "23:42",
        now = now,
        meeting = Meeting(
            "Standup with the client team",
            now.plusHours(10).withMinute(30),
            now.plusHours(10).withMinute(45)
        ),
        onWake = {}
    )
}
