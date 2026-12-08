package com.example.balaghat_app.domain.util

import com.example.balaghat_app.domain.model.ClassificationCount
import com.example.balaghat_app.domain.model.PeriodBarPoint
import com.example.balaghat_app.domain.model.PrimarySourceCount
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.SourceCount
import com.example.balaghat_app.domain.model.StatisticsData
import com.example.balaghat_app.domain.model.StatsPeriod
import com.example.balaghat_app.domain.model.TypeCount
import com.example.balaghat_app.domain.model.UnextractedCoordinatesReportItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Pure domain calculator for report statistics. Every metric strictly counts reports,
 * never multiplying by location or attachment counts.
 */
object StatisticsCalculator {

    fun resolvePeriodRange(
        period: StatsPeriod,
        customStart: LocalDate?,
        customEnd: LocalDate?,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.SATURDAY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        return when (period) {
            StatsPeriod.TODAY -> {
                DateTimeUtils.startOfDayMillis(today, zoneId) to
                    DateTimeUtils.endOfDayMillis(today, zoneId)
            }

            StatsPeriod.WEEK -> {
                val offset = ((today.dayOfWeek.value - weekStartDay.value) + 7) % 7
                val start = today.minusDays(offset.toLong())
                val end = start.plusDays(6)
                DateTimeUtils.startOfDayMillis(start, zoneId) to
                    DateTimeUtils.endOfDayMillis(end, zoneId)
            }

            StatsPeriod.MONTH -> {
                val ym = YearMonth.from(today)
                DateTimeUtils.startOfMonthMillis(ym, zoneId) to
                    DateTimeUtils.endOfMonthMillis(ym, zoneId)
            }

            StatsPeriod.YEAR -> {
                val start = LocalDate.of(today.year, 1, 1)
                val end = LocalDate.of(today.year, 12, 31)
                DateTimeUtils.startOfDayMillis(start, zoneId) to
                    DateTimeUtils.endOfDayMillis(end, zoneId)
            }

            StatsPeriod.CUSTOM -> {
                val rawStart = customStart ?: today.minusDays(29)
                val rawEnd = customEnd ?: today
                val start = minOf(rawStart, rawEnd)
                val end = maxOf(rawStart, rawEnd)
                DateTimeUtils.startOfDayMillis(start, zoneId) to
                    DateTimeUtils.endOfDayMillis(end, zoneId)
            }
        }
    }

    fun calculate(
        allReports: List<ReportWithDetails>,
        types: List<ReportType>,
        sources: List<ReportSource> = emptyList(),
        primarySources: List<ReportPrimarySource> = emptyList(),
        classifications: List<ReportClassification> = emptyList(),
        period: StatsPeriod,
        customStart: LocalDate?,
        customEnd: LocalDate?,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.SATURDAY,
        locale: Locale = Locale.forLanguageTag("ar"),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): StatisticsData {
        val (rangeStart, rangeEnd) = resolvePeriodRange(
            period = period,
            customStart = customStart,
            customEnd = customEnd,
            today = today,
            weekStartDay = weekStartDay,
            zoneId = zoneId
        )

        val currentMonth = YearMonth.from(today)
        val monthStart = DateTimeUtils.startOfMonthMillis(currentMonth, zoneId)
        val monthEnd = DateTimeUtils.endOfMonthMillis(currentMonth, zoneId)

        val totalReports = allReports.size
        val monthReports = allReports.count { it.report.reportDate in monthStart..monthEnd }
        val reportsWithoutLocation = allReports.count { it.locations.isEmpty() }

        val periodReports = allReports.filter { it.report.reportDate in rangeStart..rangeEnd }

        val typeBreakdown = buildBreakdown(
            periodReports = periodReports,
            lookupItems = types,
            itemId = { it.id },
            reportKey = { it.report.typeId },
            reportItem = { it.type },
            buildCount = ::TypeCount
        )

        val sourceBreakdown = buildBreakdown(
            periodReports = periodReports,
            lookupItems = sources,
            itemId = { it.id },
            reportKey = { it.report.sourceId },
            reportItem = { it.source },
            buildCount = ::SourceCount
        )

        val primarySourceBreakdown = buildBreakdown(
            periodReports = periodReports,
            lookupItems = primarySources,
            itemId = { it.id },
            reportKey = { it.report.primarySourceId },
            reportItem = { it.primarySource },
            buildCount = ::PrimarySourceCount
        )

        val classificationBreakdown = buildBreakdown(
            periodReports = periodReports,
            lookupItems = classifications,
            itemId = { it.id },
            reportKey = { it.report.classificationId },
            reportItem = { it.classification },
            buildCount = ::ClassificationCount
        )

        val trendPoints = buildTrendPoints(
            periodReports = periodReports,
            period = period,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            today = today,
            weekStartDay = weekStartDay,
            locale = locale,
            zoneId = zoneId
        )

        val recentReports = allReports
            .sortedWith(compareByDescending<ReportWithDetails> { it.report.reportDate }.thenByDescending { it.report.id })
            .take(5)

        val (unextractedCount, unextractedReports) = findUnextractedCoordinateItems(allReports)

        return StatisticsData(
            totalReports = totalReports,
            monthReports = monthReports,
            reportsWithoutLocation = reportsWithoutLocation,
            typeBreakdown = typeBreakdown,
            sourceBreakdown = sourceBreakdown,
            primarySourceBreakdown = primarySourceBreakdown,
            classificationBreakdown = classificationBreakdown,
            trendPoints = trendPoints,
            recentReports = recentReports,
            unextractedCoordinatesCount = unextractedCount,
            unextractedCoordinatesReports = unextractedReports
        )
    }

