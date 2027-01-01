package com.mctech.learnit.knowledges.data

import com.mctech.learnit.reminder.ReminderConfig
import com.mctech.learnit.ui.common.CalendarMode
import kotlinx.serialization.Serializable

/** Mark results. */
const val RESULT_OK = 1
const val RESULT_FAIL = -1
/** Unmarked past review, counted as remembered. */
const val RESULT_AUTO = 2

/** Item color without a category. */
const val NO_CATEGORY_COLOR: Long = 0xFF8C93A8

/** Learning set with reviews. */
@Serializable
data class StudySet(
    val id: Int,
    val name: String,
    val color: Long,
    /** Original learning day (ISO). */
    val date: String,
    val categoryId: Int? = null,
    val details: String = "",
    /** Formatting of [details]. */
    val detailsMarks: List<TextMark> = emptyList(),
    /** Own review count; null = category's. */
    val ownReviews: Int? = null,
    /** Effective review count. */
    val reviewCount: Int = Schedule.DEFAULT_REVIEWS,
    /** Current round start; null = date. */
    val cycleStart: String? = null,
    /** Closed rounds, oldest first. */
    val pastCycles: List<PastCycle> = emptyList(),
    /** ISO date -> result. */
    val results: Map<String, Int> = emptyMap(),
) {
    val currentStart: String get() = cycleStart ?: date
    val round: Int get() = pastCycles.size + 1
}

/** Closed round. */
@Serializable
data class PastCycle(val start: String, val end: String)

/** One-off review. */
@Serializable
data class ManualReview(
    val id: Int,
    val name: String,
    val color: Long,
    val date: String,
    val categoryId: Int? = null,
    val details: String = "",
    /** Formatting of [details]. */
    val detailsMarks: List<TextMark> = emptyList(),
    val result: Int = 0,
)

/** User category. */
@Serializable
data class Category(
    val id: Int,
    val name: String,
    val emoji: String,
    /** ARGB; 0 = unset. */
    val color: Long = 0L,
    /** Default review count. */
    val reviews: Int = Schedule.DEFAULT_REVIEWS,
)

/** All data; backup format. */
@Serializable
data class AppData(
    val version: Int = CURRENT_VERSION,
    val sets: List<StudySet> = emptyList(),
    val manualReviews: List<ManualReview> = emptyList(),
    val categories: List<Category> = emptyList(),
    val seq: Int = 0,
    /** Missed tracking start. */
    val trackSince: String? = null,
) {
    companion object {
        const val CURRENT_VERSION = 3
    }
}

/** True if another item has this name. */
fun AppData.isNameTaken(name: String, exceptId: Int?): Boolean {
    val n = name.trim()
    return sets.any { it.id != exceptId && it.name.trim().equals(n, ignoreCase = true) } ||
        manualReviews.any { it.id != exceptId && it.name.trim().equals(n, ignoreCase = true) }
}

/** Applies category color and reviews. */
fun AppData.withCategoryDefaults(): AppData {
    val byId = categories.associateBy { it.id }
    fun colorOf(cat: Int?): Long = cat?.let { byId[it]?.color }?.takeIf { it != 0L } ?: NO_CATEGORY_COLOR
    fun reviewsOf(s: StudySet): Int = Schedule.clampReviews(
        s.ownReviews ?: s.categoryId?.let { byId[it]?.reviews } ?: Schedule.DEFAULT_REVIEWS
    )
    val needsFix = sets.any { it.color != colorOf(it.categoryId) || it.reviewCount != reviewsOf(it) } ||
        manualReviews.any { it.color != colorOf(it.categoryId) }
    if (!needsFix) return this
    return copy(
        sets = sets.map {
            val c = colorOf(it.categoryId)
            val r = reviewsOf(it)
            if (it.color == c && it.reviewCount == r) it else it.copy(color = c, reviewCount = r)
        },
        manualReviews = manualReviews.map { val c = colorOf(it.categoryId); if (it.color == c) it else it.copy(color = c) },
    )
}

val DEFAULT_CATEGORIES: List<Pair<String, String>> = listOf(
    "🌍" to "Languages",
    "➗" to "Math",
    "🔬" to "Science",
    "🎨" to "Hobbies",
    "💼" to "Work",
)

/** Day layout. */
enum class DayLayout { CARDS, COMPACT, GRID, FOCUS }

enum class HomeTab { CALENDAR, LIBRARY }
enum class LibStatus { ALL, DUE, LEARNING, MASTERED, RESTARTED }
enum class LibSort { NEXT, NAME, PROGRESS, NEWEST }

data class AppSettings(
    val reminder: ReminderConfig = ReminderConfig(),
    val dayLayout: DayLayout = DayLayout.CARDS,
    /** Library layout (no Focus). */
    val libraryLayout: DayLayout = DayLayout.CARDS,
    /** Hide marked items. */
    val hideDone: Boolean = false,
    /** Folded group keys. */
    val collapsed: Set<String> = emptySet(),
    val tab: HomeTab = HomeTab.CALENDAR,
    val calendarMode: CalendarMode = CalendarMode.DAY,
    /** Calendar category filter. */
    val calendarFilter: Int? = null,
    /** Library filters. */
    val libFilter: Int? = null,
    val libStatus: LibStatus = LibStatus.ALL,
    val libSort: LibSort = LibSort.NEXT,
)
