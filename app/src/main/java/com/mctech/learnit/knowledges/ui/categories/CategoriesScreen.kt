package com.mctech.learnit.knowledges.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.ui.components.ReviewCountStepper
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.Palette
import com.mctech.learnit.knowledges.ui.badgeColors
import com.mctech.learnit.knowledges.ui.editor.ColorPicker
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.EmptyState

private sealed interface CatTarget {
    data object New : CatTarget
    data class Edit(val c: Category) : CatTarget
}

@Composable
fun CategoriesScreen(vm: AppViewModel, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<CatTarget?>(null) }
    var toDelete by remember { mutableStateOf<Category?>(null) }
    val cats = vm.data.categories

    Scaffold(
        topBar = {
            AppTopBar(title = "Categories", onBack = onBack)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = CatTarget.New },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New category") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        if (cats.isEmpty()) {
            EmptyState(
                emoji = "🏷️",
                title = "No categories",
                message = "Group what you learn — languages, math, hobbies, anything you like.",
                modifier = Modifier.padding(padding),
                actionLabel = "Create a category",
                onAction = { editing = CatTarget.New },
            )
        } else {
            LazyColumn(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        "Assign categories to your sets, then filter the calendar and library by them. " +
                            "Items take their category's color.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                }
                itemsIndexed(cats, key = { _, c -> c.id }) { i, c ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        Row(
                            Modifier
                                .clickable { editing = CatTarget.Edit(c) }
                                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(badgeColors(c.color))),
                                contentAlignment = Alignment.Center,
                            ) { Text(c.emoji, fontSize = 24.sp) }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                val n = vm.usage(c.id)
                                Text(
                                    "$n ${if (n == 1) "item" else "items"} · ${c.reviews} reviews",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column {
                                IconButton(onClick = { vm.moveCategory(c.id, -1) }, enabled = i > 0,
                                    modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                                }
                                IconButton(onClick = { vm.moveCategory(c.id, 1) }, enabled = i < cats.lastIndex,
                                    modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                                }
                            }
                            IconButton(onClick = { editing = CatTarget.Edit(c) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { toDelete = c }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    when (val t = editing) {
        null -> Unit
        CatTarget.New -> CategoryDialog(
            null,
            defaultColor = vm.nextCategoryColor(),
            usedColors = cats.map { it.color },
            onDismiss = { editing = null },
        ) { name, emoji, color, reviews ->
            vm.saveCategory(null, name, emoji, color, reviews); editing = null
        }
        is CatTarget.Edit -> CategoryDialog(
            t.c,
            defaultColor = t.c.color,
            usedColors = cats.filter { it.id != t.c.id }.map { it.color },
            onDismiss = { editing = null },
        ) { name, emoji, color, reviews ->
            vm.saveCategory(t.c.id, name, emoji, color, reviews); editing = null
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete “${c.name}”?") },
            text = { Text("Items in this category are kept — they just become uncategorized.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteCategory(c.id); toDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

private val EMOJI_CHOICES = listOf(
    "🌍", "🇬🇧", "🇩🇪", "🇫🇷", "🇪🇸", "🇯🇵", "➗", "📐", "🔬", "🧪", "🧬", "💻",
    "📚", "📖", "✍️", "🎨", "🎸", "🎹", "📷", "⚽", "🧘", "🍳", "💼", "📈",
    "⚖️", "🩺", "🏛️", "🧠", "⭐", "🎯", "🏷️", "❤️",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    category: Category?,
    defaultColor: Long,
    usedColors: List<Long>,
    onDismiss: () -> Unit,
    onSave: (name: String, emoji: String, color: Long, reviews: Int) -> Unit,
) {
    var reviews by remember { mutableIntStateOf(category?.reviews ?: Schedule.DEFAULT_REVIEWS) }
    var name by remember { mutableStateOf(category?.name.orEmpty()) }
    var emoji by remember { mutableStateOf(category?.emoji ?: "📚") }
    var color by remember { mutableLongStateOf(defaultColor.takeIf { it != 0L } ?: Palette.default) }
    var swatchPicks by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "New category" else "Edit category") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { v -> emoji = v.trim().let { if (it.length > 8) it.take(8) else it } },
                        singleLine = true,
                        modifier = Modifier.width(76.dp),
                        textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(28) },
                        singleLine = true,
                        label = { Text("Name") },
                        placeholder = { Text("e.g. German") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EMOJI_CHOICES.forEach { e ->
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (e == emoji) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 18.sp) }
                    }
                }
                Text(
                    "Color · shared by all items in this category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                // Reset sliders on swatch tap.
                key(swatchPicks) {
                    ColorPicker(
                        color = color,
                        usedColors = usedColors.filter { it != 0L },
                        onChange = { color = it },
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Palette.colors.forEach { p ->
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(p))
                                .clickable { color = p; swatchPicks++ },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (p == color) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    "Reviews · for learning sets in this category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                ReviewCountStepper(reviews, { reviews = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, emoji, color, reviews) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
