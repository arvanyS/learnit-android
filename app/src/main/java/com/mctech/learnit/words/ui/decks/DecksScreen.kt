package com.mctech.learnit.words.ui.decks

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.EmptyState
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.ui.common.SettingsButton
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.common.rememberPressScale
import com.mctech.learnit.ui.common.scaleBy
import com.mctech.learnit.ui.theme.deckColor
import com.mctech.learnit.ui.theme.deckGradient
import com.mctech.learnit.words.data.DeckWithStats
import com.mctech.learnit.words.ui.components.BoxPill

private sealed interface EditorTarget {
    data object New : EditorTarget
    data class Edit(val item: DeckWithStats) : EditorTarget
}

@Composable
fun DecksScreen(
    onBack: () -> Unit,
    onOpenDeck: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val vm = appViewModel { c -> DecksViewModel(c.repository) }
    val decks by vm.decks.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    var toDelete by remember { mutableStateOf<DeckWithStats?>(null) }

    Scaffold(
        topBar = {
            AppTopBar(title = "Words", onBack = onBack, icon = Icons.Rounded.Translate) {
                SettingsButton(onOpenSettings)
            }
        },
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = EditorTarget.New },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New deck") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        val list = decks
        when {
            list == null -> Box(Modifier.fillMaxSize())
            list.isEmpty() -> EmptyState(
                emoji = "🌍",
                title = "Add your first language or topic",
                message = "Create a deck such as English, then add words and review them box by box.",
                modifier = Modifier.padding(padding),
                actionLabel = "Create a deck",
                onAction = { editor = EditorTarget.New },
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "header") {
                    Text(
                        "Your languages & topics",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                }
                items(list, key = { it.deck.id }) { item ->
                    DeckCard(
                        item = item,
                        onClick = { onOpenDeck(item.deck.id) },
                        onEdit = { editor = EditorTarget.Edit(item) },
                        onDelete = { toDelete = item },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    fun colorsExcept(id: Long?) = decks.orEmpty().filter { it.deck.id != id }.map { deckColor(it.deck.colorIndex) }
    when (val target = editor) {
        null -> Unit
        EditorTarget.New -> DeckEditorDialog(
            item = null,
            usedColors = colorsExcept(null),
            onDismiss = { editor = null },
            onSave = { name, emoji, color, boxes -> vm.createDeck(name, emoji, color, boxes); editor = null },
        )
        is EditorTarget.Edit -> DeckEditorDialog(
            item = target.item,
            usedColors = colorsExcept(target.item.deck.id),
            onDismiss = { editor = null },
            onDelete = { toDelete = target.item },
            onSave = { name, emoji, color, boxes ->
                vm.updateDeck(target.item.deck, name, emoji, color, boxes)
                editor = null
            },
        )
    }

    toDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete “${item.deck.name}”?") },
            text = { Text("All ${item.totalCards} words and their progress will be removed. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteDeck(item.deck.id); toDelete = null; editor = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DeckCard(
    item: DeckWithStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gradient = deckGradient(item.deck.colorIndex)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    var menu by remember { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxWidth()
            .scaleBy(scale)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 18.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) { Text(item.deck.emoji, fontSize = 28.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.deck.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.topDueBox > 0) {
                        Spacer(Modifier.width(8.dp))
                        BoxPill(item.topDueBox)
                    }
                }
                Text(
                    "${item.totalCards} ${if (item.totalCards == 1) "word" else "words"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = Color.White)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menu = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                ThinProgressBar(
                    fraction = if (item.totalCards == 0) 0f else item.learnedCards.toFloat() / item.totalCards,
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
            }
            Spacer(Modifier.width(14.dp))
            Surface(shape = CircleShape, color = Color.White) {
                Text(
                    text = if (item.dueCards > 0) "${item.dueCards} due today" else if (item.totalCards == 0) "Empty" else "✓ All done",
                    style = MaterialTheme.typography.labelLarge,
                    color = gradient.first(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
