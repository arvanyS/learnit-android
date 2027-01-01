package com.mctech.learnit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mctech.learnit.reminder.ReminderConfig
import com.mctech.learnit.ui.common.CalendarMode
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val autoAdvance: Boolean = true,
    val wordsCalendarMode: CalendarMode = CalendarMode.DAY,
    val wordsReminder: ReminderConfig = ReminderConfig(),
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
        val WORDS_MODE = stringPreferencesKey("words_calendar_mode")
        val WORDS_REMINDER = booleanPreferencesKey("words_reminder")
        val WORDS_HOUR = intPreferencesKey("words_reminder_hour")
        val WORDS_MINUTE = intPreferencesKey("words_reminder_minute")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            AppSettings(
                themeMode = p[Keys.THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: ThemeMode.SYSTEM,
                dynamicColor = p[Keys.DYNAMIC] ?: false,
                autoAdvance = p[Keys.AUTO_ADVANCE] ?: true,
                wordsCalendarMode = CalendarMode.entries.firstOrNull { it.name == p[Keys.WORDS_MODE] }
                    ?: CalendarMode.DAY,
                wordsReminder = ReminderConfig(
                    on = p[Keys.WORDS_REMINDER] ?: false,
                    hour = p[Keys.WORDS_HOUR] ?: 20,
                    minute = p[Keys.WORDS_MINUTE] ?: 0,
                ),
            )
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC] = enabled }
    }

    suspend fun setAutoAdvance(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ADVANCE] = enabled }
    }

    suspend fun setWordsCalendarMode(mode: CalendarMode) {
        context.dataStore.edit { it[Keys.WORDS_MODE] = mode.name }
    }

    suspend fun setWordsReminder(config: ReminderConfig) {
        context.dataStore.edit {
            it[Keys.WORDS_REMINDER] = config.on
            it[Keys.WORDS_HOUR] = config.hour
            it[Keys.WORDS_MINUTE] = config.minute
        }
    }
}
