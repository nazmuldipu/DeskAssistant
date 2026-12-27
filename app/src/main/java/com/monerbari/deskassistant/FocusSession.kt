package com.monerbari.deskassistant

import android.content.Context
import androidx.core.content.edit

/**
 * A focus session. Only moments are stored (epoch milliseconds), never a counting number:
 * the time left is worked out from [endAt], so it never drifts and survives
 * the screen being rebuilt or the app being restarted.
 *
 * While paused, the clock is frozen: [pausedLeft] holds the time that was left,
 * and resuming sets a new [endAt] that much later than the moment of resuming.
 */
data class FocusSession(
    val minutes: Int,
    val endAt: Long,
    val pausedLeft: Long? = null
) {
    val isPaused: Boolean get() = pausedLeft != null

    /** Milliseconds left at [now], never below zero. */
    fun millisLeft(now: Long): Long = pausedLeft ?: (endAt - now).coerceAtLeast(0)

    /** 1.0 at the start, 0.0 at the end. */
    fun fractionLeft(now: Long): Float = millisLeft(now).toFloat() / (minutes * 60_000L)

    /** Break length after this session: 5 minutes after a 25, 10 after a 50. */
    val breakMinutes: Int get() = if (minutes >= 50) 10 else 5

    fun pause(now: Long = System.currentTimeMillis()): FocusSession =
        if (isPaused) this else copy(pausedLeft = millisLeft(now))

    fun resume(now: Long = System.currentTimeMillis()): FocusSession =
        if (pausedLeft == null) this else copy(endAt = now + pausedLeft, pausedLeft = null)

    companion object {
        fun start(minutes: Int, now: Long = System.currentTimeMillis()) =
            FocusSession(minutes, endAt = now + minutes * 60_000L)
    }
}

/** Keeps the running session on the phone, so a restart doesn't lose it. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun load(): FocusSession? {
        val endAt = prefs.getLong(KEY_END, 0L)
        if (endAt == 0L) return null
        val pausedLeft = prefs.getLong(KEY_PAUSED_LEFT, -1L)
        return FocusSession(
            minutes = prefs.getInt(KEY_MINUTES, 25),
            endAt = endAt,
            pausedLeft = pausedLeft.takeIf { it >= 0 }
        )
    }

    fun save(session: FocusSession) = prefs.edit {
        putInt(KEY_MINUTES, session.minutes)
        putLong(KEY_END, session.endAt)
        // -1 means "not paused"; SharedPreferences can't store null
        putLong(KEY_PAUSED_LEFT, session.pausedLeft ?: -1L)
    }

    fun clear() = prefs.edit { clear() }

    private companion object {
        const val KEY_MINUTES = "minutes"
        const val KEY_END = "endAt"
        const val KEY_PAUSED_LEFT = "pausedLeft"
    }
}
