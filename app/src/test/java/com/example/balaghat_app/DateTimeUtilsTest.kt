package com.example.balaghat_app

import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

class DateTimeUtilsTest {

    @Test
    fun orderedDaysOfWeek_startsOnSaturdayByDefault() {
        val ordered = DateTimeUtils.orderedDaysOfWeek(DayOfWeek.SATURDAY)
        assertEquals(DayOfWeek.SATURDAY, ordered.first())
        assertEquals(DayOfWeek.FRIDAY, ordered.last())
        assertEquals(7, ordered.size)
    }

    @Test
    fun buildMonthGrid_returns42CellsAlignedToSaturday() {
        val november2026 = YearMonth.of(2026, 11)
        val grid = DateTimeUtils.buildMonthGrid(november2026, DayOfWeek.SATURDAY)
        assertEquals(42, grid.size)
        // Nov 1, 2026 is Sunday -> Saturday Oct 31 comes first
        assertEquals(LocalDate.of(2026, 10, 31), grid.first())
        assertEquals(LocalDate.of(2026, 11, 1), grid[1])
    }

    @Test
    fun formatDate_formatsStandardYearMonthDay() {
        val date = LocalDate.of(2026, 11, 27)
        assertEquals("2026/11/27", DateTimeUtils.formatDate(date))
        assertEquals("نوفمبر 2026", DateTimeUtils.formatMonthYear(YearMonth.of(2026, 11), Locale.forLanguageTag("ar")))
    }

    @Test
    fun formatTimeForInsert_supportsNumericAndTextualFormats() {
        val ar = Locale.forLanguageTag("ar")
        val en = Locale.ENGLISH
        val time = LocalTime.of(14, 30)

        assertEquals("14:30", DateTimeUtils.formatTimeForInsert(time, InsertTimeFormat.NUMERIC_24H, ar))
        assertEquals("02:30 م", DateTimeUtils.formatTimeForInsert(time, InsertTimeFormat.NUMERIC_12H, ar))
        assertEquals("2:30 PM", DateTimeUtils.formatTimeForInsert(time, InsertTimeFormat.NUMERIC_12H, en))
        assertEquals("الساعة الثانية والنصف مساءً", DateTimeUtils.formatTimeForInsert(time, InsertTimeFormat.TEXTUAL, ar))
        assertEquals("two thirty PM", DateTimeUtils.formatTimeForInsert(time, InsertTimeFormat.TEXTUAL, en))
    }

    @Test
    fun formatDateForInsert_supportsNumericAndTextualFormats() {
        val ar = Locale.forLanguageTag("ar")
        val en = Locale.ENGLISH
        val date = LocalDate.of(2026, 11, 28)

        assertEquals("2026/11/28", DateTimeUtils.formatDateForInsert(date, InsertDateFormat.NUMERIC, ar))
        assertEquals("السبت 28 نوفمبر 2026", DateTimeUtils.formatDateForInsert(date, InsertDateFormat.TEXTUAL_SHORT, ar))
        assertEquals(
            "السبت الثامن والعشرون من نوفمبر عام ألفين وستة وعشرين",
            DateTimeUtils.formatDateForInsert(date, InsertDateFormat.TEXTUAL_FULL, ar)
        )
        assertEquals(
            "Saturday, the twenty-eighth of November, two thousand twenty-six",
            DateTimeUtils.formatDateForInsert(date, InsertDateFormat.TEXTUAL_FULL, en)
        )
    }
}
