package com.monerbari.deskassistant

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val hourMinute = DateTimeFormatter.ofPattern("HH:mm")
private val SunAtNight = Color(0xFF5A6070)

/**
 * Sun & moon card:
 *   Dhaka
 *          - - -( sun )- - -( moon )
 *       -                          -
 *   ────●──────────────────────────●────
 *   ☀↑ 06:39        ☀ 10:41        ☀↓ 17:20
 *   ☾↑ 21:04        🌖 88%         ☾↓ 10:08
 */
@Composable
fun SunMoonCard(days: List<DayWeather>, now: LocalDateTime, modifier: Modifier = Modifier) {
    DeskCard(modifier = modifier) {
        // Pick the forecast day matching today's date, so the card is right
        // after midnight even before the next hourly fetch.
        val todayIndex = days.indexOfFirst { it.date == now.toLocalDate().toString() }
            .takeIf { it >= 0 } ?: 0
        val today = days.getOrNull(todayIndex)
        if (today == null) {
            Location()
            return@DeskCard
        }

        val sunrise = LocalDateTime.parse(today.sunrise)
        val sunset = LocalDateTime.parse(today.sunset)
        val isDay = now.isAfter(sunrise) && now.isBefore(sunset)
        // 0 = sunrise (left end), 1 = sunset (right end)
        val progress = when {
            now.isBefore(sunrise) -> 0f
            now.isAfter(sunset) -> 1f
            else -> Duration.between(sunrise, now).seconds.toFloat() /
                    Duration.between(sunrise, sunset).seconds
        }

        val moon = moonPhase(now)
        // Searching for moonrise and moonset takes a few hundred calculations,
        // so only redo it when the minute changes
        val pass = remember(now) { moonPass(now, Dhaka.LAT, Dhaka.LON) }
        val moonAt = pass?.progressAt(now)

        // Arc and location share the same space; the location is drawn on top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            SunArc(
                progress = progress,
                isDay = isDay,
                moonProgress = moonAt,
                moon = moon,
                // The card has 12dp padding, so -6dp puts the top of the arc
                // 6dp below the card's top edge.
                arcTop = (-6).dp,
                modifier = Modifier.fillMaxSize()
            )
            Location()
        }
        Spacer(Modifier.height(6.dp))

        // Sun row: sunrise, length of daylight, sunset
        val daylightMinutes = (today.daylightSeconds / 60).roundToInt()
        EventRow(
            startIcon = { SunEventIcon(rising = true) },
            startText = sunrise.format(hourMinute),
            middleIcon = { DaylightIcon() },
            middleText = "%d:%02d".format(daylightMinutes / 60, daylightMinutes % 60),
            endIcon = { SunEventIcon(rising = false) },
            endText = sunset.format(hourMinute)
        )
        Spacer(Modifier.height(6.dp))

        // Moon row: moonrise, how much of the moon is lit, moonset
        EventRow(
            startIcon = { MoonEventIcon(rising = true) },
            startText = pass?.rise?.format(hourMinute) ?: "--:--",
            middleIcon = { Text(moon.emoji, fontSize = 12.sp) },
            middleText = "${moon.percentLit}%",
            endIcon = { MoonEventIcon(rising = false) },
            endText = pass?.set?.format(hourMinute) ?: "--:--"
        )
    }
}

/**
 * One row of three items, each an icon followed by text: one at the start,
 * one centred, one at the end. The sun and moon rows both use it, so their
 * items line up under each other.
 */
@Composable
private fun EventRow(
    startIcon: @Composable () -> Unit,
    startText: String,
    middleIcon: @Composable () -> Unit,
    middleText: String,
    endIcon: @Composable () -> Unit,
    endText: String
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        startIcon()
        Spacer(Modifier.width(4.dp))
        Text(startText, color = DeskColors.Text, fontSize = 12.sp)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            middleIcon()
            Spacer(Modifier.width(4.dp))
            Text(middleText, color = DeskColors.Text, fontSize = 12.sp)
        }
        endIcon()
        Spacer(Modifier.width(4.dp))
        Text(endText, color = DeskColors.Text, fontSize = 12.sp)
    }
}

/**
 * Small line icon: half a sun on the horizon with rays, and an arrow
 * above it pointing up (sunrise) or down (sunset).
 */
