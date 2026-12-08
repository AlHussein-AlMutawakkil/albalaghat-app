package com.example.balaghat_app.domain.model

import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import java.time.DayOfWeek

object ReportLimits {
    const val MAX_ATTACHMENTS_PER_REPORT = 20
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

data class ReportPrimarySource(
    val id: Long = 0L,
    val name: String,
    val color: Long? = null
)

data class ReportClassification(
    val id: Long = 0L,
    val name: String,
    val color: Long? = null
)

data class ReportLocation(
    val id: Long = 0L,
    val reportId: Long = 0L,
    val latitude: Double,
    val longitude: Double,
    val name: String? = null,
    val formatKind: CoordinateFormatKind = CoordinateFormatKind.DD,
    val formattedText: String? = null
) {
    fun resolvedCoordinateText(): String =
        formattedText?.trim()?.takeIf { it.isNotEmpty() }
            ?: CoordinatesUtils.formatByKind(latitude, longitude, formatKind)
}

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
    val typeId: Long? = null,
    val sourceId: Long? = null,
    val primarySourceId: Long? = null,
    val classificationId: Long? = null,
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
    val type: ReportType? = null,
    val source: ReportSource? = null,
    val primarySource: ReportPrimarySource? = null,
    val classification: ReportClassification? = null,
    val locations: List<ReportLocation>,
    val attachments: List<ReportAttachment>
)

