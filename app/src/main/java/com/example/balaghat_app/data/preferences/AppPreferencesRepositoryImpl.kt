package com.example.balaghat_app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoBackupFrequency
import com.example.balaghat_app.domain.model.AutoBackupStatus
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.DEFAULT_SHARE_TEMPLATE_ID
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.SavedShareTemplate
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "balaghat_preferences"
)

@Singleton
class AppPreferencesRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : PreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val WEEK_START_DAY = intPreferencesKey("week_start_day")
        val UNTITLED_DISPLAY_MODE = stringPreferencesKey("untitled_display_mode")
        val INSERT_TIME_FORMAT = stringPreferencesKey("insert_time_format")
        val INSERT_DATE_FORMAT = stringPreferencesKey("insert_date_format")
        val COORDINATE_EXTRACTION_MODE = stringPreferencesKey("coordinate_extraction_mode")
        val SHARE_TEMPLATE = stringPreferencesKey("share_template")
        val SHARE_LOCATION_TEMPLATE = stringPreferencesKey("share_location_template")
        val SHARE_LOCATIONS_SEPARATOR = stringPreferencesKey("share_locations_separator")
        val CUSTOM_SHARE_TEMPLATES = stringPreferencesKey("custom_share_templates_json")
        val ACTIVE_SHARE_TEMPLATE_ID = stringPreferencesKey("active_share_template_id")
        val SHOW_POST_SAVE_PREVIEW = booleanPreferencesKey("show_post_save_preview")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp_millis")
        val LAST_BACKUP_REPORT_COUNT = intPreferencesKey("last_backup_report_count")
        val LAST_BACKUP_SIZE_BYTES = longPreferencesKey("last_backup_size_bytes")
        val LAST_BACKUP_FINGERPRINT = stringPreferencesKey("last_backup_fingerprint")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val AUTO_BACKUP_RETENTION_COUNT = intPreferencesKey("auto_backup_retention_count")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_FOLDER_LABEL = stringPreferencesKey("auto_backup_folder_label")
        val AUTO_BACKUP_INCLUDE_ATTACHMENTS = booleanPreferencesKey("auto_backup_include_attachments")
        val AUTO_BACKUP_ENCRYPTED_PASSWORD = stringPreferencesKey("auto_backup_encrypted_password")
        val LAST_AUTO_BACKUP_TIMESTAMP = longPreferencesKey("last_auto_backup_timestamp")
        val LAST_AUTO_BACKUP_STATUS = stringPreferencesKey("last_auto_backup_status")
    }

    override val preferences: Flow<AppPreferences> = context.appPreferencesDataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM

        val language = prefs[Keys.LANGUAGE]?.let { tag ->
            AppLanguage.fromTag(tag)
        } ?: AppLanguage.ARABIC

        val weekStartDay = prefs[Keys.WEEK_START_DAY]?.let { dayNum ->
            DayOfWeek.entries.firstOrNull { it.value == dayNum }
        } ?: DayOfWeek.SATURDAY

        val untitledDisplayMode = prefs[Keys.UNTITLED_DISPLAY_MODE]?.let { raw ->
            UntitledDisplayMode.entries.firstOrNull { it.name == raw }
        } ?: UntitledDisplayMode.HIDE_TITLE

        val insertTimeFormat = prefs[Keys.INSERT_TIME_FORMAT]?.let { raw ->
            InsertTimeFormat.entries.firstOrNull { it.name == raw }
        } ?: InsertTimeFormat.NUMERIC_24H

        val insertDateFormat = prefs[Keys.INSERT_DATE_FORMAT]?.let { raw ->
            InsertDateFormat.entries.firstOrNull { it.name == raw }
        } ?: InsertDateFormat.NUMERIC

        val coordinateExtractionMode = prefs[Keys.COORDINATE_EXTRACTION_MODE]?.let { raw ->
            AutoCoordinateExtractionMode.entries.firstOrNull { it.name == raw }
        } ?: AutoCoordinateExtractionMode.SUGGEST_CONFIRM

        val autoBackupFrequency = prefs[Keys.AUTO_BACKUP_FREQUENCY]?.let { raw ->
            AutoBackupFrequency.entries.firstOrNull { it.name == raw }
        } ?: AutoBackupFrequency.WEEKLY

        val lastAutoBackupStatus = prefs[Keys.LAST_AUTO_BACKUP_STATUS]?.let { raw ->
            AutoBackupStatus.entries.firstOrNull { it.name == raw }
        } ?: AutoBackupStatus.NONE

        AppPreferences(
            themeMode = themeMode,
            language = language,
            weekStartDay = weekStartDay,
            untitledDisplayMode = untitledDisplayMode,
            insertTimeFormat = insertTimeFormat,
            insertDateFormat = insertDateFormat,
            coordinateExtractionMode = coordinateExtractionMode,
            shareTemplate = prefs[Keys.SHARE_TEMPLATE] ?: "",
            shareLocationTemplate = prefs[Keys.SHARE_LOCATION_TEMPLATE] ?: "",
            shareLocationsSeparator = prefs[Keys.SHARE_LOCATIONS_SEPARATOR] ?: "\n",
            customShareTemplates = ReportTemplateFormatter.decodeTemplatesJson(
                prefs[Keys.CUSTOM_SHARE_TEMPLATES]
            ),
            activeShareTemplateId = prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID]
                ?.takeIf { it.isNotBlank() }
                ?: DEFAULT_SHARE_TEMPLATE_ID,
            showPostSavePreview = prefs[Keys.SHOW_POST_SAVE_PREVIEW] ?: false,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L,
            lastBackupReportCount = prefs[Keys.LAST_BACKUP_REPORT_COUNT] ?: 0,
            lastBackupSizeBytes = prefs[Keys.LAST_BACKUP_SIZE_BYTES] ?: 0L,
            lastBackupFingerprint = prefs[Keys.LAST_BACKUP_FINGERPRINT],
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupFrequency = autoBackupFrequency,
            autoBackupRetentionCount = (prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] ?: 5).coerceIn(1, 20),
            autoBackupFolderUri = prefs[Keys.AUTO_BACKUP_FOLDER_URI],
            autoBackupFolderLabel = prefs[Keys.AUTO_BACKUP_FOLDER_LABEL],
            autoBackupIncludeAttachments = prefs[Keys.AUTO_BACKUP_INCLUDE_ATTACHMENTS] ?: true,
            autoBackupEncryptedPassword = prefs[Keys.AUTO_BACKUP_ENCRYPTED_PASSWORD],
            lastAutoBackupTimestampMillis = prefs[Keys.LAST_AUTO_BACKUP_TIMESTAMP] ?: 0L,
            lastAutoBackupStatus = lastAutoBackupStatus
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.tag
        }
    }

    override suspend fun setWeekStartDay(day: DayOfWeek) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.WEEK_START_DAY] = day.value
        }
    }

    override suspend fun setUntitledDisplayMode(mode: UntitledDisplayMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.UNTITLED_DISPLAY_MODE] = mode.name
        }
    }

    override suspend fun setInsertTimeFormat(format: InsertTimeFormat) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.INSERT_TIME_FORMAT] = format.name
        }
    }

    override suspend fun setInsertDateFormat(format: InsertDateFormat) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.INSERT_DATE_FORMAT] = format.name
        }
    }

    override suspend fun setCoordinateExtractionMode(mode: AutoCoordinateExtractionMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.COORDINATE_EXTRACTION_MODE] = mode.name
        }
    }

    override suspend fun setShareTemplateConfig(
        reportTemplate: String,
        locationTemplate: String,
        locationsSeparator: String
    ) {
        context.appPreferencesDataStore.edit { prefs ->
            if (reportTemplate.isBlank()) {
                prefs.remove(Keys.SHARE_TEMPLATE)
            } else {
                prefs[Keys.SHARE_TEMPLATE] = reportTemplate
            }
            if (locationTemplate.isBlank()) {
                prefs.remove(Keys.SHARE_LOCATION_TEMPLATE)
            } else {
                prefs[Keys.SHARE_LOCATION_TEMPLATE] = locationTemplate
            }
            prefs[Keys.SHARE_LOCATIONS_SEPARATOR] = locationsSeparator
        }
    }

    override suspend fun setLocationTemplateConfig(
        locationTemplate: String,
        locationsSeparator: String
    ) {
        context.appPreferencesDataStore.edit { prefs ->
            if (locationTemplate.isBlank()) {
                prefs.remove(Keys.SHARE_LOCATION_TEMPLATE)
            } else {
                prefs[Keys.SHARE_LOCATION_TEMPLATE] = locationTemplate
            }
            prefs[Keys.SHARE_LOCATIONS_SEPARATOR] = locationsSeparator
        }
    }

    override suspend fun setActiveShareTemplateId(templateId: String) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] = templateId.ifBlank { DEFAULT_SHARE_TEMPLATE_ID }
        }
    }

    override suspend fun saveShareTemplate(template: SavedShareTemplate) {
        context.appPreferencesDataStore.edit { prefs ->
            if (template.isDefault || template.id == DEFAULT_SHARE_TEMPLATE_ID) {
                if (template.bodyTemplate.isBlank()) {
                    prefs.remove(Keys.SHARE_TEMPLATE)
                } else {
                    prefs[Keys.SHARE_TEMPLATE] = template.bodyTemplate
                }
            } else {
                val existing = ReportTemplateFormatter.decodeTemplatesJson(
                    prefs[Keys.CUSTOM_SHARE_TEMPLATES]
                ).toMutableList()
                val idx = existing.indexOfFirst { it.id == template.id }
                val normalized = template.copy(
                    name = template.name.trim(),
                    isDefault = false
                )
                if (idx >= 0) {
                    existing[idx] = normalized
                } else {
                    existing.add(normalized)
                    prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] = normalized.id
                }
                prefs[Keys.CUSTOM_SHARE_TEMPLATES] =
                    ReportTemplateFormatter.encodeTemplatesJson(existing)
            }
        }
    }

    override suspend fun deleteShareTemplate(templateId: String) {
        if (templateId == DEFAULT_SHARE_TEMPLATE_ID) return
        context.appPreferencesDataStore.edit { prefs ->
            val updated = ReportTemplateFormatter.decodeTemplatesJson(
                prefs[Keys.CUSTOM_SHARE_TEMPLATES]
            ).filterNot { it.id == templateId }
            if (updated.isEmpty()) {
                prefs.remove(Keys.CUSTOM_SHARE_TEMPLATES)
            } else {
                prefs[Keys.CUSTOM_SHARE_TEMPLATES] =
                    ReportTemplateFormatter.encodeTemplatesJson(updated)
            }
            if (prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] == templateId) {
                prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] = DEFAULT_SHARE_TEMPLATE_ID
            }
        }
    }

    override suspend fun resetDefaultTemplates() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.SHARE_TEMPLATE)
            prefs.remove(Keys.SHARE_LOCATION_TEMPLATE)
            prefs.remove(Keys.SHARE_LOCATIONS_SEPARATOR)
            prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] = DEFAULT_SHARE_TEMPLATE_ID
        }
    }

    override suspend fun setShowPostSavePreview(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHOW_POST_SAVE_PREVIEW] = enabled
        }
    }

    override suspend fun recordLastBackup(
        timestampMillis: Long,
        reportCount: Int,
        sizeBytes: Long,
        fingerprint: String?
    ) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = timestampMillis
            prefs[Keys.LAST_BACKUP_REPORT_COUNT] = reportCount
            prefs[Keys.LAST_BACKUP_SIZE_BYTES] = sizeBytes
            if (fingerprint != null) {
                prefs[Keys.LAST_BACKUP_FINGERPRINT] = fingerprint
            }
        }
    }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = enabled
        }
    }

    override suspend fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_FREQUENCY] = frequency.name
        }
    }

    override suspend fun setAutoBackupRetentionCount(count: Int) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] = count.coerceIn(1, 20)
        }
    }

    override suspend fun setAutoBackupFolder(uriString: String?, label: String?) {
        context.appPreferencesDataStore.edit { prefs ->
            if (uriString.isNullOrBlank()) {
                prefs.remove(Keys.AUTO_BACKUP_FOLDER_URI)
                prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
            } else {
                prefs[Keys.AUTO_BACKUP_FOLDER_URI] = uriString
                if (!label.isNullOrBlank()) {
                    prefs[Keys.AUTO_BACKUP_FOLDER_LABEL] = label
                } else {
                    prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
                }
            }
        }
    }

    override suspend fun setAutoBackupIncludeAttachments(include: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_INCLUDE_ATTACHMENTS] = include
        }
    }

    override suspend fun setAutoBackupEncryptedPassword(encodedPassword: String?) {
        context.appPreferencesDataStore.edit { prefs ->
            if (encodedPassword.isNullOrBlank()) {
                prefs.remove(Keys.AUTO_BACKUP_ENCRYPTED_PASSWORD)
            } else {
                prefs[Keys.AUTO_BACKUP_ENCRYPTED_PASSWORD] = encodedPassword
            }
        }
    }

    override suspend fun recordAutoBackupStatus(
        timestampMillis: Long,
        status: AutoBackupStatus,
        fingerprint: String?
    ) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.LAST_AUTO_BACKUP_TIMESTAMP] = timestampMillis
            prefs[Keys.LAST_AUTO_BACKUP_STATUS] = status.name
            if (fingerprint != null) {
                prefs[Keys.LAST_BACKUP_FINGERPRINT] = fingerprint
            }
        }
    }

    override suspend fun applyRestoredPreferences(
        themeMode: ThemeMode,
        language: AppLanguage,
        weekStartDay: DayOfWeek,
        untitledDisplayMode: UntitledDisplayMode,
        insertTimeFormat: InsertTimeFormat,
        insertDateFormat: InsertDateFormat,
        coordinateExtractionMode: AutoCoordinateExtractionMode,
        shareTemplate: String?,
        shareLocationTemplate: String?,
        shareLocationsSeparator: String?,
        customShareTemplates: List<SavedShareTemplate>?,
        activeShareTemplateId: String?,
        showPostSavePreview: Boolean?
    ) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.LANGUAGE] = language.tag
            prefs[Keys.WEEK_START_DAY] = weekStartDay.value
            prefs[Keys.UNTITLED_DISPLAY_MODE] = untitledDisplayMode.name
            prefs[Keys.INSERT_TIME_FORMAT] = insertTimeFormat.name
            prefs[Keys.INSERT_DATE_FORMAT] = insertDateFormat.name
            prefs[Keys.COORDINATE_EXTRACTION_MODE] = coordinateExtractionMode.name
            if (shareTemplate != null) {
                if (shareTemplate.isBlank()) prefs.remove(Keys.SHARE_TEMPLATE)
                else prefs[Keys.SHARE_TEMPLATE] = shareTemplate
            }
            if (shareLocationTemplate != null) {
                if (shareLocationTemplate.isBlank()) prefs.remove(Keys.SHARE_LOCATION_TEMPLATE)
                else prefs[Keys.SHARE_LOCATION_TEMPLATE] = shareLocationTemplate
            }
            if (shareLocationsSeparator != null) {
                prefs[Keys.SHARE_LOCATIONS_SEPARATOR] = shareLocationsSeparator
            }
            if (customShareTemplates != null) {
                if (customShareTemplates.isEmpty()) prefs.remove(Keys.CUSTOM_SHARE_TEMPLATES)
                else prefs[Keys.CUSTOM_SHARE_TEMPLATES] =
                    ReportTemplateFormatter.encodeTemplatesJson(customShareTemplates)
            }
            if (!activeShareTemplateId.isNullOrBlank()) {
                prefs[Keys.ACTIVE_SHARE_TEMPLATE_ID] = activeShareTemplateId
            }
            if (showPostSavePreview != null) {
                prefs[Keys.SHOW_POST_SAVE_PREVIEW] = showPostSavePreview
            }
        }
    }
}
