package com.mctech.learnit.words.ui.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.ui.common.CalendarMode
import com.mctech.learnit.ui.common.CalendarText
import com.mctech.learnit.ui.common.GridCell
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.data.ReviewStatEntity
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.DueBox
import com.mctech.learnit.words.domain.DueIndex
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class CalendarUiState(
    val today: Long,
    val mode: CalendarMode,
    val selectedDay: Long,
    val month: YearMonth,
    val dayBoxes: List<DueBox>,
    val selectedStat: ReviewStatEntity?,
    val cells: List<GridCell>,
    val totalActive: Int,
)

private data class Selection(val mode: CalendarMode, val day: Long?, val month: YearMonth?)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val repo: LeitnerRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])

    private val selection = MutableStateFlow(Selection(CalendarMode.DAY, null, null))
    private val today: StateFlow<Long> = DayClock.todayFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DayClock.today())

    private val index = combine(repo.observeDeck(deckId).filterNotNull(), repo.observeBoxDue(deckId)) { deck, due ->
        DueIndex.build(deck.startDay, due)
    }.flowOn(Dispatchers.Default)

    private val visibleMonth = combine(selection, today) { sel, t ->
        sel.month ?: YearMonth.from(LocalDate.ofEpochDay(sel.day ?: t))
    }

    private val stats = visibleMonth.flatMapLatest { ym ->
        val start = CalendarText.gridStart(ym).toEpochDay()
        repo.observeStats(deckId, start, start + 41)
    }

    val state: StateFlow<CalendarUiState?> = combine(index, today, selection, visibleMonth,
        stats) { idx, t, sel, ym, st ->
        val selected = sel.day ?: t
        val statMap = st.associateBy { it.day }
        val start = CalendarText.gridStart(ym)
        val cells = (0 until 42).map { i ->
            val date = start.plusDays(i.toLong())
            val day = date.toEpochDay()
            val stat = statMap[day]
            val boxes = idx.dueBoxesOn(day, t)
            val reviewed = stat != null && stat.correct + stat.wrong > 0
            GridCell(
                date = date,
                inMonth = date.month == ym.month && date.year == ym.year,
                dots = boxes.map { boxColor(it.box) },
                check = if (boxes.isEmpty() && reviewed) CorrectGreen else null,
            )
        }
        CalendarUiState(
            today = t,
            mode = sel.mode,
            selectedDay = selected,
            month = ym,
            dayBoxes = idx.dueBoxesOn(selected, t),
            selectedStat = statMap[selected],
            cells = cells,
            totalActive = idx.totalActive,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Mode for the top bar toggle. */
    val mode: StateFlow<CalendarMode> = selection.map { it.mode }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, CalendarMode.DAY)

    fun setMode(mode: CalendarMode) {
        selection.value = selection.value.copy(mode = mode)
    }

    fun selectDay(day: Long) {
        val month = YearMonth.from(LocalDate.ofEpochDay(day))
        selection.value = selection.value.copy(day = if (day == today.value) null else day, month = month)
    }

    fun shiftDay(delta: Int) {
        val current = selection.value.day ?: today.value
        selectDay(current + delta)
    }

    fun shiftMonth(delta: Int) {
        val t = today.value
        val current = selection.value.month ?: YearMonth.from(LocalDate.ofEpochDay(selection.value.day ?: t))
        val next = current.plusMonths(delta.toLong())
        val todayMonth = YearMonth.from(LocalDate.ofEpochDay(t))
        val day = if (next == todayMonth) null else next.atDay(1).toEpochDay()
        selection.value = selection.value.copy(day = day, month = next)
    }

    fun goToToday() {
        selection.value = selection.value.copy(day = null, month = null)
    }
}
