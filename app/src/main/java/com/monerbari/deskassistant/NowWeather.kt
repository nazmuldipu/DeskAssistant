package com.monerbari.deskassistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monerbari.deskassistant.ui.theme.DeskColors
import kotlin.math.roundToInt

/**
 * The weather line under the clock:
 *   ☁️ 21°  Overcast · Dhaka
 *           ↑26° ↓16° · Feels like 23°
 */
@Composable
fun NowWeather(current: CurrentWeather, today: DayWeather, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(weatherIcon(current.code), fontSize = 28.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = "${current.temp.roundToInt()}°",
            color = DeskColors.Text,
            fontSize = 34.sp,
            fontWeight = FontWeight.Light
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = "${weatherDescription(current.code)} · Dhaka",
                color = DeskColors.Text,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "↑${today.max.roundToInt()}° ↓${today.min.roundToInt()}° · " +
                        "Feels like ${current.feelsLike.roundToInt()}°",
                color = DeskColors.TextDim,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Preview(widthDp = 288, heightDp = 70)
@Composable
fun NowWeatherPreview() {
    NowWeather(
        current = CurrentWeather(temp = 20.7, feelsLike = 23.3, code = 51),
        today = DayWeather("2026-12-27", 26.0, 15.9, 3, 0, "2026-12-27T06:39", "2026-12-27T17:20", 38460.0, 5.1),
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(12.dp)
    )
}
