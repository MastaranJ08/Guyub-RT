package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import com.example.data.model.CommunityEvent
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatters {
  private val localeId = Locale("id", "ID")

  fun formatFullDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("EEEE, dd MMM yyyy", localeId).format(Date(millis))
  }

  fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy", localeId).format(Date(millis))
  }

  fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Baru saja"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(date)
  }

  fun formatMonthYear(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", localeId).format(cal.time)
  }

  fun dayKey(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
  }

  fun dayKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
    return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
  }
}

object CalendarIntentHelper {
  fun addEventToDeviceCalendar(context: Context, event: CommunityEvent): Boolean {
    val startMillis = if (event.eventDateMillis > 0L) event.eventDateMillis else System.currentTimeMillis()
    val intent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, "[RT 10] ${event.title}")
      putExtra(CalendarContract.Events.DESCRIPTION, "${event.description}\nPIC: ${event.picName}")
      putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 2 * 60 * 60 * 1000L)
    }
    return try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun dialPhone(context: Context, phone: String): Boolean {
    val cleaned = phone.filter { it.isDigit() || it == '+' }
    val intent = Intent(Intent.ACTION_DIAL).apply {
      data = Uri.parse("tel:$cleaned")
    }
    return try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
