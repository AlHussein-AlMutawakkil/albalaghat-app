package com.example.balaghat_app

import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.StatsPeriod
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.domain.util.StatisticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        val primarySourceOps = ReportPrimarySource(id = 1L, name = "العمليات")
        val classificationUrgent = ReportClassification(id = 1L, name = "عاجل")

        val reportWithThreeLocations = ReportWithDetails(
            report = Report(
                id = 1L,
                typeId = null,
                sourceId = 1L,
                primarySourceId = 1L,
                classificationId = 1L,
                title = "Report 1",
                description = "",
                reportDate = DateTimeUtils.toEpochMillis(today, LocalTime.of(10, 0), zone)
            ),
            type = null,
            source = sourceField,
            primarySource = primarySourceOps,
            classification = classificationUrgent,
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
            primarySources = listOf(primarySourceOps),
            classifications = listOf(classificationUrgent),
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
        assertNull(stats.typeBreakdown.first().type)
        assertEquals(1, stats.typeBreakdown.first().count)
        assertEquals(1, stats.sourceBreakdown.size)
        assertEquals("ميداني", stats.sourceBreakdown.first().source?.name)
        assertEquals(1, stats.primarySourceBreakdown.size)
        assertEquals("العمليات", stats.primarySourceBreakdown.first().primarySource?.name)
        assertEquals(1, stats.classificationBreakdown.size)
        assertEquals("عاجل", stats.classificationBreakdown.first().classification?.name)
        assertEquals(0, stats.unextractedCoordinatesCount)
        assertEquals(0, stats.unextractedCoordinatesReports.size)
    }

    @Test
    fun calculate_countsDiscoveredButUnextractedCoordinates() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 7)

        val reportWithPending = ReportWithDetails(
            report = Report(
                id = 10L,
                typeId = null,
                title = "Report A",
                description = "الموقع الأول 24.713600, 46.675300 والموقع الثاني 13.520000, 44.010000",
                reportDate = DateTimeUtils.toEpochMillis(today, LocalTime.of(9, 0), zone)
            ),
            locations = listOf(
                ReportLocation(1L, 10L, 24.713600, 46.675300) // already extracted
            ),
            attachments = emptyList()
        )

        val reportFullyExtracted = ReportWithDetails(
            report = Report(
                id = 11L,
                typeId = null,
                title = "Report B",
                description = "موقع مستخرج مسبقاً 15.3694, 44.1910",
                reportDate = DateTimeUtils.toEpochMillis(today, LocalTime.of(8, 0), zone)
            ),
            locations = listOf(
                ReportLocation(2L, 11L, 15.3694, 44.1910)
            ),
            attachments = emptyList()
        )

        val stats = StatisticsCalculator.calculate(
            allReports = listOf(reportWithPending, reportFullyExtracted),
            types = emptyList(),
            period = StatsPeriod.MONTH,
            customStart = null,
            customEnd = null,
            today = today,
            weekStartDay = DayOfWeek.SATURDAY,
            locale = Locale.forLanguageTag("ar"),
            zoneId = zone
        )

        assertEquals(1, stats.unextractedCoordinatesCount)
        assertEquals(1, stats.unextractedCoordinatesReports.size)
        assertEquals(10L, stats.unextractedCoordinatesReports.first().item.report.id)
        assertEquals(1, stats.unextractedCoordinatesReports.first().unextractedCount)
    }
}
