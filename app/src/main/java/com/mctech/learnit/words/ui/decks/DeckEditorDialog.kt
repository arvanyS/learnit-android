package com.mctech.learnit.words.ui.decks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.ui.theme.DeckGradients
import com.mctech.learnit.words.data.DeckEntity

private data class Suggestion(val emoji: String, val name: String)

private val Suggestions = listOf(
    Suggestion("🇬🇧", "English"), Suggestion("🇩🇪", "German"), Suggestion("🇫🇷", "French"),
    Suggestion("🇪🇸", "Spanish"), Suggestion("🇮🇹", "Italian"), Suggestion("🇷🇺", "Russian"),
    Suggestion("🇯🇵", "Japanese"), Suggestion("🇨🇳", "Chinese"), Suggestion("🇰🇷", "Korean"),
    Suggestion("🇸🇦", "Arabic"), Suggestion("🇵🇹", "Portuguese"), Suggestion("🩺", "Medicine"),
    Suggestion("⚖️", "Law"), Suggestion("💻", "Programming"),
)

private val Emojis = listOf(
    "📚", "🇬🇧", "🇺🇸", "🇩🇪", "🇫🇷", "🇪🇸", "🇮🇹", "🇷🇺", "🇯🇵", "🇨🇳", "🇰🇷", "🇸🇦", "🇵🇹",
    "🇹🇷", "🇳🇱", "🇬🇷", "🌍", "🧠", "🩺", "⚖️", "💻", "🧪", "🎵", "🎨", "✈️", "💼", "📐", "🏛️",
)

/** Create or edit a deck. */
@Composable
fun DeckEditorDialog(
    deck: DeckEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, colorIndex: Int) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(deck?.name ?: "") }
    var emoji by rememberSaveable { mutableStateOf(deck?.emoji ?: "📚") }
    var color by rememberSaveable { mutableIntStateOf(deck?.colorIndex ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (deck == null) "New language or topic" else "Edit deck") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (deck == null) {
                    Text("Quick pick", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Suggestions) { s ->
                            SuggestionChip(
                                onClick = { name = s.name; emoji = s.emoji },
                                label = { Text("${s.emoji}  ${s.name}") },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Emojis) { e ->
                        val selected = e == emoji
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 22.sp) }
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(DeckGradients) { i, g ->
                        val selected = i == color
                        val scale by animateFloatAsState(if (selected) 1.12f else 1f, label = "colorScale")
                        Box(
                            Modifier
                                .size(34.dp)
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                .clip(CircleShape)
                                .background(Brush.linearGradient(g))
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { color = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White,
                                modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), emoji, color) },
            ) { Text(if (deck == null) "Create" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
