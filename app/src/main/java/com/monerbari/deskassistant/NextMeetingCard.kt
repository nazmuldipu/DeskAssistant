package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")

/**
 * The next meeting: its title, and when it starts or how long it has left.
 * Turns orange in the last 10 minutes before it starts, and while it's running.
 * Without calendar permission it asks for it instead.
 */
@Composable
fun NextMeetingCard(
    meetings: List<Meeting>,
    now: LocalDateTime,
    hasPermission: Boolean,
    onAllowCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val next = meetings.firstOrNull { it.end.isAfter(now) }
    DeskCard(
        modifier = if (hasPermission) modifier else modifier.clickable(onClick = onAllowCalendar)
    ) {
        // Fill the card and put the two lines in its vertical middle
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            when {
                !hasPermission -> {
                    Text("Tap to show meetings", color = DeskColors.Text, fontSize = 14.sp, lineHeight = 18.sp)
                    Text("Needs access to the phone's calendar", color = DeskColors.TextDim, fontSize = 12.sp, lineHeight = 15.sp)
                }
                next == null -> {
                    Text("No meetings", color = DeskColors.TextDim, fontSize = 14.sp, lineHeight = 18.sp)
                    Text("in the next 24 hours", color = DeskColors.TextFaint, fontSize = 12.sp, lineHeight = 15.sp)
                }
                else -> {
                    val running = !next.start.isAfter(now)
                    val minutesToStart = Duration.between(now, next.start).toMinutes()
                    val soon = running || minutesToStart <= 10
                    Text(
                        next.title,
                        color = DeskColors.Text,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        whenText(next, now, running),
                        color = if (soon) DeskColors.Orange else DeskColors.TextDim,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = if (soon) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/** "Now · until 15:00", "14:30 · in 42 m", "14:30 · in 1 h 12 m" or "Tomorrow 09:30". */
private fun whenText(meeting: Meeting, now: LocalDateTime, running: Boolean): String {
    if (running) return "Now · until ${meeting.end.format(hourMinute)}"
    val start = meeting.start.format(hourMinute)
    if (meeting.start.toLocalDate() != now.toLocalDate()) return "Tomorrow $start"
    // Round up, so it never says "in 0 m" before it has started
    val minutes = (Duration.between(now, meeting.start).seconds + 59) / 60
    val until = if (minutes >= 60) "${minutes / 60} h ${minutes % 60} m" else "$minutes m"
    return "$start · in $until"
}

@Preview(widthDp = 300, heightDp = 340)
@Composable
private fun NextMeetingCardPreview() = DeskAssistantTheme {
    val now = LocalDateTime.of(2026, 12, 27, 13, 48)
    val standup = Meeting("Standup with the client team", now.plusMinutes(42), now.plusMinutes(57))
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(10.dp)
    ) {
        val card = Modifier.size(width = 264.dp, height = 72.dp)
        NextMeetingCard(listOf(standup), now, true, {}, card)
        NextMeetingCard(listOf(standup), now.plusMinutes(35), true, {}, card)
        NextMeetingCard(emptyList(), now, false, {}, card)
    }
}
