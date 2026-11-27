package com.example.balaghat_app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.DayOfWeek
import java.util.Base64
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
        val APP_LOCK_MODE = stringPreferencesKey("app_lock_mode")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val PASSWORD_HASH = stringPreferencesKey("app_lock_password_hash")
        val PASSWORD_SALT = stringPreferencesKey("app_lock_password_salt")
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

        val lockMode = prefs[Keys.APP_LOCK_MODE]?.let { raw ->
            AppLockMode.entries.firstOrNull { it.name == raw }
        } ?: AppLockMode.DISABLED

        val autoLockTimeout = prefs[Keys.AUTO_LOCK_TIMEOUT]?.let { raw ->
            AutoLockTimeout.entries.firstOrNull { it.name == raw }
        } ?: AutoLockTimeout.IMMEDIATE

        val hasPassword = !prefs[Keys.PASSWORD_HASH].isNullOrBlank()

        AppPreferences(
            themeMode = themeMode,
            language = language,
            weekStartDay = weekStartDay,
            appLockMode = lockMode,
            autoLockTimeout = autoLockTimeout,
            hasPassword = hasPassword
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

    override suspend fun setAppLockMode(mode: AppLockMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_MODE] = mode.name
        }
    }

    override suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_TIMEOUT] = timeout.name
        }
    }

    override suspend fun setPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltEncoded = Base64.getEncoder().encodeToString(salt)
        val hashEncoded = hashPassword(password, salt)
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_SALT] = saltEncoded
            prefs[Keys.PASSWORD_HASH] = hashEncoded
        }
    }

    override suspend fun verifyPassword(password: String): Boolean {
        val prefs = context.appPreferencesDataStore.data.first()
        val saltStr = prefs[Keys.PASSWORD_SALT] ?: return false
        val expectedHash = prefs[Keys.PASSWORD_HASH] ?: return false
        val salt = runCatching { Base64.getDecoder().decode(saltStr) }.getOrNull() ?: return false
        val actualHash = hashPassword(password, salt)
        return MessageDigest.isEqual(
            expectedHash.toByteArray(Charsets.UTF_8),
            actualHash.toByteArray(Charsets.UTF_8)
        )
    }

    override suspend fun clearPassword() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.PASSWORD_HASH)
            prefs.remove(Keys.PASSWORD_SALT)
            prefs[Keys.APP_LOCK_MODE] = AppLockMode.DISABLED.name
        }
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(hashed)
    }
}
