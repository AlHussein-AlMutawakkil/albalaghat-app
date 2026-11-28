package com.example.balaghat_app

import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.StatsPeriod
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.domain.util.StatisticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

class StatisticsCalculatorTest {

    @Test
    fun calculate_countsReportsNotLocations() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 11, 27)
        val typeGeneral = ReportType(id = 1L, name = "عام")
        val typeMaint = ReportType(id = 2L, name = "صيانة")
        val sourceField = ReportSource(id = 1L, name = "ميداني")

        val reportWithThreeLocations = ReportWithDetails(
            report = Report(
                id = 1L,
                typeId = 1L,
                sourceId = 1L,
                title = "Report 1",
                description = "",
                reportDate = DateTimeUtils.toEpochMillis(today, LocalTime.of(10, 0), zone)
            ),
            type = typeGeneral,
            source = sourceField,
            locations = listOf(
                ReportLocation(1L, 1L, 24.7, 46.6),
                ReportLocation(2L, 1L, 24.8, 46.7),
                ReportLocation(3L, 1L, 24.9, 46.8)
            ),
            attachments = emptyList()
        )

        val reportWithoutLocationLastMonth = ReportWithDetails(
            report = Report(
                id = 2L,
                typeId = 2L,
                title = "Report 2",
                description = "",
                reportDate = DateTimeUtils.toEpochMillis(today.minusMonths(1), LocalTime.of(12, 0), zone)
            ),
            type = typeMaint,
            locations = emptyList(),
            attachments = emptyList()
        )

        val stats = StatisticsCalculator.calculate(
            allReports = listOf(reportWithThreeLocations, reportWithoutLocationLastMonth),
            types = listOf(typeGeneral, typeMaint),
            sources = listOf(sourceField),
            period = StatsPeriod.MONTH,
            customStart = null,
            customEnd = null,
            today = today,
            weekStartDay = DayOfWeek.SATURDAY,
            locale = Locale.forLanguageTag("ar"),
            zoneId = zone
        )

        assertEquals(2, stats.totalReports)
        assertEquals(1, stats.monthReports)
        assertEquals(1, stats.reportsWithoutLocation)
        assertEquals(1, stats.typeBreakdown.size)
        assertEquals(1, stats.typeBreakdown.first().count)
        assertEquals(1, stats.sourceBreakdown.size)
        assertEquals("ميداني", stats.sourceBreakdown.first().source?.name)
    }
}
