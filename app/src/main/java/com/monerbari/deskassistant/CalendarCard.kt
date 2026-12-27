package com.monerbari.deskassistant

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy")

/** Weeks start on Sunday, the first work day. Friday and Saturday are the weekend. */
private val weekdayLetters = listOf("S", "M", "T", "W", "T", "F", "S")
private fun isWeekend(day: LocalDate) =
    day.dayOfWeek == DayOfWeek.FRIDAY || day.dayOfWeek == DayOfWeek.SATURDAY

/**
 * Month view: today filled in, the weekend in red, days from other months faded.
 * ‹ and › flip through months; tapping the title, or 30 s without a tap, returns to this month.
 */
@Composable
fun CalendarCard(today: LocalDate, modifier: Modifier = Modifier) {
    val thisMonth = YearMonth.from(today)
    // The month on show. Keyed on thisMonth, so it resets when a new month begins.
    var shown by remember(thisMonth) { mutableStateOf(thisMonth) }
    // Recalculate only when the month on show changes
    val weeks = remember(shown) { monthWeeks(shown) }

    // Browsing another month is temporary: drift back after 30 s, so the desk screen
    // never stays on the wrong month
    LaunchedEffect(shown) {
        if (shown != thisMonth) {
            delay(30.seconds)
            shown = thisMonth
        }
    }

    // Swipe left for the next month, right for the previous one.
    // Keyed on thisMonth because `shown` is a new state object each month.
    val swipe = Modifier.pointerInput(thisMonth) {
        val threshold = 40.dp.toPx()      // a deliberate swipe, not a wobbly tap
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onHorizontalDrag = { _, dx -> dragged += dx },
            onDragEnd = {
                when {
                    dragged < -threshold -> shown = shown.plusMonths(1)
                    dragged > threshold -> shown = shown.minusMonths(1)
                }
            }
        )
    }

    DeskCard(modifier = modifier.then(swipe)) {
        // Header: month title on the left, ‹ › on the right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val away = shown != thisMonth
            Text(
                shown.format(monthTitle).uppercase(),
                // Dimmer while showing another month, as a hint that it isn't "now"
                color = if (away) DeskColors.Purple.copy(alpha = 0.6f) else DeskColors.Purple,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = away) { shown = thisMonth }
            )
            MonthArrow(pointsLeft = true) { shown = shown.minusMonths(1) }
            MonthArrow(pointsLeft = false) { shown = shown.plusMonths(1) }
        }
        Spacer(Modifier.height(4.dp))
        // Weekday letters
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLetters.forEachIndexed { index, letter ->
                Text(
                    letter,
                    color = if (index >= 5) DeskColors.Weekend.copy(alpha = 0.7f) else DeskColors.TextDim,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // The weeks share the remaining height equally
        Column(modifier = Modifier.weight(1f)) {
            weeks.forEach { week ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    week.forEach { day ->
                        DayCell(
                            day = day,
                            isToday = day == today,
                            inMonth = YearMonth.from(day) == shown,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

/** A chevron button. The tap area (36 x 28) is bigger than the drawn chevron. */
@Composable
private fun MonthArrow(pointsLeft: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 36.dp, height = 28.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (pointsLeft) "Previous month" else "Next month" }
    ) {
        Canvas(modifier = Modifier.size(12.dp)) {
            val stroke = 2.dp.toPx()
            val tipX = if (pointsLeft) size.width * 0.25f else size.width * 0.75f
            val backX = if (pointsLeft) size.width * 0.7f else size.width * 0.3f
            val color = DeskColors.TextDim
            drawLine(color, Offset(backX, 0f), Offset(tipX, size.height / 2), stroke, StrokeCap.Round)
            drawLine(color, Offset(tipX, size.height / 2), Offset(backX, size.height), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, isToday: Boolean, inMonth: Boolean, modifier: Modifier) {
    val color: Color = when {
        isToday -> DeskColors.Background
        !inMonth -> DeskColors.TextFaint
        isWeekend(day) -> DeskColors.Weekend
        else -> DeskColors.Text
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        // Today: a filled circle, as big as the row allows
        if (isToday) {
            Box(
                modifier = Modifier
                    .padding(1.dp)
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(DeskColors.Purple)
            )
        }
        Text(
            day.dayOfMonth.toString(),
            color = color,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/**
 * The weeks to show for [month], each a list of 7 days from Sunday to Saturday.
 * Starts on the Sunday on or before the 1st and stops after the week holding the last day,
 * so a month takes 4 to 6 rows.
 */
private fun monthWeeks(month: YearMonth): List<List<LocalDate>> {
    val first = month.atDay(1)
    val last = month.atEndOfMonth()
    var start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val weeks = mutableListOf<List<LocalDate>>()
    while (!start.isAfter(last)) {
        weeks += List(7) { start.plusDays(it.toLong()) }
        start = start.plusWeeks(1)
    }
    return weeks
}

@Preview(widthDp = 270, heightDp = 182)
@Composable
private fun CalendarCardPreview() = DeskAssistantTheme {
    Box(Modifier.background(DeskColors.Background).padding(10.dp)) {
        CalendarCard(
            today = LocalDate.of(2026, 12, 27),
            modifier = Modifier
                .width(250.dp)
                .height(162.dp)
        )
    }
}