@Composable
private fun SunEventIcon(rising: Boolean, color: Color = DeskColors.Amber) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 1.4.dp.toPx()
        val centerX = size.width / 2
        val horizonY = size.height * 0.86f
        val radius = size.width * 0.24f

        // Horizon
        drawLine(color, Offset(0f, horizonY), Offset(size.width, horizonY), stroke, StrokeCap.Round)
        // Half sun sitting on it
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(centerX - radius, horizonY - radius),
            size = Size(2 * radius, 2 * radius),
            style = Stroke(width = stroke)
        )
        // Four short rays around it (angles in degrees, 270 = straight up)
        val inner = radius + 1.5.dp.toPx()
        val outer = radius + 3.5.dp.toPx()
        for (degrees in listOf(200.0, 240.0, 300.0, 340.0)) {
            val a = Math.toRadians(degrees)
            drawLine(
                color,
                Offset(centerX + inner * cos(a).toFloat(), horizonY + inner * sin(a).toFloat()),
                Offset(centerX + outer * cos(a).toFloat(), horizonY + outer * sin(a).toFloat()),
                stroke,
                StrokeCap.Round
            )
        }
        // Arrow: shaft, then a chevron at the top (rising) or bottom (setting)
        val top = size.height * 0.04f
        val bottom = horizonY - radius - 2.dp.toPx()
        drawLine(color, Offset(centerX, top), Offset(centerX, bottom), stroke, StrokeCap.Round)
        val tipY = if (rising) top else bottom
        val arm = 2.5.dp.toPx()
        val armY = if (rising) tipY + arm else tipY - arm
        drawLine(color, Offset(centerX, tipY), Offset(centerX - arm, armY), stroke, StrokeCap.Round)
        drawLine(color, Offset(centerX, tipY), Offset(centerX + arm, armY), stroke, StrokeCap.Round)
    }
}

/** Small line icon for "hours of daylight": a full sun with eight rays. */
@Composable
private fun DaylightIcon(color: Color = DeskColors.Amber) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 1.4.dp.toPx()
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.width * 0.2f
        drawCircle(color, radius, center, style = Stroke(width = stroke))
        val inner = radius + 2.dp.toPx()
        val outer = radius + 4.dp.toPx()
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            drawLine(
                color,
                Offset(center.x + inner * cos(a).toFloat(), center.y + inner * sin(a).toFloat()),
                Offset(center.x + outer * cos(a).toFloat(), center.y + outer * sin(a).toFloat()),
                stroke,
                StrokeCap.Round
            )
        }
    }
}

/**
 * Small line icon: a crescent moon sitting on the horizon, with an arrow
 * beside it pointing up (moonrise) or down (moonset).
 */
@Composable
private fun MoonEventIcon(rising: Boolean, color: Color = DeskColors.TextDim) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 1.4.dp.toPx()
        val horizonY = size.height * 0.86f

        // Horizon
        drawLine(color, Offset(0f, horizonY), Offset(size.width, horizonY), stroke, StrokeCap.Round)

        // Crescent: a disc with a slightly shifted disc cut out of it
        val radius = size.width * 0.24f
        val center = Offset(size.width * 0.36f, horizonY - radius - 1.5.dp.toPx())
        val crescent = Path().apply {
            op(
                Path().apply { addOval(Rect(center, radius)) },
                Path().apply { addOval(Rect(center + Offset(radius * 0.55f, -radius * 0.3f), radius * 0.85f)) },
                PathOperation.Difference
            )
        }
        drawPath(crescent, color)

        // Arrow to the right of the moon
        val x = size.width * 0.82f
        val top = size.height * 0.12f
        val bottom = horizonY - 2.dp.toPx()
        drawLine(color, Offset(x, top), Offset(x, bottom), stroke, StrokeCap.Round)
        val tipY = if (rising) top else bottom
        val arm = 2.2.dp.toPx()
        val armY = if (rising) tipY + arm else tipY - arm
        drawLine(color, Offset(x, tipY), Offset(x - arm, armY), stroke, StrokeCap.Round)
        drawLine(color, Offset(x, tipY), Offset(x + arm, armY), stroke, StrokeCap.Round)
    }
}

