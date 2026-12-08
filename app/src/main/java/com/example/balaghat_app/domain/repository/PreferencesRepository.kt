package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoBackupFrequency
import com.example.balaghat_app.domain.model.AutoBackupStatus
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.SavedShareTemplate
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

interface PreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setWeekStartDay(day: DayOfWeek)
    suspend fun setUntitledDisplayMode(mode: UntitledDisplayMode)
    suspend fun setInsertTimeFormat(format: InsertTimeFormat)
    suspend fun setInsertDateFormat(format: InsertDateFormat)
    suspend fun setCoordinateExtractionMode(mode: AutoCoordinateExtractionMode)
    suspend fun setShareTemplateConfig(
        reportTemplate: String,
        locationTemplate: String,
        locationsSeparator: String
    )
    suspend fun setLocationTemplateConfig(
        locationTemplate: String,
        locationsSeparator: String
    )
    suspend fun setActiveShareTemplateId(templateId: String)
    suspend fun saveShareTemplate(template: SavedShareTemplate)
    suspend fun deleteShareTemplate(templateId: String)
    suspend fun resetDefaultTemplates()
    suspend fun setShowPostSavePreview(enabled: Boolean)
    suspend fun recordLastBackup(
        timestampMillis: Long,
        reportCount: Int,
        sizeBytes: Long,
        fingerprint: String? = null
    )
    suspend fun setAutoBackupEnabled(enabled: Boolean)
    suspend fun setAutoBackupFrequency(frequency: AutoBackupFrequency)
    suspend fun setAutoBackupRetentionCount(count: Int)
    suspend fun setAutoBackupFolder(uriString: String?, label: String?)
    suspend fun setAutoBackupIncludeAttachments(include: Boolean)
    suspend fun setAutoBackupEncryptedPassword(encodedPassword: String?)
    suspend fun recordAutoBackupStatus(
        timestampMillis: Long,
        status: AutoBackupStatus,
        fingerprint: String? = null
    )
    suspend fun applyRestoredPreferences(
        themeMode: ThemeMode,
        language: AppLanguage,
        weekStartDay: DayOfWeek,
        untitledDisplayMode: UntitledDisplayMode,
        insertTimeFormat: InsertTimeFormat,
        insertDateFormat: InsertDateFormat,
        coordinateExtractionMode: AutoCoordinateExtractionMode,
        shareTemplate: String? = null,
        shareLocationTemplate: String? = null,
        shareLocationsSeparator: String? = null,
        customShareTemplates: List<SavedShareTemplate>? = null,
        activeShareTemplateId: String? = null,
        showPostSavePreview: Boolean? = null
    )
}
