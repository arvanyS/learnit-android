package com.mctech.learnit.words.ui.boxes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.DueIndex
import com.mctech.learnit.words.domain.Leitner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BoxInfo(
    val box: Int,
    val count: Int,
    val due: Int,
    val nextReview: Long?,
)

data class BoxesUiState(
    val today: Long,
    val boxCount: Int,
    val boxes: List<BoxInfo>,
    val learned: Int,
    val total: Int,
    val maxCount: Int,
)

class BoxesViewModel(
    private val repo: LeitnerRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val state: StateFlow<BoxesUiState?> = combine(
        repo.observeDeck(deckId).filterNotNull(),
        repo.observeBoxDue(deckId),
        repo.observeBoxCounts(deckId),
        DayClock.todayFlow(),
    ) { deck, due, counts, today ->
        val index = DueIndex.build(deck.startDay, due)
        val learned = counts.firstOrNull { it.box == Leitner.LEARNED }?.count ?: 0
        val boxes = (1..deck.boxCount).map { box ->
            val count = index.countIn(box)
            val dueNow = index.dueOn(box, today)
            val next = when {
                count == 0 -> null
                dueNow > 0 -> today
                else -> index.minDue(box)?.let { Leitner.nextScheduledOnOrAfter(box, it, deck.startDay) }
            }
            BoxInfo(box, count, dueNow, next)
        }
        BoxesUiState(
            today = today,
            boxCount = deck.boxCount,
            boxes = boxes,
            learned = learned,
            total = index.totalActive + learned,
            maxCount = maxOf(1, boxes.maxOfOrNull { it.count } ?: 1, learned),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun addBox() {
        viewModelScope.launch { repo.addBox(deckId) }
    }

    fun removeBox() {
        viewModelScope.launch {
            if (!repo.removeBox(deckId)) messageChannel.send("Only an empty last box can be removed")
        }
    }
}
