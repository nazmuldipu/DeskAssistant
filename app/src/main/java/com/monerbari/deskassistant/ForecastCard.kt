package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskColors
import java.time.LocalDate
import kotlin.math.roundToInt
import java.time.format.DateTimeFormatter

private val dayFormatter = DateTimeFormatter.ofPattern("EEE")

/** The FORECAST card: up to 4 days, each with day name, icon, high and low. */
@Composable
fun ForecastCard(days: List<DayWeather>, modifier: Modifier = Modifier) {
    DeskCard(
        label = "Forecast",
        labelColor = DeskColors.TextDim,
        trailing = "Dhaka",
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.take(4).forEachIndexed { index, day ->
                ForecastDay(
                    name = if (index == 0) "Today" else LocalDate.parse(day.date).format(dayFormatter),
                    day = day,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ForecastDay(name: String, day: DayWeather, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(name, color = DeskColors.TextDim, fontSize = 12.sp)
        Text(weatherIcon(day.code), fontSize = 20.sp)
        Row {
            Text(
                text = "${day.max.roundToInt()}°",
                color = DeskColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline()
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "${day.min.roundToInt()}°",
                color = DeskColors.TextDim,
                fontSize = 11.sp,
                modifier = Modifier.alignByBaseline()
            )
        }
        Text("💧${day.rainChance}%", color = DeskColors.Rain, fontSize = 11.sp)
    }
}

@Preview(widthDp = 240, heightDp = 170)
@Composable
fun ForecastCardPreview() {
    val sample = listOf(
        DayWeather("2026-12-27", 26.4, 15.1, 2, 10, "2026-12-27T06:39", "2026-12-27T17:20", 38460.0, 5.1),
        DayWeather("2026-12-28", 25.2, 14.3, 3, 20, "2026-12-28T06:39", "2026-12-28T17:21", 38520.0, 4.8),
        DayWeather("2026-12-29", 24.8, 14.9, 61, 67, "2026-12-29T06:39", "2026-12-29T17:21", 38520.0, 3.2),
        DayWeather("2026-12-30", 25.9, 13.6, 0, 0, "2026-12-30T06:40", "2026-12-30T17:22", 38520.0, 5.4),
    )
    ForecastCard(
        days = sample,
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(8.dp)
            .size(width = 224.dp, height = 154.dp)
    )
}
