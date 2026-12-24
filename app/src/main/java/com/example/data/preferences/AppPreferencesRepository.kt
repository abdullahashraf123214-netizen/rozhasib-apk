package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "rozhisab_prefs")

data class LocalPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val easyMode: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val termsAccepted: Boolean = false,
    val termsVersion: String = "",
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMillis: Long = 0L
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val EASY_MODE = booleanPreferencesKey("easy_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val TERMS_VERSION = stringPreferencesKey("terms_version")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
    }

    val preferencesFlow: Flow<LocalPreferences> = context.applicationContext.appDataStore.data.map { prefs ->
        LocalPreferences(
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            easyMode = prefs[Keys.EASY_MODE] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            termsVersion = prefs[Keys.TERMS_VERSION] ?: "",
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLockoutUntilMillis = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.appDataStore.edit { it[Keys.THEME_MODE] = mode.storageValue }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.applicationContext.appDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setEasyMode(enabled: Boolean) {
        context.applicationContext.appDataStore.edit { it[Keys.EASY_MODE] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.applicationContext.appDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setTermsAccepted(accepted: Boolean, version: String = AppConstants.CURRENT_TERMS_VERSION) {
        context.applicationContext.appDataStore.edit {
            it[Keys.TERMS_ACCEPTED] = accepted
            it[Keys.TERMS_VERSION] = if (accepted) version else ""
        }
    }

    suspend fun savePinHash(hashBase64: String, saltBase64: String) {
        context.applicationContext.appDataStore.edit {
            it[Keys.PIN_ENABLED] = true
            it[Keys.PIN_HASH] = hashBase64
            it[Keys.PIN_SALT] = saltBase64
            it[Keys.PIN_FAILED_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun clearPin() {
        context.applicationContext.appDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
            it[Keys.PIN_FAILED_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordPinFailure(attempts: Int, lockoutUntilMillis: Long) {
        context.applicationContext.appDataStore.edit {
            it[Keys.PIN_FAILED_ATTEMPTS] = attempts
            it[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntilMillis
        }
    }

    suspend fun resetPinFailures() {
        context.applicationContext.appDataStore.edit {
            it[Keys.PIN_FAILED_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    /**
     * Clears private session/lock data on logout while keeping non-sensitive UI choices
     * (language, theme, easy mode) and onboarding flag so the logged-out screen stays comfortable.
     */
    suspend fun clearSessionDataOnLogout() {
        context.applicationContext.appDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
            it[Keys.PIN_FAILED_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    /**
     * Full local wipe on permanent account deletion.
     */
    suspend fun clearAllLocalData() {
        context.applicationContext.appDataStore.edit { it.clear() }
    }
}