data class ReportFilter(
    val query: String = "",
    val typeIds: Set<Long> = emptySet(),
    val sourceIds: Set<Long> = emptySet(),
    val primarySourceIds: Set<Long> = emptySet(),
    val classificationIds: Set<Long> = emptySet(),
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val onlyWithoutLocation: Boolean = false,
    val showAllDates: Boolean = false
) {
    val isActive: Boolean
        get() = query.isNotBlank() ||
            typeIds.isNotEmpty() ||
            sourceIds.isNotEmpty() ||
            primarySourceIds.isNotEmpty() ||
            classificationIds.isNotEmpty() ||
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

enum class LockCredentialType {
    PIN,
    PATTERN,
    PASSCODE
}

enum class AppLockMode {
    DISABLED,
    BIOMETRIC_ONLY,
    PIN_ONLY,
    BIOMETRIC_AND_PIN,
    PATTERN_ONLY,
    BIOMETRIC_AND_PATTERN,
    PASSCODE_ONLY,
    BOTH;

    fun credentialType(): LockCredentialType? = when (this) {
        PIN_ONLY, BIOMETRIC_AND_PIN -> LockCredentialType.PIN
        PATTERN_ONLY, BIOMETRIC_AND_PATTERN -> LockCredentialType.PATTERN
        PASSCODE_ONLY, BOTH -> LockCredentialType.PASSCODE
        DISABLED, BIOMETRIC_ONLY -> null
    }

    fun usesBiometric(): Boolean = when (this) {
        BIOMETRIC_ONLY, BIOMETRIC_AND_PIN, BIOMETRIC_AND_PATTERN, BOTH -> true
        DISABLED, PIN_ONLY, PATTERN_ONLY, PASSCODE_ONLY -> false
    }

    fun withBiometric(enabled: Boolean): AppLockMode = when (credentialType()) {
        LockCredentialType.PIN -> if (enabled) BIOMETRIC_AND_PIN else PIN_ONLY
        LockCredentialType.PATTERN -> if (enabled) BIOMETRIC_AND_PATTERN else PATTERN_ONLY
        LockCredentialType.PASSCODE -> if (enabled) BOTH else PASSCODE_ONLY
        null -> if (enabled && this == BIOMETRIC_ONLY) BIOMETRIC_ONLY else DISABLED
    }

    companion object {
        fun fromRaw(raw: String?): AppLockMode = when (raw) {
            "PASSWORD_ONLY" -> PASSCODE_ONLY
            "BIOMETRIC_AND_PASSWORD" -> BOTH
            else -> entries.firstOrNull { it.name == raw } ?: DISABLED
        }

        fun forCredential(type: LockCredentialType, withBiometric: Boolean): AppLockMode =
            when (type) {
                LockCredentialType.PIN -> if (withBiometric) BIOMETRIC_AND_PIN else PIN_ONLY
                LockCredentialType.PATTERN -> if (withBiometric) BIOMETRIC_AND_PATTERN else PATTERN_ONLY
                LockCredentialType.PASSCODE -> if (withBiometric) BOTH else PASSCODE_ONLY
            }
    }
}

enum class AutoLockTimeout(val durationMillis: Long) {
    IMMEDIATE(0L),
    ONE_MINUTE(60_000L),
    FIVE_MINUTES(300_000L);

    companion object {
        fun fromRaw(raw: String?): AutoLockTimeout = when (raw) {
            "FIFTEEN_MINUTES" -> FIVE_MINUTES
            else -> entries.firstOrNull { it.name == raw } ?: IMMEDIATE
        }
    }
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

enum class AutoCoordinateExtractionMode {
    MANUAL_ONLY,
    SUGGEST_CONFIRM,
    AUTO_ADD
}

enum class AutoBackupFrequency(val intervalHours: Long) {
    DAILY(24L),
    WEEKLY(168L)
}

enum class AutoBackupStatus {
    NONE,
    CREATED,
    SKIPPED_NO_CHANGES,
    FAILED,
    NO_PERMISSION
}

const val DEFAULT_SHARE_TEMPLATE_ID = "default"

data class SavedShareTemplate(
    val id: String,
    val name: String,
    val bodyTemplate: String,
    val isDefault: Boolean = false
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ARABIC,
    val weekStartDay: DayOfWeek = DayOfWeek.SATURDAY,
    val untitledDisplayMode: UntitledDisplayMode = UntitledDisplayMode.HIDE_TITLE,
    val insertTimeFormat: InsertTimeFormat = InsertTimeFormat.NUMERIC_24H,
    val insertDateFormat: InsertDateFormat = InsertDateFormat.NUMERIC,
    val coordinateExtractionMode: AutoCoordinateExtractionMode = AutoCoordinateExtractionMode.SUGGEST_CONFIRM,
    val shareTemplate: String = "",
    val shareLocationTemplate: String = "",
    val shareLocationsSeparator: String = "\n",
    val customShareTemplates: List<SavedShareTemplate> = emptyList(),
    val activeShareTemplateId: String = DEFAULT_SHARE_TEMPLATE_ID,
    val showPostSavePreview: Boolean = false,
    val lastBackupTimestampMillis: Long = 0L,
    val lastBackupReportCount: Int = 0,
    val lastBackupSizeBytes: Long = 0L,
    val lastBackupFingerprint: String? = null,
    val autoBackupEnabled: Boolean = false,
    val autoBackupFrequency: AutoBackupFrequency = AutoBackupFrequency.WEEKLY,
    val autoBackupRetentionCount: Int = 5,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderLabel: String? = null,
    val autoBackupIncludeAttachments: Boolean = true,
    val autoBackupEncryptedPassword: String? = null,
    val lastAutoBackupTimestampMillis: Long = 0L,
    val lastAutoBackupStatus: AutoBackupStatus = AutoBackupStatus.NONE
)

enum class StatsPeriod {
    TODAY,
    WEEK,
    MONTH,
    YEAR,
    CUSTOM
}

data class TypeCount(
    val type: ReportType?,
    val count: Int
)

data class SourceCount(
    val source: ReportSource?,
    val count: Int
)

data class PrimarySourceCount(
    val primarySource: ReportPrimarySource?,
    val count: Int
)

data class ClassificationCount(
    val classification: ReportClassification?,
    val count: Int
)

data class PeriodBarPoint(
    val label: String,
    val count: Int,
    val startMillis: Long,
    val endMillis: Long
)

data class UnextractedCoordinatesReportItem(
    val item: ReportWithDetails,
    val unextractedCount: Int
)

data class StatisticsData(
    val totalReports: Int,
    val monthReports: Int,
    val reportsWithoutLocation: Int,
    val typeBreakdown: List<TypeCount>,
    val sourceBreakdown: List<SourceCount> = emptyList(),
    val primarySourceBreakdown: List<PrimarySourceCount> = emptyList(),
    val classificationBreakdown: List<ClassificationCount> = emptyList(),
    val trendPoints: List<PeriodBarPoint>,
    val recentReports: List<ReportWithDetails>,
    val unextractedCoordinatesCount: Int = 0,
    val unextractedCoordinatesReports: List<UnextractedCoordinatesReportItem> = emptyList()
)