    private fun findUnextractedCoordinateItems(
        allReports: List<ReportWithDetails>
    ): Pair<Int, List<UnextractedCoordinatesReportItem>> {
        var totalCount = 0
        val items = mutableListOf<UnextractedCoordinatesReportItem>()
        val sorted = allReports.sortedWith(
            compareByDescending<ReportWithDetails> { it.report.reportDate }
                .thenByDescending { it.report.id }
        )
        for (reportDetails in sorted) {
            val desc = reportDetails.report.description
            if (desc.isBlank()) continue
            val extracted = CoordinatesUtils.extractFromText(desc)
            if (extracted.isEmpty()) continue
            val pendingCount = extracted.count { candidate ->
                reportDetails.locations.none { loc ->
                    CoordinatesUtils.isNearEqual(
                        candidate.latitude,
                        candidate.longitude,
                        loc.latitude,
                        loc.longitude
                    )
                }
            }
            if (pendingCount > 0) {
                totalCount += pendingCount
                items += UnextractedCoordinatesReportItem(
                    item = reportDetails,
                    unextractedCount = pendingCount
                )
            }
        }
        return totalCount to items
    }

    private fun <T, C> buildBreakdown(
        periodReports: List<ReportWithDetails>,
        lookupItems: List<T>,
        itemId: (T) -> Long,
        reportKey: (ReportWithDetails) -> Long?,
        reportItem: (ReportWithDetails) -> T?,
        buildCount: (T?, Int) -> C
    ): List<C> {
        val byId = lookupItems.associateBy(itemId)
        return periodReports.groupingBy(reportKey).eachCount().entries
            .sortedWith(
                compareByDescending<Map.Entry<Long?, Int>> { it.value }
                    .thenBy { it.key == null }
            )
            .map { (id, count) ->
                val resolved = id?.let { targetId ->
                    byId[targetId] ?: periodReports.firstNotNullOfOrNull { details ->
                        reportItem(details)?.takeIf { itemId(it) == targetId }
                    }
                }
                buildCount(resolved, count)
            }
    }

