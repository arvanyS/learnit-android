package com.mctech.learnit.knowledges.data

import android.content.Context
import com.mctech.learnit.reminder.ReminderConfig
import com.mctech.learnit.ui.common.CalendarMode
import com.mctech.learnit.ui.theme.Palette
import java.time.LocalDate
import kotlinx.serialization.json.Json

/** SharedPreferences store. */
class Repository(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun load(): AppData {
        val today = LocalDate.now().toString()
        val raw = prefs.getString(KEY, null) ?: return fresh(today)
        val decoded = decode(raw)
        if (decoded == null) {
            // Keep unreadable data aside.
            prefs.edit().putString(KEY_CORRUPT, raw).apply()
            return fresh(today)
        }
        return migrate(decoded, today, fallbackCategories = null)
    }

    fun save(data: AppData) {
        prefs.edit().putString(KEY, encode(data)).apply()
    }

    fun encode(data: AppData): String = json.encodeToString(AppData.serializer(), data)

    fun decode(raw: String): AppData? =
        runCatching { json.decodeFromString(AppData.serializer(), raw) }.getOrNull()

    /** Upgrades older data. */
    fun migrate(d: AppData, today: String, fallbackCategories: List<Category>?): AppData {
        var data = d
        if (data.categories.isEmpty() && data.version < AppData.CURRENT_VERSION) {
            data = if (!fallbackCategories.isNullOrEmpty()) {
                data.copy(categories = fallbackCategories, seq = maxOf(data.seq, fallbackCategories.maxOf { it.id }))
            } else {
                withDefaultCategories(data)
            }
        }
        if (data.trackSince == null) data = data.copy(trackSince = today)
        data = withCategoryColorsAssigned(data)
        return data.withCategoryDefaults().copy(version = AppData.CURRENT_VERSION)
    }

    /** Colors colorless categories. */
    private fun withCategoryColorsAssigned(d: AppData): AppData {
        if (d.categories.none { it.color == 0L }) return d
        val taken = d.categories.map { it.color }.filter { it != 0L }.toMutableSet()
        var next = 0
        fun freePalette(): Long {
            val free = Palette.colors.firstOrNull { it !in taken }
            if (free != null) return free
            return Palette.colors[next++ % Palette.colors.size]
        }
        val cats = d.categories.map { c ->
            if (c.color != 0L) return@map c
            val itemColors = d.sets.filter { it.categoryId == c.id }.map { it.color } +
                d.manualReviews.filter { it.categoryId == c.id }.map { it.color }
            val favorite = itemColors.groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }
                .map { it.key }
                .firstOrNull { it != 0L && it !in taken }
            val color = favorite ?: freePalette()
            taken += color
            c.copy(color = color)
        }
        return d.copy(categories = cats)
    }

    private fun fresh(today: String): AppData = withDefaultCategories(AppData(trackSince = today))

    private fun withDefaultCategories(d: AppData): AppData {
        var seq = d.seq
        val cats = DEFAULT_CATEGORIES.mapIndexed { i, (emoji, name) ->
            Category(++seq, name, emoji, Palette.colors[i % Palette.colors.size])
        }
        return d.copy(categories = cats, seq = seq)
    }

    fun loadSettings(): AppSettings = AppSettings(
        reminder = ReminderConfig(
            on = prefs.getBoolean(S_REMINDER, false),
            hour = prefs.getInt(S_HOUR, 20),
            minute = prefs.getInt(S_MINUTE, 0),
        ),
        dayLayout = enumPref(S_LAYOUT, DayLayout.CARDS),
        libraryLayout = enumPref(S_LIB_LAYOUT, DayLayout.CARDS)
            .let { if (it == DayLayout.FOCUS) DayLayout.CARDS else it },
        hideDone = prefs.getBoolean(S_HIDE_DONE, false),
        collapsed = prefs.getStringSet(S_COLLAPSED, null)?.toSet() ?: emptySet(),
        tab = enumPref(S_TAB, HomeTab.CALENDAR),
        calendarMode = enumPref(S_MODE, CalendarMode.DAY),
        calendarFilter = idPref(S_FILTER),
        libFilter = idPref(S_LIB_FILTER),
        libStatus = enumPref(S_LIB_STATUS, LibStatus.ALL),
        libSort = enumPref(S_LIB_SORT, LibSort.NEXT),
    )

    private inline fun <reified T : Enum<T>> enumPref(key: String, default: T): T {
        val name = prefs.getString(key, null)
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private fun idPref(key: String): Int? = prefs.getInt(key, NO_ID).takeIf { it != NO_ID }

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putBoolean(S_REMINDER, s.reminder.on)
            .putInt(S_HOUR, s.reminder.hour)
            .putInt(S_MINUTE, s.reminder.minute)
            .putString(S_LAYOUT, s.dayLayout.name)
            .putString(S_LIB_LAYOUT, s.libraryLayout.name)
            .putBoolean(S_HIDE_DONE, s.hideDone)
            .putStringSet(S_COLLAPSED, s.collapsed.toSet())
            .putString(S_TAB, s.tab.name)
            .putString(S_MODE, s.calendarMode.name)
            .putInt(S_FILTER, s.calendarFilter ?: NO_ID)
            .putInt(S_LIB_FILTER, s.libFilter ?: NO_ID)
            .putString(S_LIB_STATUS, s.libStatus.name)
            .putString(S_LIB_SORT, s.libSort.name)
            .apply()
    }

    companion object {
        private const val PREFS = "knowledges"
        private const val KEY = "app_data"
        private const val KEY_CORRUPT = "app_data_unreadable"
        private const val S_REMINDER = "s_reminder"
        private const val S_HOUR = "s_hour"
        private const val S_MINUTE = "s_minute"
        private const val S_LAYOUT = "s_layout"
        private const val S_HIDE_DONE = "s_hide_done"
        private const val S_LIB_LAYOUT = "s_lib_layout"
        private const val S_COLLAPSED = "s_collapsed"
        private const val S_TAB = "s_tab"
        private const val S_MODE = "s_mode"
        private const val S_FILTER = "s_filter"
        private const val S_LIB_FILTER = "s_lib_filter"
        private const val S_LIB_STATUS = "s_lib_status"
        private const val S_LIB_SORT = "s_lib_sort"
        private const val NO_ID = -1
    }
}
