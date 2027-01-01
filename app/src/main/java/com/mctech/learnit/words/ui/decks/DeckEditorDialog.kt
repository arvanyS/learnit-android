package com.mctech.learnit.words.ui.decks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.mctech.learnit.ui.common.CountStepper
import com.mctech.learnit.ui.common.EditorLabel
import com.mctech.learnit.ui.common.GroupEditorDialog
import com.mctech.learnit.ui.common.GroupEditorState
import com.mctech.learnit.ui.theme.DeckSwatches
import com.mctech.learnit.ui.theme.deckColor
import com.mctech.learnit.ui.theme.storedDeckColor
import com.mctech.learnit.words.data.DeckWithStats
import com.mctech.learnit.words.domain.Leitner

private data class Suggestion(val emoji: String, val name: String)

private val Suggestions = listOf(
    Suggestion("🇬🇧", "English"), Suggestion("🇩🇪", "German"), Suggestion("🇫🇷", "French"),
    Suggestion("🇪🇸", "Spanish"), Suggestion("🇮🇹", "Italian"), Suggestion("🇷🇺", "Russian"),
    Suggestion("🇯🇵", "Japanese"), Suggestion("🇨🇳", "Chinese"), Suggestion("🇰🇷", "Korean"),
    Suggestion("🇸🇦", "Arabic"), Suggestion("🇵🇹", "Portuguese"), Suggestion("🩺", "Medicine"),
    Suggestion("⚖️", "Law"), Suggestion("💻", "Programming"),
)

private val DeckEmojis = listOf(
    "📚", "🇬🇧", "🇺🇸", "🇩🇪", "🇫🇷", "🇪🇸", "🇮🇹", "🇷🇺", "🇯🇵", "🇨🇳", "🇰🇷", "🇸🇦", "🇵🇹",
    "🇹🇷", "🇳🇱", "🇬🇷", "🌍", "🧠", "🩺", "⚖️", "💻", "🧪", "🎵", "🎨", "✈️", "💼", "📐", "🏛️",
)

/** Create, edit or delete a deck. */
@Composable
fun DeckEditorDialog(
    item: DeckWithStats?,
    usedColors: List<Long>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (name: String, emoji: String, colorIndex: Int, boxCount: Int) -> Unit,
) {
    val deck = item?.deck
    val state = remember {
        GroupEditorState(
            name = deck?.name.orEmpty(),
            emoji = deck?.emoji ?: "📚",
            color = deck?.let { deckColor(it.colorIndex) }
                ?: DeckSwatches.firstOrNull { it !in usedColors } ?: DeckSwatches.first(),
        )
    }
    var boxes by remember { mutableIntStateOf(deck?.boxCount ?: Leitner.DEFAULT_BOX_COUNT) }
    val minBoxes = maxOf(1, item?.topUsedBox ?: 1)

    GroupEditorDialog(
        title = if (deck == null) "New language or topic" else "Edit deck",
        state = state,
        emojis = DeckEmojis,
        swatches = DeckSwatches,
        usedColors = usedColors,
        namePlaceholder = "e.g. English",
        colorLabel = "Color · shown on the deck card",
        onDismiss = onDismiss,
        onSave = {
            onSave(state.name.trim(), state.emoji.ifEmpty { "📚" }, storedDeckColor(state.color), boxes)
        },
        saveLabel = if (deck == null) "Create" else "Save",
        onDelete = onDelete,
        header = {
            if (deck == null) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EditorLabel("Quick pick")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Suggestions) { s ->
                        SuggestionChip(
                            onClick = { state.name = s.name; state.emoji = s.emoji },
                            label = { Text("${s.emoji}  ${s.name}") },
                        )
                    }
                }
            }
        },
        footer = {
            EditorLabel("Boxes · for words in this deck")
            CountStepper(
                count = boxes,
                range = minBoxes..Leitner.MAX_BOX_COUNT,
                hint = if (boxes == minBoxes && boxes > 1) "Box $boxes has words, so it can't be removed."
                else "Last box: ${Leitner.intervalLabel(boxes).lowercase()}. Up to ${Leitner.MAX_BOX_COUNT} boxes.",
                onChange = { boxes = it },
            )
        },
    )
}
