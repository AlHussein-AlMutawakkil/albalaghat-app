package com.example.balaghat_app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.repository.PreferencesRepository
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

        AppPreferences(
            themeMode = themeMode,
            language = language,
            weekStartDay = weekStartDay,
            untitledDisplayMode = untitledDisplayMode,
            insertTimeFormat = insertTimeFormat,
            insertDateFormat = insertDateFormat,
            coordinateExtractionMode = coordinateExtractionMode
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
}