    private fun buildTrendPoints(
        periodReports: List<ReportWithDetails>,
        period: StatsPeriod,
        rangeStart: Long,
        rangeEnd: Long,
        today: LocalDate,
        weekStartDay: DayOfWeek,
        locale: Locale,
        zoneId: ZoneId
    ): List<PeriodBarPoint> {
        return when (period) {
            StatsPeriod.TODAY -> {
                (0 until 24 step 4).map { startHour ->
                    val endHour = startHour + 3
                    val bucketStart = DateTimeUtils.toEpochMillis(today, LocalTime.of(startHour, 0), zoneId)
                    val bucketEnd = DateTimeUtils.toEpochMillis(today, LocalTime.of(endHour, 59, 59), zoneId) + 999L
                    val count = periodReports.count { it.report.reportDate in bucketStart..bucketEnd }
                    PeriodBarPoint(
                        label = String.format(Locale.US, "%02d", startHour),
                        count = count,
                        startMillis = bucketStart,
                        endMillis = bucketEnd
                    )
                }
            }

            StatsPeriod.WEEK -> {
                val offset = ((today.dayOfWeek.value - weekStartDay.value) + 7) % 7
                val weekStart = today.minusDays(offset.toLong())
                (0 until 7).map { dayOffset ->
                    val day = weekStart.plusDays(dayOffset.toLong())
                    val s = DateTimeUtils.startOfDayMillis(day, zoneId)
                    val e = DateTimeUtils.endOfDayMillis(day, zoneId)
                    PeriodBarPoint(
                        label = DateTimeUtils.dayShortName(day.dayOfWeek, locale),
                        count = periodReports.count { it.report.reportDate in s..e },
                        startMillis = s,
                        endMillis = e
                    )
                }
            }

            StatsPeriod.MONTH -> {
                val ym = YearMonth.from(today)
                val daysInMonth = ym.lengthOfMonth()
                val buckets = mutableListOf<PeriodBarPoint>()
                var dayCursor = 1
                var weekNum = 1
                while (dayCursor <= daysInMonth) {
                    val startDate = ym.atDay(dayCursor)
                    val endDay = minOf(dayCursor + 6, daysInMonth)
                    val endDate = ym.atDay(endDay)
                    val s = DateTimeUtils.startOfDayMillis(startDate, zoneId)
                    val e = DateTimeUtils.endOfDayMillis(endDate, zoneId)
                    val label = if (locale.language == "ar") "أ$weekNum" else "W$weekNum"
                    buckets.add(
                        PeriodBarPoint(
                            label = label,
                            count = periodReports.count { it.report.reportDate in s..e },
                            startMillis = s,
                            endMillis = e
                        )
                    )
                    dayCursor += 7
                    weekNum++
                }
                buckets
            }

            StatsPeriod.YEAR -> {
                (1..12).map { monthVal ->
                    val ym = YearMonth.of(today.year, monthVal)
                    val s = DateTimeUtils.startOfMonthMillis(ym, zoneId)
                    val e = DateTimeUtils.endOfMonthMillis(ym, zoneId)
                    val shortMonth = ym.month.getDisplayName(TextStyle.NARROW, locale)
                    PeriodBarPoint(
                        label = shortMonth.ifBlank { monthVal.toString() },
                        count = periodReports.count { it.report.reportDate in s..e },
                        startMillis = s,
                        endMillis = e
                    )
                }
            }

            StatsPeriod.CUSTOM -> {
                val startDate = DateTimeUtils.toLocalDate(rangeStart, zoneId)
                val endDate = DateTimeUtils.toLocalDate(rangeEnd, zoneId)
                val daysCount = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
                when {
                    daysCount <= 14 -> {
                        (0 until daysCount).map { offset ->
                            val day = startDate.plusDays(offset.toLong())
                            val s = DateTimeUtils.startOfDayMillis(day, zoneId)
                            val e = DateTimeUtils.endOfDayMillis(day, zoneId)
                            PeriodBarPoint(
                                label = "${day.dayOfMonth}/${day.monthValue}",
                                count = periodReports.count { it.report.reportDate in s..e },
                                startMillis = s,
                                endMillis = e
                            )
                        }
                    }

                    daysCount <= 90 -> {
                        val buckets = mutableListOf<PeriodBarPoint>()
                        var cursor = startDate
                        var idx = 1
                        while (!cursor.isAfter(endDate)) {
                            val bucketEndDate = minOf(cursor.plusDays(6), endDate)
                            val s = DateTimeUtils.startOfDayMillis(cursor, zoneId)
                            val e = DateTimeUtils.endOfDayMillis(bucketEndDate, zoneId)
                            val label = if (locale.language == "ar") "أ$idx" else "W$idx"
                            buckets.add(
                                PeriodBarPoint(
                                    label = label,
                                    count = periodReports.count { it.report.reportDate in s..e },
                                    startMillis = s,
                                    endMillis = e
                                )
                            )
                            cursor = bucketEndDate.plusDays(1)
                            idx++
                        }
                        buckets
                    }

                    else -> {
                        val buckets = mutableListOf<PeriodBarPoint>()
                        var cursorYm = YearMonth.from(startDate)
                        val endYm = YearMonth.from(endDate)
                        while (!cursorYm.isAfter(endYm)) {
                            val s = maxOf(rangeStart, DateTimeUtils.startOfMonthMillis(cursorYm, zoneId))
                            val e = minOf(rangeEnd, DateTimeUtils.endOfMonthMillis(cursorYm, zoneId))
                            buckets.add(
                                PeriodBarPoint(
                                    label = "${cursorYm.monthValue}",
                                    count = periodReports.count { it.report.reportDate in s..e },
                                    startMillis = s,
                                    endMillis = e
                                )
                            )
                            cursorYm = cursorYm.plusMonths(1)
                        }
                        buckets
                    }
                }
            }
        }
    }
}
