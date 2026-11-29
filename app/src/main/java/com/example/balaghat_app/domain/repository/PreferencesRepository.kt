package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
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
}
