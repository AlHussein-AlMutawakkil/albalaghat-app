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
import com.example.balaghat_app.domain.model.ThemeMode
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

        AppPreferences(
            themeMode = themeMode,
            language = language,
            weekStartDay = weekStartDay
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
}
