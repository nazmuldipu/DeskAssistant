package com.monerbari.deskassistant

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")
private val ButtonShape = RoundedCornerShape(12.dp)

/**
 * Office page timer: a ring that empties as the session runs, with the time left in the middle
 * and the end time and break underneath. With no session it says so.
 */
@Composable
fun TimerCard(
    session: FocusSession?,
    modifier: Modifier = Modifier,
    previewNow: Long? = null
) {
    // Its own once-a-second clock, so only this card redraws every second
    var now by remember { mutableLongStateOf(previewNow ?: System.currentTimeMillis()) }
    LaunchedEffect(session, previewNow) {
        if (session == null || session.isPaused || previewNow != null) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay((1000 - now % 1000).milliseconds)   // wake up right as the next second starts
        }
    }

    DeskCard(modifier = modifier) {
        if (session == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No session running", color = DeskColors.TextDim, fontSize = 15.sp)
                    Text("Start one below", color = DeskColors.TextFaint, fontSize = 12.sp)
                }
            }
            return@DeskCard
        }

        val left = session.millisLeft(now)
        val done = left == 0L
        val accent = if (session.isPaused) DeskColors.TextDim else DeskColors.Pink

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // The ring takes all the height the text below doesn't need
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            ) {
                Ring(fraction = session.fractionLeft(now), color = accent)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (done) "Done" else mmss(left),
                        color = DeskColors.Text,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Light
                    )
                    if (session.isPaused) {
                        Text("paused", color = DeskColors.TextDim, fontSize = 12.sp, lineHeight = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (session.isPaused) "${session.minutes} min · paused"
                else "${session.minutes} min · until ${clockTime(session.endAt)}",
                color = accent,
                fontSize = 13.sp,
                lineHeight = 16.sp
            )
            Text(
                "then ${session.breakMinutes} min break",
                color = DeskColors.TextDim,
                fontSize = 12.sp,
                lineHeight = 15.sp
            )
        }
    }
}

/**
 * Buttons under the timer. With a session: Pause/Resume and Stop.
 * Without one: start 25 or 50, so a session can start from this page too.
 */
@Composable
fun TimerControls(
    session: FocusSession?,
    onStart: (minutes: Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val fill = Modifier
            .weight(1f)
            .fillMaxHeight()
        if (session == null) {
            ControlButton("▶  25 min", DeskColors.Pink, fill) { onStart(25) }
            ControlButton("▶  50 min", DeskColors.Pink, fill) { onStart(50) }
        } else {
            if (session.isPaused) {
                ControlButton("▶  Resume", DeskColors.Pink, fill, onResume)
            } else {
                ControlButton("❚❚  Pause", DeskColors.Text, fill, onPause)
            }
            ControlButton("■  Stop", DeskColors.TextDim, fill, onStop)
        }
    }
}

@Composable
private fun ControlButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(ButtonShape)
            .background(DeskColors.CardRaised)
            .border(1.dp, color.copy(alpha = 0.5f), ButtonShape)
            .clickable(onClick = onClick)
    ) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** A grey track with an arc for the time left, starting at the top and going clockwise. */
@Composable
private fun Ring(fraction: Float, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
        val stroke = 10.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = DeskColors.CardRaised,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke)
        )
        if (fraction > 0f) {
            drawArc(
                color = color,
                startAngle = -90f,               // 12 o'clock
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
    }
}

/** 18 min 42 s -> "18:42". */
private fun mmss(millis: Long): String {
    val seconds = (millis + 999) / 1000     // round up, so it shows 00:01 until the very end
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

private fun clockTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(hourMinute)

@Preview(widthDp = 270, heightDp = 300)
@Composable
private fun TimerCardPreview() = DeskAssistantTheme {
    val start = 1_798_380_000_000L
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(10.dp)
            .width(250.dp)
    ) {
        val session = FocusSession.start(25, now = start)
        TimerCard(
            session = session,
            previewNow = start + 6 * 60_000L + 18_000L,   // 6 min 18 s in
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )
        TimerControls(session, {}, {}, {}, {}, Modifier.fillMaxWidth())
    }
}
