package com.mctech.learnit.words.ui.boxes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.EmptyState
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.words.data.CardEntity
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.DayClock
import com.mctech.learnit.words.domain.Leitner
import com.mctech.learnit.words.ui.components.BoxBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BoxDetailState(
    val deck: DeckEntity?,
    val cards: List<CardEntity>,
    val totalInBox: Int,
    val dueCount: Int,
    val today: Long,
    /** Higher due box blocking this one. */
    val blockedBy: Int?,
)

class BoxDetailViewModel(
    private val repo: LeitnerRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])
    val box: Int = checkNotNull(savedState["box"])
    private val query = MutableStateFlow("")

    val state: StateFlow<BoxDetailState?> = combine(
        repo.observeDeck(deckId),
        repo.observeCardsInBox(deckId, box),
        query,
        DayClock.todayFlow(),
        repo.observeBoxDue(deckId),
    ) { deck, cards, q, today, allDue ->
        // Highest due box first.
        val highestDue = allDue.filter { it.dueDay <= today }.maxOfOrNull { it.box }
        val filtered = if (q.isBlank()) cards else {
            val needle = q.trim()
            cards.filter { it.front.contains(needle, ignoreCase = true) || it.back.contains(needle, ignoreCase = true) }
        }
        BoxDetailState(
            deck = deck,
            cards = filtered,
            totalInBox = cards.size,
            dueCount = if (box == Leitner.LEARNED) 0 else cards.count { it.dueDay <= today },
            today = today,
            blockedBy = highestDue?.takeIf { box != Leitner.LEARNED && it > box },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(q: String) {
        query.value = q
    }

    fun update(card: CardEntity, front: String, back: String, oneWay: Boolean) {
        viewModelScope.launch { repo.updateCard(card.copy(front = front, back = back, oneWay = oneWay)) }
    }

    fun delete(card: CardEntity) {
        viewModelScope.launch { repo.deleteCard(card.id) }
    }

    fun deleteMany(ids: Set<Long>) {
        viewModelScope.launch { repo.deleteCards(ids) }
    }

    fun reset(card: CardEntity) {
        viewModelScope.launch { repo.resetCard(card) }
    }
}

private val IdSetSaver = listSaver<Set<Long>, Long>(save = { it.toList() }, restore = { it.toSet() })

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxDetailScreen(onBack: () -> Unit, onReview: (box: Int) -> Unit) {
    val vm = appViewModel { c -> BoxDetailViewModel(c.repository, createSavedStateHandle()) }
    val state by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<CardEntity?>(null) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable(stateSaver = IdSetSaver) { mutableStateOf(emptySet<Long>()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val snack = rememberSnack()

    LaunchedEffect(query) { vm.setQuery(query) }
    val s = state
    val due = s?.dueCount ?: 0
    val visibleIds = s?.cards?.map { it.id }.orEmpty()
    val allVisibleSelected = visibleIds.isNotEmpty() && selected.containsAll(visibleIds)

    fun exitSelection() {
        selecting = false
        selected = emptySet()
    }

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    // Exit selection when empty.
    LaunchedEffect(s?.totalInBox) {
        if (s != null && s.totalInBox == 0) exitSelection()
    }
    BackHandler(enabled = selecting) { exitSelection() }

    Scaffold(
        topBar = {
            AnimatedContent(
                targetState = selecting,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "topBar",
            ) { sel ->
                if (sel) {
                    TopAppBar(
                        title = {
                            AnimatedContent(targetState = selected.size, label = "count") { n ->
                                Text(if (n == 0) "Select words" else "$n selected", fontWeight = FontWeight.Bold)
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { exitSelection() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel selection")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    selected = if (allVisibleSelected) selected - visibleIds.toSet() else selected + visibleIds
                                },
                                enabled = visibleIds.isNotEmpty(),
                            ) {
                                Icon(
                                    if (allVisibleSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                                    contentDescription = if (allVisibleSelected) "Deselect all" else "Select all",
                                )
                            }
                            IconButton(onClick = { confirmBulkDelete = true }, enabled = selected.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete selected",
                                    tint = if (selected.isNotEmpty()) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                } else {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BoxBadge(vm.box, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(Leitner.boxName(vm.box), fontWeight = FontWeight.Bold)
                                    Text(
                                        buildString {
                                            if (vm.box != Leitner.LEARNED) append(Leitner.intervalLabel(vm.box)).append(" · ")
                                            val n = s?.totalInBox ?: 0
                                            append("$n ${if (n == 1) "word" else "words"}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back") }
                        },
                        actions = {
                            if ((s?.totalInBox ?: 0) > 0) {
                                IconButton(onClick = { selecting = true }) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = "Select words")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
        floatingActionButton = {
            AnimatedVisibility(visible = due > 0 && !selecting, enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()) {
                val blockedBy = s?.blockedBy
                ExtendedFloatingActionButton(
                    onClick = {
                        if (blockedBy == null) {
                            onReview(vm.box)
                        } else {
                            snack("Finish Box $blockedBy first")
                        }
                    },
                    icon = {
                        Icon(
                            if (blockedBy == null) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                            contentDescription = null,
                        )
                    },
                    text = { Text(if (blockedBy == null) "Review $due" else "After Box $blockedBy") },
                    containerColor = if (blockedBy == null) boxColor(vm.box) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (blockedBy == null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search words or meanings") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
            AnimatedVisibility(visible = !selecting && (s?.totalInBox ?: 0) > 0) {
                Text(
                    "Tip: long-press a word to select several and delete them together.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            when {
                s == null -> Unit
                s.totalInBox == 0 -> EmptyState(
                    emoji = if (vm.box == Leitner.LEARNED) "🏆" else "📭",
                    title = if (vm.box == Leitner.LEARNED) "Nothing learned yet" else "This box is empty",
                    message = if (vm.box == Leitner.LEARNED) {
                        "Words that pass the last box land here."
                    } else {
                        "Words move here when you answer them correctly in the previous box."
                    },
                )
                s.cards.isEmpty() -> EmptyState("🔍", "No matches", "Try another search.")
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(s.cards, key = { it.id }) { card ->
                        WordRow(
                            card = card,
                            isDue = vm.box != Leitner.LEARNED && card.dueDay <= s.today,
                            selecting = selecting,
                            selected = card.id in selected,
                            onClick = {
                                if (selecting) toggle(card.id) else editing = card
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!selecting) {
                                    selecting = true
                                    selected = setOf(card.id)
                                } else {
                                    toggle(card.id)
                                }
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    editing?.let { card ->
        EditWordDialog(
            card = card,
            canReset = vm.box != 1,
            onDismiss = { editing = null },
            onSave = { f, b, o -> vm.update(card, f, b, o); editing = null },
            onDelete = { vm.delete(card); editing = null },
            onReset = { vm.reset(card); editing = null },
        )
    }

    if (confirmBulkDelete) {
        val n = selected.size
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete $n ${if (n == 1) "word" else "words"}?") },
            text = { Text("The selected words and their progress will be removed permanently.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteMany(selected)
                        confirmBulkDelete = false
                        exitSelection()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmBulkDelete = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordRow(
    card: CardEntity,
    isDue: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
        label = "rowBg",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = selecting,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                Box(Modifier.padding(end = 12.dp)) {
                    AnimatedContent(
                        targetState = selected,
                        transitionSpec = { scaleIn() togetherWith scaleOut() },
                        label = "check",
                    ) { isSelected ->
                        Icon(
                            if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Selected" else "Not selected",
                            tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.front, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (card.oneWay) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.Lock, contentDescription = "One-way", tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    card.back,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (isDue) {
                    Text(
                        "Due",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(scheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                if (card.correctCount + card.wrongCount > 0) {
                    Text(
                        "✓${card.correctCount}  ✗${card.wrongCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditWordDialog(
    card: CardEntity,
    canReset: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit,
    onDelete: () -> Unit,
    onReset: () -> Unit,
) {
    var front by rememberSaveable(card.id) { mutableStateOf(card.front) }
    var back by rememberSaveable(card.id) { mutableStateOf(card.back) }
    var bothWays by rememberSaveable(card.id) { mutableStateOf(!card.oneWay) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit word") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Word") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Meaning") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { bothWays = !bothWays }
                        .padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Ask both ways", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (bothWays) "Word → meaning or meaning → word, at random"
                            else "Locked: always word → meaning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = bothWays, onCheckedChange = { bothWays = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (confirmDelete) "Tap to confirm" else "Delete")
                    }
                    if (canReset) {
                        TextButton(onClick = onReset) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To Box 1")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = front.isNotBlank() && back.isNotBlank(),
                onClick = { onSave(front.trim(), back.trim(), !bothWays) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
