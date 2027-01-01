package com.mctech.learnit.knowledges.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.NO_CATEGORY_COLOR
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.EditorTarget
import com.mctech.learnit.knowledges.data.HomeTab
import com.mctech.learnit.knowledges.data.isNameTaken
import kotlinx.coroutines.launch
import com.mctech.learnit.knowledges.ui.categories.CategoryDialog
import com.mctech.learnit.knowledges.ui.components.CategoryMenu
import com.mctech.learnit.knowledges.ui.components.ReviewCountStepper
import com.mctech.learnit.ui.theme.WarningAmber
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(vm: AppViewModel, target: EditorTarget, onClose: () -> Unit) {
    val editSet = (target as? EditorTarget.EditSet)?.let { vm.set(it.id) }
    val editManual = (target as? EditorTarget.EditManual)?.let { vm.manual(it.id) }
    val isEdit = editSet != null || editManual != null

    var manualMode by remember(target) {
        mutableStateOf(editManual != null || (target as? EditorTarget.New)?.manual == true)
    }
    var name by remember(target) { mutableStateOf(editSet?.name ?: editManual?.name ?: "") }
    val rich = remember(target) {
        RichTextState(
            editSet?.details ?: editManual?.details ?: "",
            editSet?.detailsMarks ?: editManual?.detailsMarks ?: emptyList(),
        )
    }
    var detailsOpen by remember(target) { mutableStateOf(false) }
    /** null = follow the category. */
    var ownReviews by remember(target) { mutableStateOf(editSet?.ownReviews) }
    var categoryId by remember(target) {
        mutableStateOf(editSet?.categoryId ?: editManual?.categoryId ?: if (vm.tab == HomeTab.LIBRARY) vm.libFilter else vm.filter)
    }
    var date by remember(target) {
        mutableStateOf(
            when (target) {
                is EditorTarget.New -> target.date
                is EditorTarget.EditSet -> Schedule.parse(editSet?.date) ?: vm.today
                is EditorTarget.EditManual -> Schedule.parse(editManual?.date) ?: vm.today
            }
        )
    }
    var nameError by remember { mutableStateOf(false) }
    var nameFocused by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNewCategory by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    val initialName = remember(target) { name }
    val initialDetails = remember(target) { rich.text to rich.marks }
    // Unchanged names stay valid.
    val nameTaken = remember(name, vm.data) {
        !name.trim().equals(initialName.trim(), ignoreCase = true) &&
            vm.data.isNameTaken(name, editSet?.id ?: editManual?.id)
    }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val dirty = name != initialName || rich.text != initialDetails.first || rich.marks != initialDetails.second ||
        ownReviews != editSet?.ownReviews
    fun close() { if (dirty) confirmDiscard = true else onClose() }
    BackHandler(enabled = dirty) { confirmDiscard = true }

    val hasProgress = editSet != null && (editSet.results.isNotEmpty() || editSet.pastCycles.isNotEmpty())
    val dateChangedWithProgress = hasProgress && editSet!!.date != date.toString()

    fun save() {
        if (name.isBlank() || nameTaken) {
            nameError = name.isBlank()
            scope.launch { scroll.animateScrollTo(0) }
            return
        }
        when {
            editSet != null -> vm.saveSet(editSet.id, name, date, categoryId, rich.text, rich.marks, ownReviews)
            editManual != null -> vm.saveManual(editManual.id, name, date, categoryId, rich.text, rich.marks)
            manualMode -> vm.saveManual(null, name, date, categoryId, rich.text, rich.marks)
            else -> vm.saveSet(null, name, date, categoryId, rich.text, rich.marks, ownReviews)
        }
        onClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            editSet != null -> "Edit learning set"
                            editManual != null -> "Edit one-off review"
                            manualMode -> "New one-off review"
                            else -> "New learning set"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = ::close) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                },
                actions = {
                    TextButton(onClick = ::save) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (!isEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypeTile(
                        icon = Icons.Rounded.Autorenew,
                        title = "Learning set",
                        subtitle = "Repeats on a schedule",
                        selected = !manualMode,
                        modifier = Modifier.weight(1f),
                    ) { manualMode = false }
                    TypeTile(
                        icon = Icons.Rounded.PushPin,
                        title = "One-off",
                        subtitle = "A single review day",
                        selected = manualMode,
                        modifier = Modifier.weight(1f),
                    ) { manualMode = true }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("What are you learning?") },
                placeholder = { Text(if (manualMode) "e.g. Mock exam" else "e.g. German verbs · Unit 3") },
                singleLine = true,
                isError = nameError || nameTaken,
                supportingText = when {
                    nameTaken -> { { Text("This name already exists.") } }
                    nameError -> { { Text("Please enter a name.") } }
                    else -> null
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().onFocusChanged { nameFocused = it.isFocused },
            )

            // Matching existing names.
            val suggestions = remember(name, vm.data.sets, vm.data.manualReviews) {
                val typed = name.trim()
                if (typed.isEmpty()) emptyList()
                else (vm.data.sets.map { it.name } + vm.data.manualReviews.map { it.name })
                    .map { it.trim() }
                    .filter { it.startsWith(typed, ignoreCase = true) && !it.equals(typed, ignoreCase = true) }
                    .distinctBy { it.lowercase() }
                    .sortedBy { it.lowercase() }
                    .take(6)
            }
            if (nameFocused && suggestions.isNotEmpty()) {
                NameSuggestions(suggestions) { picked ->
                    name = picked
                    nameError = false
                }
            }

            // Details
            Section("Details") {
                DetailsPreview(rich) { detailsOpen = true }
            }

            // Category (sets the color)
            Section("Category") {
                CategoryField(
                    categories = vm.data.categories,
                    selected = categoryId,
                    onSelect = { categoryId = it },
                    onNew = { showNewCategory = true },
                )
            }

            // Reviews (learning sets)
            val categoryReviews = vm.categoryReviews(categoryId)
            val reviewCount = ownReviews ?: categoryReviews
            if (!manualMode) {
                Section("Reviews") {
                    ReviewCountStepper(reviewCount, { ownReviews = it })
                    Row(
                        Modifier.padding(start = 4.dp, top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (ownReviews == null) "Following the category ($categoryReviews)"
                            else "Only this set · category has $categoryReviews",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (ownReviews != null) {
                            TextButton(onClick = { ownReviews = null }) { Text("Use category's") }
                        }
                    }
                }
            }

            // Date
            Section(if (manualMode) "Review day" else "Learning day") {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${Dates.relative(date, vm.today)} · ${Dates.full(date)}")
                }
                AnimatedVisibility(dateChangedWithProgress) {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Changing the learning day clears this set's ✓/✗ history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber,
                        )
                    }
                }
                if (!manualMode) {
                    Spacer(Modifier.height(10.dp))
                    // Active round info.
                    val roundStart = if (editSet != null && editSet.date == date.toString()) {
                        Schedule.parse(editSet.currentStart) ?: date
                    } else date
                    Text(
                        (if (roundStart != date) "Current round (${editSet?.round}) reviews: " else "Reviews: ") +
                            Schedule.offsets(reviewCount).joinToString(" · ") {
                                Dates.tiny(roundStart.plusDays(it.toLong()))
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isEdit) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
            }
        }
    }

    if (showDatePicker) {
        val dp = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dp.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = dp) }
    }

    if (detailsOpen) {
        RichDetailsScreen(rich, title = name) { detailsOpen = false }
    }

    if (showNewCategory) {
        CategoryDialog(
            null,
            defaultColor = vm.nextCategoryColor(),
            usedColors = vm.data.categories.map { it.color },
            onDismiss = { showNewCategory = false },
        ) { n, e, c, r ->
            categoryId = vm.saveCategory(null, n, e, c, r)
            showNewCategory = false
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("What you typed here will be lost.") },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onClose() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") }
                    TextButton(onClick = { confirmDiscard = false; save() }) { Text("Save") }
                }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete “${editSet?.name ?: editManual?.name}”?") },
            text = { Text("This cannot be undone after the snackbar disappears.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    editSet?.let { vm.deleteSet(it.id) }
                    editManual?.let { vm.deleteManual(it.id) }
                    onClose()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Opens the full-screen editor. */
@Composable
private fun DetailsPreview(rich: RichTextState, onOpen: () -> Unit) {
    val text = rich.text
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.padding(16.dp).heightIn(min = 96.dp)) {
            if (text.isBlank()) {
                Text(
                    "Notes, examples, formulas, page numbers, links…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val marks = rich.marks
                Text(
                    richAnnotated(text, marks),
                    style = MaterialTheme.typography.bodyLarge.forRich(marks),
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Rounded.OpenInFull,
                contentDescription = "Open editor",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomEnd).size(18.dp),
            )
        }
    }
}

/** Name suggestions. */
@Composable
private fun NameSuggestions(names: List<String>, onPick: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            names.forEach { n ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(n) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        n,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        content()
    }
}

/** Category field. */
@Composable
private fun CategoryField(
    categories: List<com.mctech.learnit.knowledges.data.Category>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    onNew: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val current = categories.find { it.id == selected }
    Box {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(current?.color?.takeIf { it != 0L } ?: NO_CATEGORY_COLOR).copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) { Text(current?.emoji ?: "🗂️", fontSize = 18.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                Text(
                    current?.name ?: "No category",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (current != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Items share their category's color",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
                Icon(Icons.Rounded.ExpandMore, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        CategoryMenu(
            expanded = open,
            onDismiss = { open = false },
            categories = categories,
            selected = selected,
            noneLabel = "No category",
            onSelect = { onSelect(it); open = false },
            footer = {
                DropdownMenuItem(
                    text = { Text("New category…") },
                    leadingIcon = { Icon(Icons.Rounded.Add, null) },
                    onClick = { open = false; onNew() },
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        label = "tileBg")
    val fg by animateColorAsState(if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        label = "tileFg")
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, scheme.primary) else null,
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = fg)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = fg)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f))
        }
    }
}
