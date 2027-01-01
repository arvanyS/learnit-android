package com.mctech.learnit.words.ui.decks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.DeckWithStats
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.DayClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DecksViewModel(private val repo: LeitnerRepository) : ViewModel() {
    val decks: StateFlow<List<DeckWithStats>?> = DayClock.todayFlow()
        .flatMapLatest { repo.observeDecks(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun createDeck(name: String, emoji: String, colorIndex: Int, boxCount: Int) {
        viewModelScope.launch { repo.createDeck(name, emoji, colorIndex, boxCount) }
    }

    fun updateDeck(deck: DeckEntity, name: String, emoji: String, colorIndex: Int, boxCount: Int) {
        viewModelScope.launch {
            repo.updateDeck(deck.copy(name = name, emoji = emoji, colorIndex = colorIndex, boxCount = boxCount))
        }
    }

    fun deleteDeck(id: Long) {
        viewModelScope.launch { repo.deleteDeck(id) }
    }
}
