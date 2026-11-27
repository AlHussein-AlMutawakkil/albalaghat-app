package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

interface PreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setWeekStartDay(day: DayOfWeek)
}
