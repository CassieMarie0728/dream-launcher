package com.example.core.telemetry

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val eventId: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String? = null,
    val calendarColor: Int? = null
)

object CalendarAgendaReader {

    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun readUpcomingEvents(
        context: Context,
        daysAhead: Int = 7,
        limit: Int = 4
    ): List<CalendarEventItem> {
        if (!hasCalendarPermission(context)) return emptyList()
        val now = System.currentTimeMillis()
        val endWindow = now + daysAhead.toLong() * 24L * 60L * 60L * 1000L

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, endWindow)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR
        )

        val results = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)

                while (cursor.moveToNext() && results.size < limit) {
                    val eventId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val title = (if (titleIdx >= 0) cursor.getString(titleIdx) else null)
                        ?.trim()
                        .orEmpty()
                        .ifBlank { "(Untitled Event)" }
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                    val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                    val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                    val loc = if (locIdx >= 0) cursor.getString(locIdx)?.trim()?.takeIf { it.isNotBlank() } else null
                    val color = if (colorIdx >= 0 && !cursor.isNull(colorIdx)) cursor.getInt(colorIdx) else null

                    results.add(
                        CalendarEventItem(
                            eventId = eventId,
                            title = title,
                            startMillis = begin,
                            endMillis = end,
                            allDay = allDay,
                            location = loc,
                            calendarColor = color
                        )
                    )
                }
            }
        }
        return results
    }

    fun formatEventWhen(
        event: CalendarEventItem,
        nowMillis: Long = System.currentTimeMillis(),
        use12Hour: Boolean = true
    ): String {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val eventCal = Calendar.getInstance().apply { timeInMillis = event.startMillis }

        val sameYear = nowCal.get(Calendar.YEAR) == eventCal.get(Calendar.YEAR)
        val dayDiff = if (sameYear) {
            eventCal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)
        } else {
            ((event.startMillis - nowMillis) / (24L * 60L * 60L * 1000L)).toInt()
        }

        val dayLabel = when {
            dayDiff == 0 -> "TODAY"
            dayDiff == 1 -> "TMRW"
            else -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(event.startMillis)).uppercase()
        }

        if (event.allDay) {
            return "$dayLabel • ALL DAY"
        }

        val pattern = if (use12Hour) "h:mm a" else "HH:mm"
        val timeText = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(event.startMillis))
        return "$dayLabel • $timeText"
    }

    fun openEvent(context: Context, event: CalendarEventItem) {
        runCatching {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId)
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openCreateEvent(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
