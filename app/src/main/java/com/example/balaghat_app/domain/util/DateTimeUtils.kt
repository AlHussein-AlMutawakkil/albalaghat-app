package com.example.balaghat_app.domain.util

import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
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

    fun formatTimeForInsert(
        time: LocalTime,
        format: InsertTimeFormat,
        locale: Locale
    ): String = when (format) {
        InsertTimeFormat.NUMERIC_24H -> formatTime(time)
        InsertTimeFormat.NUMERIC_12H -> {
            val hour12 = when (val h = time.hour % 12) {
                0 -> 12
                else -> h
            }
            val minuteStr = String.format(Locale.US, "%02d", time.minute)
            if (locale.language == "ar") {
                val period = if (time.hour < 12) "ص" else "م"
                String.format(Locale.US, "%02d:%s %s", hour12, minuteStr, period)
            } else {
                val period = if (time.hour < 12) "AM" else "PM"
                "$hour12:$minuteStr $period"
            }
        }
        InsertTimeFormat.TEXTUAL -> {
            if (locale.language == "ar") formatArabicTextualTime(time)
            else formatEnglishTextualTime(time)
        }
    }

    fun formatDateForInsert(
        date: LocalDate,
        format: InsertDateFormat,
        locale: Locale
    ): String = when (format) {
        InsertDateFormat.NUMERIC -> formatDate(date)
        InsertDateFormat.TEXTUAL_SHORT -> {
            val dayName = dayFullName(date.dayOfWeek, locale)
            val monthName = date.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            if (locale.language == "ar") {
                "$dayName ${date.dayOfMonth} $monthName ${date.year}"
            } else {
                "$dayName, $monthName ${date.dayOfMonth}, ${date.year}"
            }
        }
        InsertDateFormat.TEXTUAL_FULL -> {
            if (locale.language == "ar") formatArabicTextualDate(date, locale)
            else formatEnglishTextualDate(date, locale)
        }
    }

    private fun formatArabicTextualTime(time: LocalTime): String {
        val hour12 = when (val h = time.hour % 12) {
            0 -> 12
            else -> h
        }
        val hourWord = when (hour12) {
            1 -> "الواحدة"
            2 -> "الثانية"
            3 -> "الثالثة"
            4 -> "الرابعة"
            5 -> "الخامسة"
            6 -> "السادسة"
            7 -> "السابعة"
            8 -> "الثامنة"
            9 -> "التاسعة"
            10 -> "العاشرة"
            11 -> "الحادية عشرة"
            else -> "الثانية عشرة"
        }
        val period = when {
            time.hour == 0 -> "ليلاً"
            time.hour < 12 -> "صباحاً"
            time.hour == 12 -> "ظهراً"
            else -> "مساءً"
        }
        val minutePhrase = when (val m = time.minute) {
            0 -> "تماماً"
            1 -> "ودقيقة واحدة"
            2 -> "ودقيقتان"
            15 -> "والربع"
            30 -> "والنصف"
            in 3..10 -> "و${arabicFeminineUnit(m)} دقائق"
            else -> "و${arabicCompoundFeminineNumber(m)} دقيقة"
        }
        return "الساعة $hourWord $minutePhrase $period"
    }

    private fun formatEnglishTextualTime(time: LocalTime): String {
        val hour12 = when (val h = time.hour % 12) {
            0 -> 12
            else -> h
        }
        val hourWord = englishCardinal(hour12)
        val period = if (time.hour < 12) "AM" else "PM"
        return when (val m = time.minute) {
            0 -> "$hourWord o'clock $period"
            in 1..9 -> "$hourWord oh ${englishCardinal(m)} $period"
            else -> "$hourWord ${englishCardinal(m)} $period"
        }
    }

    private fun formatArabicTextualDate(date: LocalDate, locale: Locale): String {
        val dayName = dayFullName(date.dayOfWeek, locale)
        val ordinalDay = arabicOrdinalMasculineDay(date.dayOfMonth)
        val monthName = date.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        val yearWords = arabicYearGenitive(date.year)
        return "$dayName $ordinalDay من $monthName عام $yearWords"
    }

    private fun formatEnglishTextualDate(date: LocalDate, locale: Locale): String {
        val dayName = dayFullName(date.dayOfWeek, locale)
        val ordinalDay = englishOrdinal(date.dayOfMonth)
        val monthName = date.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        val yearWords = englishYearWords(date.year)
        return "$dayName, the $ordinalDay of $monthName, $yearWords"
    }

    private fun arabicFeminineUnit(n: Int): String = when (n) {
        1 -> "واحدة"
        2 -> "اثنتان"
        3 -> "ثلاث"
        4 -> "أربع"
        5 -> "خمس"
        6 -> "ست"
        7 -> "سبع"
        8 -> "ثماني"
        9 -> "تسع"
        10 -> "عشر"
        else -> n.toString()
    }

    private fun arabicCompoundFeminineNumber(n: Int): String {
        if (n in 1..10) return arabicFeminineUnit(n)
        if (n in 11..19) {
            return when (n) {
                11 -> "إحدى عشرة"
                12 -> "اثنتا عشرة"
                else -> "${arabicFeminineUnit(n - 10)} عشرة"
            }
        }
        val tens = (n / 10) * 10
        val ones = n % 10
        val tensWord = when (tens) {
            20 -> "عشرون"
            30 -> "ثلاثون"
            40 -> "أربعون"
            50 -> "خمسون"
            else -> tens.toString()
        }
        if (ones == 0) return tensWord
        val onesWord = when (ones) {
            1 -> "إحدى"
            2 -> "اثنتان"
            else -> arabicFeminineUnit(ones)
        }
        return "$onesWord و$tensWord"
    }

    private fun arabicOrdinalMasculineDay(day: Int): String = when (day) {
        1 -> "الأول"
        2 -> "الثاني"
        3 -> "الثالث"
        4 -> "الرابع"
        5 -> "الخامس"
        6 -> "السادس"
        7 -> "السابع"
        8 -> "الثامن"
        9 -> "التاسع"
        10 -> "العاشر"
        11 -> "الحادي عشر"
        12 -> "الثاني عشر"
        in 13..19 -> "${arabicOrdinalMasculineDay(day - 10)} عشر"
        20 -> "العشرون"
        21 -> "الحادي والعشرون"
        in 22..29 -> "${arabicOrdinalMasculineDay(day - 20)} والعشرون"
        30 -> "الثلاثون"
        31 -> "الحادي والثلاثون"
        else -> day.toString()
    }

    private fun arabicYearGenitive(year: Int): String {
        if (year !in 1900..2999) return year.toString()
        val thousandsPart = when (year / 1000) {
            1 -> "ألف"
            2 -> "ألفين"
            else -> return year.toString()
        }
        val rem = year % 1000
        if (rem == 0) return thousandsPart
        val hundreds = (rem / 100) * 100
        val tensAndOnes = rem % 100
        val parts = mutableListOf(thousandsPart)
        if (hundreds > 0) {
            val hWord = when (hundreds) {
                100 -> "مائة"
                200 -> "مائتين"
                300 -> "ثلاثمائة"
                400 -> "أربعمائة"
                500 -> "خمسمائة"
                600 -> "ستمائة"
                700 -> "سبعمائة"
                800 -> "ثمانمائة"
                900 -> "تسعمائة"
                else -> hundreds.toString()
            }
            parts.add(hWord)
        }
        if (tensAndOnes > 0) {
            parts.add(arabicGenitiveUnder100(tensAndOnes))
        }
        return parts.joinToString(" و")
    }

    private fun arabicGenitiveUnder100(n: Int): String = when (n) {
        1 -> "واحد"
        2 -> "اثنين"
        3 -> "ثلاثة"
        4 -> "أربعة"
        5 -> "خمسة"
        6 -> "ستة"
        7 -> "سبعة"
        8 -> "ثمانية"
        9 -> "تسعة"
        10 -> "عشرة"
        11 -> "أحد عشر"
        12 -> "اثني عشر"
        in 13..19 -> "${arabicGenitiveUnder100(n - 10)} عشر"
        else -> {
            val tens = (n / 10) * 10
            val ones = n % 10
            val tensWord = when (tens) {
                20 -> "عشرين"
                30 -> "ثلاثين"
                40 -> "أربعين"
                50 -> "خمسين"
                60 -> "ستين"
                70 -> "سبعين"
                80 -> "ثمانين"
                90 -> "تسعين"
                else -> tens.toString()
            }
            if (ones == 0) tensWord else "${arabicGenitiveUnder100(ones)} و$tensWord"
        }
    }

    private fun englishCardinal(n: Int): String = when (n) {
        0 -> "zero"
        1 -> "one"
        2 -> "two"
        3 -> "three"
        4 -> "four"
        5 -> "five"
        6 -> "six"
        7 -> "seven"
        8 -> "eight"
        9 -> "nine"
        10 -> "ten"
        11 -> "eleven"
        12 -> "twelve"
        13 -> "thirteen"
        14 -> "fourteen"
        15 -> "fifteen"
        16 -> "sixteen"
        17 -> "seventeen"
        18 -> "eighteen"
        19 -> "nineteen"
        else -> {
            val tensWord = when ((n / 10) * 10) {
                20 -> "twenty"
                30 -> "thirty"
                40 -> "forty"
                50 -> "fifty"
                else -> return n.toString()
            }
            val ones = n % 10
            if (ones == 0) tensWord else "$tensWord-${englishCardinal(ones)}"
        }
    }

    private fun englishOrdinal(n: Int): String = when (n) {
        1 -> "first"
        2 -> "second"
        3 -> "third"
        4 -> "fourth"
        5 -> "fifth"
        6 -> "sixth"
        7 -> "seventh"
        8 -> "eighth"
        9 -> "ninth"
        10 -> "tenth"
        11 -> "eleventh"
        12 -> "twelfth"
        13 -> "thirteenth"
        14 -> "fourteenth"
        15 -> "fifteenth"
        16 -> "sixteenth"
        17 -> "seventeenth"
        18 -> "eighteenth"
        19 -> "nineteenth"
        20 -> "twentieth"
        30 -> "thirtieth"
        in 21..29 -> "twenty-${englishOrdinal(n - 20)}"
        31 -> "thirty-first"
        else -> n.toString()
    }

    private fun englishYearWords(year: Int): String {
        if (year !in 1900..2099) return year.toString()
        val firstHalf = year / 100
        val secondHalf = year % 100
        return if (firstHalf == 20) {
            if (secondHalf == 0) "two thousand"
            else "two thousand ${englishCardinal(secondHalf)}"
        } else {
            val secondWord = if (secondHalf == 0) "hundred" else englishCardinal(secondHalf)
            "${englishCardinal(firstHalf)} $secondWord"
        }
    }
}
