package com.monerbari.deskassistant

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM")   // "Sun 27 Dec"

/** Size of the header's time; the back arrow uses it too, so the two always match. */
private val HeaderTimeSize = 24.sp

/** The two pages of the app. */
enum class Page { Home, Office }

/**
 * Office page: timer and its controls on the left, meetings in the middle,
 * calendar and notifications on the right. The middle and right cards are placeholders for now.
 */
@Composable
fun OfficePage(
    time: String,
    date: LocalDate,
    session: FocusSession?,
    onStart: (minutes: Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(DeskColors.Background)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: back button and clock, then the timer and its buttons
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Spacer(Modifier.weight(1f))
                // Date and time read as one line, "Sun 27 Dec  14:32": the time stays the
                // biggest thing, the date is small and dim, and both share a baseline.
                // Their own Row, so the pair is centred next to the arrow as one unit
                Row(modifier = Modifier.padding(end = 4.dp)) {
                    Text(
                        date.format(shortDate),
                        color = DeskColors.TextDim,
                        fontSize = 13.sp,
                        modifier = Modifier.alignByBaseline()
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        time,
                        color = DeskColors.Text,
                        fontSize = HeaderTimeSize,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            TimerCard(
                session = session,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            TimerControls(
                session = session,
                onStart = onStart,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DeskCard(
            label = "Meetings",
            labelColor = DeskColors.Orange,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Placeholder("From the phone's calendar")
        }

        // Right: calendar on top, notifications below, half each
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalendarCard(
                today = date,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            DeskCard(
                label = "Notifications",
                labelColor = DeskColors.Rain,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Placeholder("Shown silently during focus")
            }
        }
    }
}

/** "← Home": big enough to hit without looking closely. */
@Composable
private fun BackButton(onClick: () -> Unit) {
    // No background: just a large arrow. The tap area stays 48dp so it's easy to hit.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)          // the tap ripple is round
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Back to Home" }
    ) {
        // The arrow is exactly as big as the header's time text. sp -> dp, so it also grows
        // if the phone's font size setting is raised.
        val arrowSize = with(LocalDensity.current) { HeaderTimeSize.toDp() }
        Canvas(modifier = Modifier.size(arrowSize)) {
            val stroke = 2.dp.toPx()   // thin, to match the Light weight of the time
            val midY = size.height / 2
            val left = size.width * 0.12f
            val right = size.width * 0.88f
            val head = size.width * 0.36f   // how far the arrowhead reaches back
            val color = DeskColors.Text
            // Shaft
            drawLine(color, Offset(left, midY), Offset(right, midY), stroke, StrokeCap.Round)
            // Arrowhead: two lines meeting at the left tip
            drawLine(color, Offset(left, midY), Offset(left + head, midY - head), stroke, StrokeCap.Round)
            drawLine(color, Offset(left, midY), Offset(left + head, midY + head), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun Placeholder(text: String) {
    Text(text, color = DeskColors.TextFaint, fontSize = 13.sp)
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun OfficePagePreview() = DeskAssistantTheme {
    OfficePage("14:32", LocalDate.of(2026, 12, 27), session = null, {}, {}, {}, {}, onBack = {})
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun OfficePageRunningPreview() = DeskAssistantTheme {
    OfficePage("14:32", LocalDate.of(2026, 12, 27), FocusSession.start(25), {}, {}, {}, {}, onBack = {})
}
