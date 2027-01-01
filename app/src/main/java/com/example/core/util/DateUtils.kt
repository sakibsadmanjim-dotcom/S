package com.example.core.util

import com.example.core.model.DateFormatOption
import java.util.Calendar
import java.util.Locale

data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<SimpleDate> {

    fun toEpochDay(): Long = DateUtils.toEpochDay(year, month, day)

    override fun compareTo(other: SimpleDate): Int {
        return when {
            year != other.year -> year.compareTo(other.year)
            month != other.month -> month.compareTo(other.month)
            else -> day.compareTo(other.day)
        }
    }

    companion object {
        fun fromEpochDay(epochDay: Long): SimpleDate = DateUtils.fromEpochDay(epochDay)
        fun today(): SimpleDate = DateUtils.today()
    }
}

/**
 * Pure Kotlin + java.util.Calendar date utility compatible with API 24+ (no java.time desugaring needed).
 * Uses Howard Hinnant's exact civil-from-days / days-from-civil Gregorian calendar algorithms.
 */
object DateUtils {

    private val shortMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val fullMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun today(): SimpleDate {
        val cal = Calendar.getInstance()
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentTimeMinutes(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = (y - era * 400).toLong()
        val m = month.toLong()
        val d = day.toLong()
        val doy = (153L * (if (m > 2L) m - 3L else m + 9L) + 2L) / 5L + d - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era.toLong() * 146097L + doe - 719468L
    }

    fun fromEpochDay(epochDay: Long): SimpleDate {
        val z = epochDay + 719468L
        val era = (if (z >= 0L) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        var y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = if (mp < 10L) mp + 3L else mp - 9L
        if (m <= 2L) y += 1L
        return SimpleDate(y.toInt(), m.toInt(), d.toInt())
    }

    fun daysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    /** Returns 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun dayOfWeekSundayZero(epochDay: Long): Int {
        val mod = ((epochDay + 4L) % 7L).toInt()
        return if (mod < 0) mod + 7 else mod
    }

    /** Returns 0 = Monday, ..., 6 = Sunday */
    fun dayOfWeekMondayZero(epochDay: Long): Int {
        val sun = dayOfWeekSundayZero(epochDay)
        return (sun + 6) % 7
    }

    fun startOfWeekMonday(date: SimpleDate): SimpleDate {
        val epoch = date.toEpochDay()
        val offset = dayOfWeekMondayZero(epoch)
        return fromEpochDay(epoch - offset)
    }

    fun endOfWeekSunday(date: SimpleDate): SimpleDate {
        val start = startOfWeekMonday(date)
        return fromEpochDay(start.toEpochDay() + 6L)
    }

    fun monthName(month: Int, short: Boolean = false): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (short) shortMonths[idx] else fullMonths[idx]
    }

    fun formatDate(date: SimpleDate, format: DateFormatOption): String {
        return when (format) {
            DateFormatOption.ISO ->
                String.format(Locale.US, "%04d-%02d-%02d", date.year, date.month, date.day)
            DateFormatOption.DD_MM_YYYY ->
                String.format(Locale.US, "%02d/%02d/%04d", date.day, date.month, date.year)
            DateFormatOption.MM_DD_YYYY ->
                String.format(Locale.US, "%02d/%02d/%04d", date.month, date.day, date.year)
            DateFormatOption.TEXT ->
                "${monthName(date.month, short = true)} ${date.day}, ${date.year}"
        }
    }

    fun formatDate(epochDay: Long, format: DateFormatOption): String =
        formatDate(fromEpochDay(epochDay), format)

    fun formatShortDay(epochDay: Long): String {
        val d = fromEpochDay(epochDay)
        return "${monthName(d.month, short = true)} ${d.day}"
    }

    fun formatMonthYear(year: Int, month: Int): String =
        "${monthName(month, short = false)} $year"

    fun formatTime(timeMinutes: Int, use24Hour: Boolean): String {
        val clamped = timeMinutes.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, minute)
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
        }
    }

    /** Convert local epoch millis (from Material DatePicker UTC midnight) to SimpleDate */
    fun fromUtcMillis(utcMillis: Long): SimpleDate {
        val epochDay = Math.floorDiv(utcMillis, 86_400_000L)
        return fromEpochDay(epochDay)
    }

    /** Convert SimpleDate to UTC midnight millis for Material DatePicker */
    fun toUtcMillis(date: SimpleDate): Long {
        return date.toEpochDay() * 86_400_000L
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = (year * 12 + (month - 1)) + deltaMonths
        val newYear = Math.floorDiv(total, 12)
        val newMonth = Math.floorMod(total, 12) + 1
        return newYear to newMonth
    }
}
