package com.monerbari.deskassistant

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.monerbari.deskassistant.ui.theme.DeskAssistantTheme
import com.monerbari.deskassistant.ui.theme.DeskColors

/** Battery level (0..100) and whether it's on the charger. */
data class BatteryState(val percent: Int, val charging: Boolean)

/**
 * The phone's battery, kept up to date. Android sends a broadcast whenever the
 * level or charger changes; we listen while this composable is on screen.
 */
@Composable
fun rememberBatteryState(): BatteryState? {
    val context = LocalContext.current
    var state by remember { mutableStateOf<BatteryState?>(null) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                state = intent.toBatteryState()
            }
        }
        // ACTION_BATTERY_CHANGED is "sticky": registering hands back the latest value at once
        val latest = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.getOrNull()
        latest?.let { state = it.toBatteryState() }
        // Stop listening when the screen goes away
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return state
}

private fun Intent.toBatteryState(): BatteryState? {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(percent = level * 100 / scale, charging = charging)
}

/** Whether the phone is on Wi-Fi right now, kept up to date. */
@Composable
fun rememberWifiConnected(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                connected = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }

            override fun onLost(network: Network) {
                connected = false
            }
        }
        // The Handler makes the callbacks arrive on the main thread, where the UI lives
        runCatching {
            manager?.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
        }
        onDispose { runCatching { manager?.unregisterNetworkCallback(callback) } }
    }
    return connected
}

/**
 * "● 82% ⚡  ·  Wi-Fi", as in the design: one short, dim line above the clock.
 * The dot carries the battery state: green on the charger, orange when low, grey otherwise.
 */
@Composable
fun StatusLine(battery: BatteryState?, wifi: Boolean, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        if (battery != null) {
            val low = battery.percent < 20 && !battery.charging
            val accent = when {
                battery.charging -> DeskColors.Charging
                low -> DeskColors.Orange
                else -> DeskColors.TextDim
            }
            Canvas(modifier = Modifier.size(7.dp)) { drawCircle(accent) }
            Spacer(Modifier.width(6.dp))
            Text(
                "${battery.percent}%",
                color = if (low) DeskColors.Orange else DeskColors.TextDim,
                fontSize = 12.sp,
                lineHeight = 14.sp
            )
            if (battery.charging) {
                Spacer(Modifier.width(4.dp))
                BoltIcon(color = DeskColors.Charging)
            }
            Text("  ·  ", color = DeskColors.TextFaint, fontSize = 12.sp, lineHeight = 14.sp)
        }
        Text(
            if (wifi) "Wi-Fi" else "No Wi-Fi",
            color = if (wifi) DeskColors.TextDim else DeskColors.TextFaint,
            fontSize = 12.sp,
            lineHeight = 14.sp
        )
    }
}

/** A small lightning bolt, drawn so it isn't a coloured emoji. */
@Composable
private fun BoltIcon(color: Color) {
    Canvas(modifier = Modifier.size(width = 8.dp, height = 12.dp)) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.65f, 0f)
            lineTo(0f, h * 0.58f)
            lineTo(w * 0.45f, h * 0.58f)
            lineTo(w * 0.35f, h)
            lineTo(w, h * 0.42f)
            lineTo(w * 0.55f, h * 0.42f)
            close()
        }
        drawPath(bolt, color)
    }
}

@Preview(widthDp = 300, heightDp = 90)
@Composable
private fun StatusLinePreview() = DeskAssistantTheme {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .background(DeskColors.Background)
            .padding(12.dp)
    ) {
        StatusLine(BatteryState(82, charging = true), wifi = true)
        StatusLine(BatteryState(64, charging = false), wifi = true)
        StatusLine(BatteryState(14, charging = false), wifi = false)
    }
}
