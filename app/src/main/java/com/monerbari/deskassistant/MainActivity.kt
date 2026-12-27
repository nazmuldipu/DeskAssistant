package com.monerbari.deskassistant

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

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
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var lastLevel by remember { mutableFloatStateOf(-1f) }
    val formatter = remember {
        java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    }
    var time by remember {
        mutableStateOf(java.time.LocalTime.now().format(formatter))
    }
    val dateFormatter = remember {
        java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM")
    }
    var date by remember {
        mutableStateOf(java.time.LocalDate.now().format(dateFormatter))
    }
    // Current time to the minute, for cards that need a real time (sun position)
    var minute by remember {
        mutableStateOf(java.time.LocalDateTime.now().withSecond(0).withNano(0))
    }
    // Start with the last saved forecast, so the screen isn't blank while the network catches up
    val weatherCache = remember { WeatherCache(context) }
    var forecast by remember { mutableStateOf(weatherCache.load()) }
    var weatherFrom by remember { mutableStateOf(weatherCache.savedAt()) }
    val weather = forecast?.days.orEmpty()
    // Network warning: shown if there's no fresh weather 10 s after start, or a later fetch fails
    var lastFetchOk by remember { mutableStateOf(false) }
    var startupWaitOver by remember { mutableStateOf(false) }
    val showNetworkError = startupWaitOver && !lastFetchOk
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(10.seconds)
        startupWaitOver = true
    }
    LaunchedEffect(Unit) {
        while (true) {
            val now = java.time.LocalTime.now()
            time = now.format(formatter)
            date = java.time.LocalDate.now().format(dateFormatter)
            minute = java.time.LocalDateTime.now().withSecond(0).withNano(0)

            val night = now.hour !in 9..<18
            val level = if (night) 0.05f else 0.2f
            if (level != lastLevel && activity != null) {
                activity.window.attributes = activity.window.attributes.apply {
                    screenBrightness = level
                }
                lastLevel = level
            }

            kotlinx.coroutines.delay(1000.milliseconds)
        }
    }
    // Weather: every hour when it works; after a failure retry in 1, 2, 4, 8, then 15 minutes
    LaunchedEffect(Unit) {
        var retryMinutes = 1L
        while (true) {
            val waitMinutes = try {
                val json = downloadWeather()
                forecast = parseForecast(json)
                weatherCache.save(json)
                weatherFrom = java.time.LocalDateTime.now()
                lastFetchOk = true
                android.util.Log.d("Weather", "got $forecast")
                retryMinutes = 1
                60L
            } catch (e: Exception) {
                android.util.Log.e("Weather", "failed, retrying in $retryMinutes min", e)
                lastFetchOk = false
                val wait = retryMinutes
                retryMinutes = minOf(retryMinutes * 2, 15)
                wait
            }
            kotlinx.coroutines.delay(waitMinutes.minutes)
        }
    }
    // Meetings from the phone's calendar, once you've allowed access
    var calendarAllowed by remember { mutableStateOf(hasCalendarPermission(context)) }
    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> calendarAllowed = granted }
    var meetings by remember { mutableStateOf(emptyList<Meeting>()) }
    // Re-read once a minute: cheap, local, and picks up meetings added on the phone or synced
    LaunchedEffect(minute, calendarAllowed) {
        if (calendarAllowed) meetings = upcomingMeetings(context)
    }
    // Which page is showing. rememberSaveable keeps it if Android rebuilds the screen.
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    // The focus session, kept on the phone so a restart doesn't lose it
    val sessionStore = remember { SessionStore(context) }
    var session by remember { mutableStateOf(sessionStore.load()) }
    // Every change goes through here, so the screen and the saved copy always agree
    fun changeSession(new: FocusSession?) {
        session = new
        if (new == null) sessionStore.clear() else sessionStore.save(new)
    }
    // Store only the end time; the ring works out what's left from it
    val startSession = { minutes: Int ->
        changeSession(FocusSession.start(minutes))
        page = Page.Office
    }
    // The system back gesture returns to Home (and only does something on the Office page)
    BackHandler(enabled = page == Page.Office) { page = Page.Home }

    if (page == Page.Office) {
        OfficePage(
            time = time,
            date = minute.toLocalDate(),
            session = session,
            onStart = startSession,
            onPause = { changeSession(session?.pause()) },
            onResume = { changeSession(session?.resume()) },
            onStop = { changeSession(null) },
            onBack = { page = Page.Home },
            modifier = modifier
        )
        return
    }

    // Night view, 22:00 until Fajr. A tap shows the full Home page for 2 minutes.
    var awakeUntil by remember { mutableStateOf(java.time.LocalDateTime.MIN) }
    val nextMeeting = meetings.firstOrNull { it.end.isAfter(minute) }
    // A meeting within 10 minutes (or running) needs the full card, so it wakes the screen
    val meetingSoon = nextMeeting != null &&
            java.time.Duration.between(minute, nextMeeting.start).toMinutes() < 10
    val showNight = isNightTime(minute) &&
            session == null &&
            !meetingSoon &&
            !minute.isBefore(awakeUntil)
    if (showNight) {
        NightScreen(
            time = time,
            now = minute,
            meeting = nextMeeting,
            onWake = { awakeUntil = minute.plusMinutes(2) },
            modifier = modifier
        )
        return
    }

    // Whole screen: clock block on the left, cards on the right
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(DeskColors.Background)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: clock block (no card)
        Column(
            modifier = Modifier
                .width(288.dp)
                .fillMaxHeight()
                .padding(start = 12.dp, top = 8.dp)
        ) {
            // Battery and Wi-Fi, small and dim above the clock
            StatusLine(
                battery = rememberBatteryState(),
                wifi = rememberWifiConnected(),
                modifier = Modifier.padding(start = 4.dp)
            )
            Text(
                text = time,
                fontSize = 104.sp,
                lineHeight = 104.sp,
                fontWeight = FontWeight.Thin,
                maxLines = 1,
                color = DeskColors.Text
            )
            Text(
                text = date,
                fontSize = 20.sp,
                color = DeskColors.Text
            )

            // Weather right now, once the first fetch has arrived
            val current = forecast?.current
            val today = weather.firstOrNull()
            if (current != null && today != null) {
                Spacer(Modifier.height(16.dp))
                NowWeather(current = current, today = today)
            }

            if (showNetworkError) {
                Spacer(Modifier.height(12.dp))
                NetworkWarning(savedAt = weatherFrom)
            }

            // Next meeting at the bottom of the column
            Spacer(Modifier.weight(1f))
            NextMeetingCard(
                meetings = meetings,
                now = minute,
                hasPermission = calendarAllowed,
                onAllowCalendar = {
                    calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            )
        }

        // Right: Focus card on top, Sun & Moon and Forecast below
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrayerCard(now = minute, modifier = Modifier.fillMaxWidth())
            FocusButtons(
                onStart = startSession,
                onOpenOffice = { page = Page.Office }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SunMoonCard(
                    now = minute,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ForecastCard(
                    days = weather,
                    today = minute.toLocalDate(),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

/** A small orange line saying the weather couldn't be updated, and how old the shown weather is. */
@Composable
private fun NetworkWarning(savedAt: java.time.LocalDateTime?) {
    val text = when {
        savedAt == null -> "⚠ No network · no weather yet"
        savedAt.toLocalDate() == java.time.LocalDate.now() ->
            "⚠ No network · weather from ${savedAt.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))}"
        else ->
            "⚠ No network · weather from ${savedAt.format(java.time.format.DateTimeFormatter.ofPattern("EEE HH:mm"))}"
    }
    Text(text, color = DeskColors.Orange, fontSize = 13.sp)
}

@Preview(widthDp = 800, heightDp = 360, showBackground = true)
@Composable
fun DeskScreenPreview() {
    DeskAssistantTheme {
        DeskScreen()
    }
}