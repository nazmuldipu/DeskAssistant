package com.monerbari.deskassistant

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** One meeting from the phone's calendar, in local time. */
data class Meeting(val title: String, val start: LocalDateTime, val end: LocalDateTime)

fun hasCalendarPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

/**
 * Meetings from all the phone's calendars that are still running or start within [hours],
 * earliest first. All-day events and meetings you declined are left out.
 * Runs on a background thread, because it reads from another app (the calendar provider).
 */
suspend fun upcomingMeetings(context: Context, hours: Long = 24): List<Meeting> =
    withContext(Dispatchers.IO) {
        if (!hasCalendarPermission(context)) return@withContext emptyList()
        val now = System.currentTimeMillis()
        // "Instances" lists each occurrence of repeating events separately, which is what we want.
        // Start 12 h back so a meeting that's already running is still found.
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now - 12 * 3_600_000L)
            ContentUris.appendId(it, now + hours * 3_600_000L)
        }.build()
        val columns = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS
        )
        val meetings = mutableListOf<Meeting>()
        context.contentResolver.query(
            uri, columns, null, null, "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val end = cursor.getLong(2)
                val allDay = cursor.getInt(3) == 1
                val declined = cursor.getInt(4) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
                if (end <= now || allDay || declined) continue
                meetings += Meeting(
                    title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: "(No title)",
                    start = toLocal(cursor.getLong(1)),
                    end = toLocal(end)
                )
            }
        }
        meetings
    }

private fun toLocal(epochMillis: Long): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
