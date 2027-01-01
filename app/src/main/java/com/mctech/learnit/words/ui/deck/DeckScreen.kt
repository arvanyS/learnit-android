package com.mctech.learnit.words.ui.deck

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.BarTab
import com.mctech.learnit.ui.common.BottomBar
import com.mctech.learnit.ui.common.CalendarModeToggle
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.ui.boxes.BoxesTab
import com.mctech.learnit.words.ui.calendar.CalendarTab
import com.mctech.learnit.words.ui.calendar.CalendarViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeckViewModel(repo: LeitnerRepository, savedState: SavedStateHandle) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])
    val deck: StateFlow<DeckEntity?> = repo.observeDeck(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { repo.markDeckOpened(deckId) }
    }
}

@Composable
fun DeckScreen(
    onBack: () -> Unit,
    onReview: (box: Int) -> Unit,
    onAddWords: () -> Unit,
    onOpenBox: (box: Int) -> Unit,
) {
    val vm = appViewModel { c -> DeckViewModel(c.repository, createSavedStateHandle()) }
    val deck by vm.deck.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Same instance as the calendar tab
    val calendarVm = appViewModel { c -> CalendarViewModel(c.repository, c.settings, createSavedStateHandle()) }
    val calendarMode by calendarVm.mode.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AppTopBar(title = deck?.name.orEmpty(), onBack = onBack, emoji = deck?.emoji) {
                AnimatedVisibility(
                    visible = tab == 0,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                ) {
                    calendarMode?.let { CalendarModeToggle(it, calendarVm::setMode, Modifier.padding(end = 12.dp)) }
                }
            }
        },
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
        bottomBar = {
            BottomBar(
                left = BarTab(Icons.Rounded.CalendarMonth, "Calendar"),
                right = BarTab(Icons.Rounded.Inventory2, "Boxes"),
                rightSelected = tab == 1,
                onSelect = { tab = if (it) 1 else 0 },
                onAdd = onAddWords,
            )
        },
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.padding(padding).fillMaxSize(),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(300)) { dir * it / 5 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { -dir * it / 5 } + fadeOut(tween(180)))
            },
            label = "deckTab",
        ) { t ->
            if (t == 0) CalendarTab(onReview = onReview) else BoxesTab(onOpenBox = onOpenBox)
        }
    }
}
