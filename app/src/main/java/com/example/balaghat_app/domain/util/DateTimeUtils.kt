package com.example.balaghat_app.domain.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Date/time utilities preserving explicit RTL-friendly numeric formatting (`2026/11/27`)
 * and configurable week start day (Saturday by default).
 */
object DateTimeUtils {

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun toLocalDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDateTime()

    fun toLocalDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    fun toEpochMillis(
        date: LocalDate,
        time: LocalTime = LocalTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()

    fun startOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

    fun startOfMonthMillis(yearMonth: YearMonth, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        startOfDayMillis(yearMonth.atDay(1), zoneId)

    fun endOfMonthMillis(yearMonth: YearMonth, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        endOfDayMillis(yearMonth.atEndOfMonth(), zoneId)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun formatDate(epochMillis: Long): String = formatDate(toLocalDate(epochMillis))

    fun formatTime(epochMillis: Long): String =
        toLocalDateTime(epochMillis).toLocalTime().format(time24Formatter)

    fun formatTime(time: LocalTime): String = time.format(time24Formatter)

    fun formatMonthYear(yearMonth: YearMonth, locale: Locale): String {
        val monthName = yearMonth.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        return "$monthName ${yearMonth.year}"
    }

    fun orderedDaysOfWeek(startDay: DayOfWeek): List<DayOfWeek> {
        val allDays = DayOfWeek.entries
        val startIndex = allDays.indexOf(startDay)
        return List(7) { offset -> allDays[(startIndex + offset) % 7] }
    }

    fun dayShortName(day: DayOfWeek, locale: Locale): String =
        if (locale.language == "ar") {
            when (day) {
                DayOfWeek.SATURDAY -> "سبت"
                DayOfWeek.SUNDAY -> "أحد"
                DayOfWeek.MONDAY -> "إثنين"
                DayOfWeek.TUESDAY -> "ثلاثاء"
                DayOfWeek.WEDNESDAY -> "أربعاء"
                DayOfWeek.THURSDAY -> "خميس"
                DayOfWeek.FRIDAY -> "جمعة"
            }
        } else {
            day.getDisplayName(TextStyle.SHORT, locale)
        }

    fun dayFullName(day: DayOfWeek, locale: Locale): String =
        day.getDisplayName(TextStyle.FULL_STANDALONE, locale)

    /**
     * Builds 42 calendar cells (6 weeks) for a given month, including leading/trailing days
     * from adjacent months, matching the configured start-of-week.
     */
    fun buildMonthGrid(yearMonth: YearMonth, weekStartDay: DayOfWeek): List<LocalDate> {
        val firstOfMonth = yearMonth.atDay(1)
        val offset = ((firstOfMonth.dayOfWeek.value - weekStartDay.value) + 7) % 7
        val gridStart = firstOfMonth.minusDays(offset.toLong())
        return List(42) { index -> gridStart.plusDays(index.toLong()) }
    }
}
