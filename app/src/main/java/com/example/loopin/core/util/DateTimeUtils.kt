package com.example.loopin.core.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateTimeUtils {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")
    private val monthDayFormatter = DateTimeFormatter.ofPattern("MMMM d")
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
    private val fullDateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy")

    fun formatChatTimestamp(timestamp: Long): String {
        if (timestamp <= 0L) return ""

        val now = LocalDateTime.now()
        val then = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())

        if (now.toLocalDate() == then.toLocalDate()) {
            return then.format(timeFormatter)
        }

        val yesterday = now.minusDays(1).toLocalDate()
        if (then.toLocalDate() == yesterday) return "Yesterday"

        val daysDiff = ChronoUnit.DAYS.between(then.toLocalDate(), now.toLocalDate())
        return when {
            daysDiff in 0..6 -> then.format(dayFormatter)
            else -> then.format(dateFormatter)
        }
    }

    fun formatMessageTime(timestamp: Long): String {
        if (timestamp <= 0L) return ""
        val then = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        return then.format(timeFormatter)
    }

    fun formatLastSeen(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp <= 0L) return "Offline"
        if (now - timestamp < 60_000L) return "last seen just now"

        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val then = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)
        val time = then.format(timeFormatter)

        return when (val daysAgo = ChronoUnit.DAYS.between(then.toLocalDate(), today)) {
            0L -> "last seen today at $time"
            1L -> "last seen yesterday at $time"
            in 2..6 -> "last seen ${then.format(dayFormatter)} at $time"
            else -> if (daysAgo < 0) "last seen at $time" else "last seen ${then.format(dateFormatter)}"
        }
    }

    /** "June 2026", for "Joined …" lines; empty when the date is unknown. */
    fun formatMonthYear(timestamp: Long): String {
        if (timestamp <= 0L) return ""
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
            .format(monthYearFormatter)
    }

    fun formatDateHeader(timestamp: Long): String {
        if (timestamp <= 0L) return ""

        val now = LocalDateTime.now()
        val then = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())

        if (now.toLocalDate() == then.toLocalDate()) return "Today"

        val yesterday = now.minusDays(1).toLocalDate()
        if (then.toLocalDate() == yesterday) return "Yesterday"

        val formatter = if (now.year == then.year) {
            monthDayFormatter
        } else {
            fullDateFormatter
        }
        return then.format(formatter)
    }
}
/** Day number in the device's time zone, used to tell when two messages fall on different days. */
fun epochDayOf(timestamp: Long): Long =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
