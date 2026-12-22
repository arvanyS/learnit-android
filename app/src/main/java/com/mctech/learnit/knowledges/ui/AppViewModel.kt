package com.mctech.learnit.knowledges.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.mctech.learnit.knowledges.data.AppData
import com.mctech.learnit.knowledges.data.AppSettings
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.DayLayout
import com.mctech.learnit.knowledges.data.ItemKind
import com.mctech.learnit.knowledges.data.ManualReview
import com.mctech.learnit.knowledges.data.NO_CATEGORY_COLOR
import com.mctech.learnit.knowledges.data.RichText
import com.mctech.learnit.knowledges.data.TextMark
import com.mctech.learnit.knowledges.data.withCategoryDefaults
import com.mctech.learnit.knowledges.data.PastCycle
import com.mctech.learnit.knowledges.data.RESULT_FAIL
import com.mctech.learnit.knowledges.data.RESULT_OK
import com.mctech.learnit.knowledges.data.Repository
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.data.Status
import com.mctech.learnit.knowledges.data.StudySet
import com.mctech.learnit.knowledges.reminder.Reminders
import com.mctech.learnit.ui.common.CalendarMode
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class HomeTab { CALENDAR, LIBRARY }
enum class LibStatus { ALL, DUE, LEARNING, MASTERED, RESTARTED }
enum class LibSort { NEXT, NAME, PROGRESS, NEWEST }

sealed interface Screen {
    data object Home : Screen
    data class Editor(val target: EditorTarget) : Screen
}

sealed interface EditorTarget {
    data class New(val date: LocalDate, val manual: Boolean = false) : EditorTarget
    data class EditSet(val id: Int) : EditorTarget
    data class EditManual(val id: Int) : EditorTarget
}

data class DetailRef(val manual: Boolean, val id: Int)

