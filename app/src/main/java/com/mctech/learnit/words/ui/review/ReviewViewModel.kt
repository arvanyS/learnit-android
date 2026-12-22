package com.mctech.learnit.words.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.data.SettingsRepository
import com.mctech.learnit.words.data.CardEntity
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.AnswerChecker
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.Leitner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/** One card's result. */
data class CardAnswer(
    val correct: Boolean,
    /** Typed text; "" = don't know. */
    val typed: String,
    /** Accepted with a typo. */
    val almost: Boolean = false,
    /** User overrode a wrong. */
    val overridden: Boolean = false,
)

data class ReviewUiState(
    val loading: Boolean = true,
    val deckName: String = "",
    val box: Int = 1,
    val boxCount: Int = Leitner.DEFAULT_BOX_COUNT,
    val cards: List<CardEntity> = emptyList(),
    /** True = ask the word. */
    val reversed: List<Boolean> = emptyList(),
    /** null = unanswered. */
    val results: List<CardAnswer?> = emptyList(),
    val index: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val canUndo: Boolean = false,
) {
    val finished: Boolean get() = !loading && cards.isNotEmpty() && index >= cards.size
}

private data class UndoEntry(val index: Int, val original: CardEntity, val correct: Boolean)

class ReviewViewModel(
    private val repo: LeitnerRepository,
    settings: SettingsRepository,
    /** Survives screen close. */
    private val appScope: CoroutineScope,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])
    private val box: Int = checkNotNull(savedState["box"])
    private val today = DayClock.today()
    private val writeLock = Mutex()
    private val undoStack = ArrayDeque<UndoEntry>()

    private val _state = MutableStateFlow(ReviewUiState(box = box))
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    val autoAdvance: StateFlow<Boolean> = settings.settings.map { it.autoAdvance }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        viewModelScope.launch {
            val deck = repo.getDeck(deckId)
            val cards = if (deck == null) emptyList() else repo.getDueCards(deckId, box, today)
            _state.value = ReviewUiState(
                loading = false,
                deckName = deck?.let { "${it.emoji} ${it.name}" }.orEmpty(),
                box = box,
                boxCount = deck?.boxCount ?: Leitner.DEFAULT_BOX_COUNT,
                cards = cards,
                reversed = cards.map { !it.oneWay && Random.nextBoolean() },
                results = List(cards.size) { null },
            )
        }
    }

    /** Check answer; true if accepted. */
    fun submit(typed: String): Boolean {
        val s = _state.value
        val card = s.cards.getOrNull(s.index) ?: return false
        if (typed.isBlank()) return false
        val expected = if (s.reversed.getOrElse(s.index) { false }) card.front else card.back
        val verdict = AnswerChecker.check(typed, expected)
        val correct = verdict != AnswerChecker.Verdict.WRONG
        record(CardAnswer(correct = correct, typed = typed.trim(), almost = verdict == AnswerChecker.Verdict.ALMOST))
        return correct
    }

    fun dontKnow() {
        record(CardAnswer(correct = false, typed = ""))
    }

    /** User says it was right. */
    fun overrideToCorrect() {
        val s = _state.value
        val answer = s.results.getOrNull(s.index) ?: return
        if (answer.correct || undoStack.lastOrNull()?.index != s.index) return
        undo()
        record(answer.copy(correct = true, overridden = true))
    }

    private fun record(answer: CardAnswer) {
        val s = _state.value
        if (s.loading || s.index >= s.cards.size || s.results[s.index] != null) return
        val card = s.cards[s.index]
        undoStack.addLast(UndoEntry(s.index, card, answer.correct))
        _state.value = s.copy(
            results = s.results.toMutableList().also { it[s.index] = answer },
            correct = s.correct + if (answer.correct) 1 else 0,
            wrong = s.wrong + if (answer.correct) 0 else 1,
            canUndo = true,
        )
        appScope.launch { writeLock.withLock { repo.applyAnswer(deckId, card, answer.correct, today) } }
    }

    fun next() {
        val s = _state.value
        if (s.index >= s.cards.size || s.results[s.index] == null) return
        _state.value = s.copy(index = s.index + 1)
    }

    fun undo() {
        val entry = undoStack.removeLastOrNull() ?: return
        val s = _state.value
        _state.value = s.copy(
            index = entry.index,
            results = s.results.toMutableList().also { it[entry.index] = null },
            correct = s.correct - if (entry.correct) 1 else 0,
            wrong = s.wrong - if (entry.correct) 0 else 1,
            canUndo = undoStack.isNotEmpty(),
        )
        appScope.launch { writeLock.withLock { repo.revertAnswer(entry.original, entry.correct, today) } }
    }
}
