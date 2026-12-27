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

/** How loudly the card should speak: calm most of the day, impossible to miss when it matters. */
private enum class Urgency { Calm, Soon, Now }

/**
 * The next meeting: its title, and when it starts or how long it has left.
 * - More than 10 minutes away: a normal card.
 * - 10 minutes or less: orange border, larger text.
 * - Running: filled orange.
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
    val urgency = when {
        next == null -> Urgency.Calm
        !next.start.isAfter(now) -> Urgency.Now
        Duration.between(now, next.start).toMinutes() < 10 -> Urgency.Soon
        else -> Urgency.Calm
    }

    DeskCard(
        modifier = if (hasPermission) modifier else modifier.clickable(onClick = onAllowCalendar),
        background = if (urgency == Urgency.Now) DeskColors.Orange else DeskColors.Card,
        borderColor = if (urgency == Urgency.Calm) DeskColors.Border else DeskColors.Orange,
        borderWidth = if (urgency == Urgency.Soon) 2.dp else 1.dp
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
                    val calm = urgency == Urgency.Calm
                    // Dark text on the orange fill; light text on the dark card
                    val titleColor = if (urgency == Urgency.Now) DeskColors.Background else DeskColors.Text
                    val whenColor = when (urgency) {
                        Urgency.Calm -> DeskColors.TextDim
                        Urgency.Soon -> DeskColors.Orange
                        Urgency.Now -> DeskColors.Background
                    }
                    Text(
                        next.title,
                        color = titleColor,
                        fontSize = if (calm) 15.sp else 17.sp,
                        lineHeight = if (calm) 18.sp else 20.sp,
                        fontWeight = if (calm) FontWeight.Medium else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        whenText(next, now, running = urgency == Urgency.Now),
                        color = whenColor,
                        fontSize = if (calm) 12.sp else 13.sp,
                        lineHeight = if (calm) 15.sp else 16.sp,
                        fontWeight = if (calm) FontWeight.Normal else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** "Now · until 15:00", "14:30 · in 42 m", "14:30 · in 1 h 12 m" or "Tomorrow 09:30". */
fun whenText(meeting: Meeting, now: LocalDateTime, running: Boolean): String {
    if (running) return "Now · until ${meeting.end.format(hourMinute)}"
    val start = meeting.start.format(hourMinute)
    if (meeting.start.toLocalDate() != now.toLocalDate()) return "Tomorrow $start"
    // Round up, so it never says "in 0 m" before it has started
    val minutes = (Duration.between(now, meeting.start).seconds + 59) / 60
    val until = if (minutes >= 60) "${minutes / 60} h ${minutes % 60} m" else "$minutes m"
    return "$start · in $until"
}

@Preview(widthDp = 300, heightDp = 400)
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
        NextMeetingCard(listOf(standup), now, true, {}, card)                     // calm
        NextMeetingCard(listOf(standup), now.plusMinutes(35), true, {}, card)     // soon
        NextMeetingCard(listOf(standup), now.plusMinutes(45), true, {}, card)     // now
        NextMeetingCard(emptyList(), now, false, {}, card)                        // no access
    }
}