data class UiMessage(val text: String, val undo: (() -> Unit)? = null)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)

    var data by mutableStateOf(repo.load())
        private set
    var index by mutableStateOf(Schedule.buildIndex(data))
        private set
    var settings by mutableStateOf(repo.loadSettings())
        private set
    var today by mutableStateOf(LocalDate.now())
        private set

    val backStack = mutableStateListOf<Screen>(Screen.Home)
    val screen: Screen get() = backStack.last()
    var tab by mutableStateOf(HomeTab.CALENDAR)
    var mode by mutableStateOf(CalendarMode.DAY)
    var selectedDay by mutableStateOf(today)
    var month by mutableStateOf(YearMonth.from(today))
    /** Calendar category filter. */
    var filter by mutableStateOf<Int?>(null)
    var search by mutableStateOf("")
    var searchOpen by mutableStateOf(false)
    /** Library filters. */
    var libFilter by mutableStateOf<Int?>(null)
    var libStatus by mutableStateOf(LibStatus.ALL)
    var libSort by mutableStateOf(LibSort.NEXT)
    var detail by mutableStateOf<DetailRef?>(null)

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    init {
        repo.save(data) // save migration
        Reminders.schedule(app, settings)
    }

    fun toast(text: String) = say(text)

    private fun say(text: String, undo: (() -> Unit)? = null) {
        _messages.tryEmit(UiMessage(text, undo))
    }

    private fun commit(raw: AppData) {
        val d = raw.withCategoryDefaults()
        data = d
        index = Schedule.buildIndex(d)
        repo.save(d)
    }

    fun refreshToday() {
        val now = LocalDate.now()
        if (now != today) {
            if (selectedDay == today) selectedDay = now
            today = now
        }
    }

    fun push(s: Screen) {
        detail = null
        backStack.add(s)
    }

    fun pop(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun goToToday() {
        selectedDay = today
        month = YearMonth.from(today)
    }

    fun openDay(d: LocalDate) {
        selectedDay = d
        mode = CalendarMode.DAY
        tab = HomeTab.CALENDAR
    }

    fun selectInMonth(d: LocalDate) {
        selectedDay = d
        val ym = YearMonth.from(d)
        if (ym != month) month = ym
    }

    fun shiftMonth(delta: Int) {
        val m = month.plusMonths(delta.toLong())
        month = m
        selectedDay = if (YearMonth.from(today) == m) today else m.atDay(1)
    }

    fun openNew(manual: Boolean = false) {
        val d = if (tab == HomeTab.CALENDAR) selectedDay else today
        push(Screen.Editor(EditorTarget.New(d, manual)))
    }

    fun openEditor(ref: DetailRef) {
        push(Screen.Editor(if (ref.manual) EditorTarget.EditManual(ref.id) else EditorTarget.EditSet(ref.id)))
    }

    fun openDetail(item: DayItem) {
        detail = DetailRef(item.kind == ItemKind.MANUAL, item.setId)
    }

    fun matches(categoryId: Int?): Boolean = filter == null || filter == categoryId

    fun itemsFor(date: LocalDate): List<DayItem> =
        index[date].orEmpty().let { list -> if (filter == null) list else list.filter { it.categoryId == filter } }

    fun missed(): List<DayItem> =
        if (!settings.showMissed) emptyList()
        else Schedule.overdue(data, today).filter { matches(it.categoryId) }

    fun set(id: Int): StudySet? = data.sets.find { it.id == id }
    fun manual(id: Int): ManualReview? = data.manualReviews.find { it.id == id }
    fun category(id: Int?): Category? = id?.let { cid -> data.categories.find { it.id == cid } }

    /** Item color for a category. */
    fun colorFor(categoryId: Int?): Long =
        category(categoryId)?.color?.takeIf { it != 0L } ?: NO_CATEGORY_COLOR

    /** Free color for a new category. */
    fun nextCategoryColor(): Long {
        val used = data.categories.map { it.color }.toSet()
        return Palette.colors.firstOrNull { it !in used } ?: Palette.colors[data.categories.size % Palette.colors.size]
    }

    fun usage(categoryId: Int): Int =
        data.sets.count { it.categoryId == categoryId } + data.manualReviews.count { it.categoryId == categoryId }

    /** Marks remembered or forgotten. */
    fun mark(item: DayItem, ok: Boolean, quiet: Boolean = false) {
        if (item.date.isAfter(today)) {
            say("You can review this ${Dates.distance(item.date, today)}.")
            return
        }
        if (item.kind == ItemKind.MANUAL) {
            val r = manual(item.setId) ?: return
            val target = if (ok) RESULT_OK else RESULT_FAIL
            replaceManual(r.copy(result = if (r.result == target) 0 else target))
            return
        }
        val set = set(item.setId) ?: return
        val key = item.date.toString()

        if (!item.current) {
            val last = set.pastCycles.lastOrNull()
            val isRestartPoint = item.status == Status.FAILED && last != null && last.end == key
            if (!isRestartPoint) {
                say("That review belongs to an earlier round.")
                return
            }
            val cs = set.currentStart
            if (set.results.keys.any { it > cs }) {
                say("Can't change it — reviews of the new round are already marked.")
                return
            }
            val restored = set.copy(
                pastCycles = set.pastCycles.dropLast(1),
                cycleStart = last.start,
                results = set.results - key,
            )
            if (ok) {
                replaceSet(restored.copy(results = restored.results + (key to RESULT_OK)))
                say("Changed to remembered — the round continues.")
            } else {
                replaceSet(restored)
                say("Restart undone.")
            }
            return
        }

        if (ok || item.kind == ItemKind.LEARN) {
            var res = if (set.results[key] == RESULT_OK) set.results - key else set.results + (key to RESULT_OK)
            if (res[key] == RESULT_OK && item.kind == ItemKind.REVIEW) {
                // Also settle older open reviews.
                val since = Schedule.parse(data.trackSince) ?: today
                Schedule.marks(set)
                    .filter {
                        it.current && it.kind == ItemKind.REVIEW && it.status == Status.PENDING &&
                            it.date.isBefore(item.date) && !it.date.isBefore(since)
                    }
                    .forEach { res = res + (it.date.toString() to RESULT_OK) }
            }
            replaceSet(set.copy(results = res))
            if (res[key] == RESULT_OK && item.isLastReview) {
                say("🏆 “${set.name}” mastered — all ${item.steps} reviews done!")
            }
            return
        }

        // Forgot: start over today.
        val restarted = set.copy(
            pastCycles = set.pastCycles + PastCycle(set.currentStart, key),
            cycleStart = today.toString(),
            results = set.results + (key to RESULT_FAIL),
        )
        replaceSet(restarted)
        if (!quiet) say("“${set.name}” starts over — next review tomorrow.", undo = { replaceSet(set) })
    }

    /** Start a set over today. */
    fun restartSet(id: Int) {
        val set = set(id) ?: return
        val cs = Schedule.parse(set.currentStart) ?: return
        if (!cs.isBefore(today)) {
            say("This set already starts ${Dates.distance(cs, today)}.")
            return
        }
        val restarted = set.copy(
            pastCycles = set.pastCycles + PastCycle(set.currentStart, today.minusDays(1).toString()),
            cycleStart = today.toString(),
        )
        replaceSet(restarted)
        say("“${set.name}” restarted from today.", undo = { replaceSet(set) })
    }

    private fun replaceSet(s: StudySet) {
        commit(data.copy(sets = data.sets.map { if (it.id == s.id) s else it }))
    }

    private fun replaceManual(r: ManualReview) {
        commit(data.copy(manualReviews = data.manualReviews.map { if (it.id == r.id) r else it }))
    }

    /** Category's default review count. */
    fun categoryReviews(categoryId: Int?): Int = category(categoryId)?.reviews ?: Schedule.DEFAULT_REVIEWS

    fun saveSet(
        id: Int?,
        name: String,
        date: LocalDate,
        categoryId: Int?,
        details: String,
        marks: List<TextMark>,
        ownReviews: Int? = null,
    ) {
        val n = name.trim()
        val (det, dm) = RichText.trim(details, marks)
        val color = colorFor(categoryId)
        if (id == null) {
            val newId = data.seq + 1
            commit(
                data.copy(
                    sets = data.sets + StudySet(newId, n, color, date.toString(), categoryId, det, dm,
                        ownReviews = ownReviews),
                    seq = newId,
                )
            )
            say("“$n” added — first review ${Dates.relative(date.plusDays(1), today).lowercase()}.")
        } else {
            val old = set(id) ?: return
            val updated = if (old.date != date.toString()) {
                old.copy(
                    name = n, color = color, categoryId = categoryId, details = det, detailsMarks = dm,
                    ownReviews = ownReviews, date = date.toString(), cycleStart = null, pastCycles = emptyList(), results = emptyMap(),
                )
            } else {
                old.copy(name = n, color = color, categoryId = categoryId, details = det, detailsMarks = dm,
                    ownReviews = ownReviews)
            }
            replaceSet(updated)
        }
    }

    fun saveManual(id: Int?, name: String, date: LocalDate, categoryId: Int?, details: String, marks: List<TextMark>) {
        val n = name.trim()
        val (det, dm) = RichText.trim(details, marks)
        val color = colorFor(categoryId)
        if (id == null) {
            val newId = data.seq + 1
            commit(
                data.copy(
                    manualReviews = data.manualReviews + ManualReview(newId, n, color, date.toString(), categoryId,
                        det, dm),
                    seq = newId,
                )
            )
            say("One-off review “$n” added.")
        } else {
            val old = manual(id) ?: return
            val dateChanged = old.date != date.toString()
            replaceManual(
                old.copy(
                    name = n, color = color, date = date.toString(), categoryId = categoryId, details = det,
                    detailsMarks = dm, result = if (dateChanged) 0 else old.result,
                )
            )
        }
    }

    fun deleteSet(id: Int) {
        val s = set(id) ?: return
        if (detail == DetailRef(false, id)) detail = null
        commit(data.copy(sets = data.sets.filterNot { it.id == id }))
        say("“${s.name}” deleted.", undo = { commit(data.copy(sets = (data.sets + s).sortedBy { it.id })) })
    }

    fun deleteManual(id: Int) {
        val r = manual(id) ?: return
        if (detail == DetailRef(true, id)) detail = null
        commit(data.copy(manualReviews = data.manualReviews.filterNot { it.id == id }))
        say("“${r.name}” deleted.",
            undo = { commit(data.copy(manualReviews = (data.manualReviews + r).sortedBy { it.id })) })
    }

    /** Create or update; returns id. */
    fun saveCategory(id: Int?, name: String, emoji: String, color: Long, reviews: Int): Int {
        val n = name.trim()
        val e = emoji.trim().ifEmpty { "🏷️" }
        return if (id == null) {
            val newId = data.seq + 1
            commit(data.copy(categories = data.categories + Category(newId, n, e, color, Schedule.clampReviews(reviews)),
                seq = newId))
            newId
        } else {
            commit(data.copy(categories = data.categories.map { if (it.id == id) it.copy(name = n,
                emoji = e, color = color, reviews = Schedule.clampReviews(reviews)) else it }))
            id
        }
    }

    fun deleteCategory(id: Int) {
        if (filter == id) filter = null
        if (libFilter == id) libFilter = null
        commit(
            data.copy(
                categories = data.categories.filterNot { it.id == id },
                sets = data.sets.map { if (it.categoryId == id) it.copy(categoryId = null) else it },
                manualReviews = data.manualReviews.map { if (it.categoryId == id) it.copy(categoryId = null) else it },
            )
        )
    }

    fun moveCategory(id: Int, delta: Int) {
        val list = data.categories.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        val tmp = list[i]; list[i] = list[j]; list[j] = tmp
        commit(data.copy(categories = list))
    }

    fun updateSettings(s: AppSettings) {
        val old = settings
        settings = s
        repo.saveSettings(s)
        if (old.reminderOn != s.reminderOn || old.reminderHour != s.reminderHour ||
            old.reminderMinute != s.reminderMinute
        ) {
            Reminders.schedule(getApplication(), s)
        }
    }

    fun setLayout(l: DayLayout) {
        if (l != settings.dayLayout) updateSettings(settings.copy(dayLayout = l))
    }

    fun setLibraryLayout(l: DayLayout) {
        if (l != settings.libraryLayout) updateSettings(settings.copy(libraryLayout = l))
    }

    fun toggleHideDone() = updateSettings(settings.copy(hideDone = !settings.hideDone))

    fun isCollapsed(key: String): Boolean = key in settings.collapsed

    fun toggleCollapsed(key: String) {
        val c = settings.collapsed
        updateSettings(settings.copy(collapsed = if (key in c) c - key else c + key))
    }

    /** Toggles folding all groups. */
    fun toggleCollapseAll(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val c = settings.collapsed
        updateSettings(settings.copy(collapsed = if (keys.all { it in c }) c - keys.toSet() else c + keys))
    }

    /** Undo to a snapshot. */
    fun restore(snapshot: AppData) {
        if (snapshot !== data) commit(snapshot)
    }

    fun exportJson(): String = repo.encode(data)

    /** Checks for a non-empty backup. */
    fun canImportJson(raw: String): Boolean {
        val d = repo.decode(raw) ?: return false
        return !(d.sets.isEmpty() && d.manualReviews.isEmpty() && d.categories.isEmpty() && d.seq == 0)
    }

    fun importJson(raw: String): Boolean {
        if (!canImportJson(raw)) return false
        val d = repo.decode(raw) ?: return false
        val migrated = repo.migrate(d, today.toString(), fallbackCategories = data.categories)
        val maxId = (migrated.sets.map { it.id } + migrated.manualReviews.map { it.id } +
            migrated.categories.map { it.id } + migrated.seq).maxOrNull() ?: 0
        filter = null
        libFilter = null
        detail = null
        commit(migrated.copy(seq = maxId))
        return true
    }
}
