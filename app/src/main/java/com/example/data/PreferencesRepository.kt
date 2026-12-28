package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "arabeyti_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val STARTUP_SOUND_ENABLED = booleanPreferencesKey("startup_sound_enabled")
        val ACTIVE_CAR_ID = intPreferencesKey("active_car_id")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val saved = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(saved) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
    }

    val remindersEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.REMINDERS_ENABLED] ?: true
    }

    val reminderDaysBefore: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.REMINDER_DAYS_BEFORE] ?: 14
    }

    val startupSoundEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.STARTUP_SOUND_ENABLED] ?: true
    }

    val activeCarId: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CAR_ID] ?: 1
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setReminderDaysBefore(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_DAYS_BEFORE] = days.coerceIn(1, 60) }
    }

    suspend fun setStartupSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STARTUP_SOUND_ENABLED] = enabled }
    }

    suspend fun setActiveCarId(carId: Int) {
        context.dataStore.edit { it[Keys.ACTIVE_CAR_ID] = carId.coerceAtLeast(1) }
    }

    suspend fun areRemindersEnabledOnce(): Boolean {
        return remindersEnabled.first()
    }

    suspend fun getReminderDaysBeforeOnce(): Int {
        return reminderDaysBefore.first()
    }

    suspend fun getActiveCarIdOnce(): Int {
        return activeCarId.first()
    }
}
