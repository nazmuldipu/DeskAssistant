package com.monerbari.deskassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import kotlin.time.Duration.Companion.milliseconds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.attributes = window.attributes.apply {
            screenBrightness = 0.2f
        }
        setContent {
            DeskAssistantTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DeskScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}


@Composable
fun DeskScreen(modifier: Modifier = Modifier) {
    val activity = LocalContext.current as android.app.Activity
    var lastLevel by remember { mutableFloatStateOf(-1f) }
    val formatter = remember {
        java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    }
    var time by remember {
        mutableStateOf(java.time.LocalTime.now().format(formatter))
    }
    val dateFormatter = remember {
        java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM")
    }
    var date by remember {
        mutableStateOf(java.time.LocalDate.now().format(dateFormatter))
    }
    var weather by remember { mutableStateOf<List<DayWeather>>(emptyList()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = java.time.LocalTime.now()
            time = now.format(formatter)
            date = java.time.LocalDate.now().format(dateFormatter)

            val night = now.hour !in 9..<18
            val level = if (night) 0.05f else 0.2f
            if (level != lastLevel) {
                activity.window.attributes = activity.window.attributes.apply {
                    screenBrightness = level
                }
                lastLevel = level
            }

            kotlinx.coroutines.delay(1000.milliseconds)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            try {
                weather = fetchWeather()
                android.util.Log.d("Weather", "got ${weather.size} days: $weather")
            } catch (e: Exception) {
                android.util.Log.e("Weather", "failed", e)
            }
            kotlinx.coroutines.delay((60 * 60 * 1000L).milliseconds)
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                fontSize = 64.sp,
                lineHeight = 68.sp,
                color = Color(0xFFE0E0E0)
            )
            Text(
                text = date,
                fontSize = 20.sp,
                color = Color(0xFF9E9E9E)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                weather.forEach { day ->
                    val dayName = java.time.LocalDate.parse(day.date)
                        .format(java.time.format.DateTimeFormatter.ofPattern("EEE"))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dayName, color = Color(0xFF9E9E9E), fontSize = 14.sp)
                        Text(weatherIcon(day.code), fontSize = 20.sp)
                        Text(
                            "${day.max.toInt()}° / ${day.min.toInt()}°",
                            color = Color(0xFFE0E0E0),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

    }
}

@Preview(showBackground = true)
@Composable
fun DeskScreenPreview() {
    DeskAssistantTheme {
        DeskScreen()
    }
}