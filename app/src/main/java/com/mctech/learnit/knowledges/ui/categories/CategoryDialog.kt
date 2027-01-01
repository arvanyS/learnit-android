package com.mctech.learnit.knowledges.ui.categories

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.ui.components.ReviewCountStepper
import com.mctech.learnit.ui.common.EditorLabel
import com.mctech.learnit.ui.common.GroupEditorDialog
import com.mctech.learnit.ui.common.GroupEditorState
import com.mctech.learnit.ui.theme.Palette

private val CategoryEmojis = listOf(
    "🌍", "🇬🇧", "🇩🇪", "🇫🇷", "🇪🇸", "🇯🇵", "➗", "📐", "🔬", "🧪", "🧬", "💻",
    "📚", "📖", "✍️", "🎨", "🎸", "🎹", "📷", "⚽", "🧘", "🍳", "💼", "📈",
    "⚖️", "🩺", "🏛️", "🧠", "⭐", "🎯", "🏷️", "❤️",
)

/** Create, edit or delete a category. */
@Composable
fun CategoryDialog(
    category: Category?,
    defaultColor: Long,
    usedColors: List<Long>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (name: String, emoji: String, color: Long, reviews: Int) -> Unit,
) {
    val state = remember {
        GroupEditorState(
            name = category?.name.orEmpty(),
            emoji = category?.emoji ?: "📚",
            color = defaultColor.takeIf { it != 0L } ?: Palette.default,
        )
    }
    var reviews by remember { mutableIntStateOf(category?.reviews ?: Schedule.DEFAULT_REVIEWS) }
    var confirmDelete by remember { mutableStateOf(false) }

    GroupEditorDialog(
        title = if (category == null) "New category" else "Edit category",
        state = state,
        emojis = CategoryEmojis,
        swatches = Palette.colors,
        usedColors = usedColors.filter { it != 0L },
        namePlaceholder = "e.g. German",
        colorLabel = "Color · shared by all items in this category",
        onDismiss = onDismiss,
        onSave = { onSave(state.name, state.emoji, state.color, reviews) },
        onDelete = onDelete?.let { { confirmDelete = true } },
        footer = {
            EditorLabel("Reviews · for learning sets in this category")
            ReviewCountStepper(reviews, { reviews = it })
        },
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete “${category?.name.orEmpty()}”?") },
            text = { Text("Items in this category are kept — they just become uncategorized.") },
            confirmButton = {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
