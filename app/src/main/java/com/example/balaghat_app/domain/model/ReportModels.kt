package com.example.balaghat_app.domain.model

import java.time.DayOfWeek

object ReportLimits {
    const val MAX_ATTACHMENTS_PER_REPORT = 20
    const val MAX_LOCATIONS_PER_REPORT = 10
}

enum class AttachmentKind {
    IMAGE,
    FILE
}

data class ReportType(
    val id: Long = 0L,
    val name: String,
    val color: Long? = null
)

data class ReportSource(
    val id: Long = 0L,
    val name: String,
    val color: Long? = null
)

data class ReportLocation(
    val id: Long = 0L,
    val reportId: Long = 0L,
    val latitude: Double,
    val longitude: Double,
    val name: String? = null
)

data class ReportAttachment(
    val id: Long = 0L,
    val reportId: Long = 0L,
    val filePath: String,
    val kind: AttachmentKind,
    val displayName: String? = null,
    val sizeBytes: Long? = null
) {
    fun resolvedDisplayName(): String =
        displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: java.io.File(filePath).name
}

data class Report(
    val id: Long = 0L,
    val typeId: Long,
    val sourceId: Long? = null,
    val title: String,
    val description: String,
    val reportDate: Long,
    val deletedAt: Long? = null
) {
    fun displayTitle(fallback: String): String =
        title.trim().ifBlank {
            description.lineSequence().firstOrNull()?.trim()?.take(60).orEmpty()
        }.ifBlank { fallback }

    fun resolveTitle(
        untitledFallback: String,
        mode: UntitledDisplayMode
    ): String? {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isNotEmpty()) return trimmedTitle
        return when (mode) {
            UntitledDisplayMode.HIDE_TITLE -> {
                if (description.isBlank()) untitledFallback else null
            }
            UntitledDisplayMode.SHOW_FALLBACK_LABEL -> untitledFallback
            UntitledDisplayMode.FIRST_LINE_PREVIEW -> {
                description.lineSequence().firstOrNull()?.trim()?.take(60)
                    ?.takeIf { it.isNotEmpty() } ?: untitledFallback
            }
        }
    }
}

data class ReportWithDetails(
    val report: Report,
    val type: ReportType,
    val source: ReportSource? = null,
    val locations: List<ReportLocation>,
    val attachments: List<ReportAttachment>
)

data class ReportFilter(
    val query: String = "",
    val typeId: Long? = null,
    val sourceId: Long? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val onlyWithoutLocation: Boolean = false,
    val showAllDates: Boolean = false
) {
    val isActive: Boolean
        get() = query.isNotBlank() ||
            typeId != null ||
            sourceId != null ||
            startDateMillis != null ||
            endDateMillis != null ||
            onlyWithoutLocation ||
            showAllDates

    val isGlobalList: Boolean
        get() = showAllDates ||
            query.isNotBlank() ||
            startDateMillis != null ||
            endDateMillis != null ||
            onlyWithoutLocation
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val tag: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: ARABIC
    }
}

enum class AppLockMode {
    DISABLED,
    BIOMETRIC_ONLY,
    PASSWORD_ONLY,
    BIOMETRIC_AND_PASSWORD
}

enum class AutoLockTimeout(val durationMillis: Long) {
    IMMEDIATE(0L),
    ONE_MINUTE(60_000L),
    FIVE_MINUTES(300_000L),
    FIFTEEN_MINUTES(900_000L)
}

enum class UntitledDisplayMode {
    HIDE_TITLE,
    SHOW_FALLBACK_LABEL,
    FIRST_LINE_PREVIEW
}

enum class InsertTimeFormat {
    NUMERIC_24H,
    NUMERIC_12H,
    TEXTUAL
}

enum class InsertDateFormat {
    NUMERIC,
    TEXTUAL_SHORT,
    TEXTUAL_FULL
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ARABIC,
    val weekStartDay: DayOfWeek = DayOfWeek.SATURDAY,
    val appLockMode: AppLockMode = AppLockMode.DISABLED,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val hasPassword: Boolean = false,
    val untitledDisplayMode: UntitledDisplayMode = UntitledDisplayMode.HIDE_TITLE,
    val insertTimeFormat: InsertTimeFormat = InsertTimeFormat.NUMERIC_24H,
    val insertDateFormat: InsertDateFormat = InsertDateFormat.NUMERIC
)

enum class StatsPeriod {
    TODAY,
    WEEK,
    MONTH,
    YEAR,
    CUSTOM
}

data class TypeCount(
    val type: ReportType,
    val count: Int
)

data class SourceCount(
    val source: ReportSource?,
    val count: Int
)

data class PeriodBarPoint(
    val label: String,
    val count: Int,
    val startMillis: Long,
    val endMillis: Long
)

data class StatisticsData(
    val totalReports: Int,
    val monthReports: Int,
    val reportsWithoutLocation: Int,
    val typeBreakdown: List<TypeCount>,
    val sourceBreakdown: List<SourceCount> = emptyList(),
    val trendPoints: List<PeriodBarPoint>,
    val recentReports: List<ReportWithDetails>
)