@Composable
private fun Location() {
    Text("Dhaka", color = DeskColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
}

/**
 * Horizon line, a thin dashed arc, dots where the sun and moon rise and set,
 * the sun with a soft glow, and the moon showing its phase.
 * Both bodies use the same arc: the left end is when each one rises and the
 * right end when it sets. The moon is only drawn while it is above the horizon.
 * [arcTop] is where the top of the arc sits, measured from the top of this
 * canvas. A negative value draws above the canvas, into the card's padding.
 */
@Composable
private fun SunArc(
    progress: Float,
    isDay: Boolean,
    moonProgress: Float?,
    moon: MoonPhase,
    arcTop: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val bodyRadius = 6.dp.toPx()
        val glowRadius = 13.dp.toPx()
        val baseY = size.height - 3.dp.toPx()
        val left = glowRadius
        val radiusX = (size.width - 2 * glowRadius) / 2
        val radiusY = baseY - arcTop.toPx()
        val centerX = left + radiusX

        // 0 = left end of the arc, 1 = right end
        fun pointOnArc(p: Float): Offset {
            val angle = PI * (1 - p)   // PI = left end, 0 = right end
            return Offset(
                x = centerX + radiusX * cos(angle).toFloat(),
                y = baseY - radiusY * sin(angle).toFloat()
            )
        }

        // Horizon
        drawLine(
            color = DeskColors.Border,
            start = Offset(0f, baseY),
            end = Offset(size.width, baseY),
            strokeWidth = 1.dp.toPx()
        )
        // Path across the sky: thin and dashed, like a dotted trail
        drawArc(
            color = DeskColors.TextDim.copy(alpha = 0.6f),
            startAngle = 180f,          // 180° = left, angles go clockwise
            sweepAngle = 180f,          // over the top to the right
            useCenter = false,
            topLeft = Offset(left, baseY - radiusY),
            size = Size(2 * radiusX, 2 * radiusY),
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            )
        )
        // Rising and setting points on the horizon
        val pointRadius = 3.dp.toPx()
        drawCircle(DeskColors.TextDim, pointRadius, Offset(left, baseY))
        drawCircle(DeskColors.TextDim, pointRadius, Offset(left + 2 * radiusX, baseY))

        // The moon, if it is up
        if (moonProgress != null) {
            drawMoon(pointOnArc(moonProgress), bodyRadius, moon.fractionLit, moon.waxing)
        }

        // The sun, drawn last so it stays on top where they meet
        val sun = pointOnArc(progress)
        if (isDay) {
            drawCircle(DeskColors.Amber.copy(alpha = 0.18f), glowRadius, sun)
            drawCircle(DeskColors.Amber.copy(alpha = 0.35f), bodyRadius * 1.5f, sun)
            drawCircle(DeskColors.Amber, bodyRadius, sun)
        } else {
            drawCircle(SunAtNight, bodyRadius, sun)
        }
    }
}

private val MoonLight = Color(0xFFE8E6DC)
private val MoonShadow = Color(0xFF3A3A44)

/**
 * A small moon showing its phase: the dark disc, then the lit part on top.
 * The lit part is bounded by the edge of the disc on one side and by the
 * terminator (the line between day and night on the moon) on the other.
 * The terminator is half an ellipse whose width shrinks to zero at half moon.
 * Waxing moons are lit on the right, waning on the left (as seen from the north).
 */
private fun DrawScope.drawMoon(center: Offset, radius: Float, fractionLit: Float, waxing: Boolean) {
    drawCircle(MoonLight.copy(alpha = 0.12f), radius * 2f, center)   // faint halo
    drawCircle(MoonShadow, radius, center)                           // dark side

    val disc = Rect(center, radius)
    val terminatorWidth = radius * abs(2 * fractionLit - 1)
    val terminator = Rect(
        left = center.x - terminatorWidth,
        top = center.y - radius,
        right = center.x + terminatorWidth,
        bottom = center.y + radius
    )
    val gibbous = fractionLit > 0.5f
    val lit = Path().apply {
        moveTo(center.x, center.y - radius)
        // Lit edge, top to bottom: right side when waxing, left side when waning
        arcTo(disc, -90f, if (waxing) 180f else -180f, false)
        // Terminator, bottom back to top: it bulges into the dark half when gibbous
        arcTo(terminator, 90f, if (waxing == gibbous) 180f else -180f, false)
        close()
    }
    drawPath(lit, MoonLight)
}

@Preview(widthDp = 248, heightDp = 190)
@Composable
fun SunMoonCardPreview() {
    SunMoonCard(
        days = listOf(
            DayWeather("2026-12-27", 26.0, 15.9, 3, 0, "2026-12-27T06:39", "2026-12-27T17:20", 38460.0, 5.1),
            DayWeather("2026-12-28", 25.3, 16.9, 3, 0, "2026-12-28T06:39", "2026-12-28T17:21", 38520.0, 5.0),
        ),
        now = LocalDateTime.of(2026, 12, 28, 8, 30),
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(8.dp)
            .size(width = 232.dp, height = 174.dp)
    )
}
