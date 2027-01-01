package com.mctech.learnit.knowledges.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.DayLayout
import com.mctech.learnit.knowledges.data.LibSort
import com.mctech.learnit.knowledges.data.LibStatus
import com.mctech.learnit.knowledges.data.ManualReview
import com.mctech.learnit.knowledges.data.RESULT_AUTO
import com.mctech.learnit.knowledges.data.RESULT_FAIL
import com.mctech.learnit.knowledges.data.RESULT_OK
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.data.Stats
import com.mctech.learnit.knowledges.data.StudySet
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.DetailRef
import com.mctech.learnit.knowledges.ui.categories.CategoryDialog
import com.mctech.learnit.knowledges.ui.categories.CategoryOrderList
import com.mctech.learnit.knowledges.ui.components.ColorBadge
import com.mctech.learnit.knowledges.ui.components.GroupSurface
import com.mctech.learnit.knowledges.ui.components.ToolButton
import com.mctech.learnit.knowledges.ui.components.icon
import com.mctech.learnit.knowledges.ui.components.label
import com.mctech.learnit.ui.theme.inkFor
import com.mctech.learnit.ui.common.EmptyState
import com.mctech.learnit.ui.common.IconSegments
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.theme.BrandBrush
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.WrongRed
import java.time.LocalDate

private val LIB_LAYOUTS = listOf(DayLayout.CARDS, DayLayout.COMPACT, DayLayout.GRID)

/** Library entry. */
private class Entry(
    val key: String,
    val ref: DetailRef,
    val color: Long,
    val name: String,
    val badgeText: String?,
    val badgeIcon: ImageVector?,
    val status: String,
    val statusColor: Color,
    val progress: Float?,
    val restarted: Int,
    val category: Category?,
)

private class Section(
    val key: String,
    val title: String,
    val emoji: String,
    val entries: List<Entry>,
    val category: Category? = null,
)

private fun StudySet.isDue(today: LocalDate): Boolean =
    !Schedule.isMastered(this) && Schedule.nextDue(this, today)?.date == today

private fun ManualReview.isDue(today: LocalDate): Boolean =
    result == 0 && Schedule.parse(date) == today

private fun statusOk(s: StudySet, st: LibStatus, today: LocalDate): Boolean = when (st) {
    LibStatus.ALL -> true
    LibStatus.DUE -> s.isDue(today)
    LibStatus.LEARNING -> !Schedule.isMastered(s)
    LibStatus.MASTERED -> Schedule.isMastered(s)
    LibStatus.RESTARTED -> s.pastCycles.isNotEmpty()
}

private fun statusOk(r: ManualReview, st: LibStatus, today: LocalDate): Boolean = when (st) {
    LibStatus.ALL -> true
    LibStatus.DUE -> r.isDue(today)
    LibStatus.LEARNING -> r.result == 0
    LibStatus.MASTERED, LibStatus.RESTARTED -> false
}

private fun LibStatus.title(): String = when (this) {
    LibStatus.ALL -> "All"
    LibStatus.DUE -> "Due now"
    LibStatus.LEARNING -> "In progress"
    LibStatus.MASTERED -> "Mastered"
    LibStatus.RESTARTED -> "Started over"
}

private fun LibSort.title(): String = when (this) {
    LibSort.NEXT -> "Next review"
    LibSort.NAME -> "Name"
    LibSort.PROGRESS -> "Progress"
    LibSort.NEWEST -> "Newest"
}

@Composable
fun LibraryTab(vm: AppViewModel) {
    val data = vm.data
    val today = vm.today
    val stats = remember(data, today) { Schedule.stats(data, vm.index, today) }
    val q = vm.search.trim().lowercase()
    var sheet by remember { mutableStateOf(false) }
    var editCategory by remember { mutableStateOf<Category?>(null) }

    if (data.sets.isEmpty() && data.manualReviews.isEmpty()) {
        EmptyState(
            emoji = "📚",
            title = "Your library is empty",
            message = "Add a learning set — it gets a learning day plus reviews at +1, +3, +7, +15, +30, +60, +120 and +240 days.",
            actionLabel = "Add a learning set",
            onAction = { vm.openNew() },
        )
        return
    }

    fun hit(name: String, details: String, cat: Int?): Boolean =
        (vm.libFilter == null || vm.libFilter == cat) &&
            (q.isEmpty() || name.lowercase().contains(q) || details.lowercase().contains(q))

    val scheme = MaterialTheme.colorScheme
    fun setEntry(s: StudySet): Entry {
        val mastered = Schedule.isMastered(s)
        val done = Schedule.doneInRound(s)
        val next = if (mastered) null else Schedule.nextDue(s, today)
        val (status, color) = when {
            mastered -> "Mastered" to CorrectGreen
            next == null -> "No reviews left" to scheme.onSurfaceVariant
            next.date == today -> "Due today" to scheme.primary
            else -> "Next: ${Dates.relative(next.date, today)}" to scheme.onSurfaceVariant
        }
        return Entry(
            key = "s-${s.id}", ref = DetailRef(false, s.id), color = s.color, name = s.name,
            badgeText = if (mastered) null else "$done/${s.reviewCount}",
            badgeIcon = if (mastered) Icons.Rounded.EmojiEvents else null,
            status = status, statusColor = color, progress = done.toFloat() / s.reviewCount,
            restarted = s.pastCycles.size, category = vm.category(s.categoryId),
        )
    }
    fun manualEntry(r: ManualReview): Entry {
        val d = Schedule.parse(r.date) ?: today
        val (status, color) = when (r.result) {
            RESULT_OK, RESULT_AUTO -> "Remembered" to CorrectGreen
            RESULT_FAIL -> "Forgot" to WrongRed
            else -> Dates.relative(d, today) to if (d.isAfter(today)) scheme.onSurfaceVariant else scheme.primary
        }
        return Entry(
            key = "m-${r.id}", ref = DetailRef(true, r.id), color = r.color, name = r.name,
            badgeText = null, badgeIcon = Icons.Rounded.PushPin,
            status = status, statusColor = color, progress = null, restarted = 0,
            category = vm.category(r.categoryId),
        )
    }

    val sorter: Comparator<StudySet> = when (vm.libSort) {
        LibSort.NEXT -> compareBy<StudySet> { Schedule.isMastered(it) }
            .thenBy { Schedule.nextDue(it, today)?.date ?: LocalDate.MAX }
        LibSort.NAME -> compareBy { it.name.lowercase() }
        LibSort.PROGRESS -> compareByDescending<StudySet> { Schedule.doneInRound(it) }.thenBy { it.name.lowercase() }
        LibSort.NEWEST -> compareByDescending { it.id }
    }
    val sets = data.sets.filter { hit(it.name, it.details, it.categoryId) && statusOk(it, vm.libStatus, today) }
    val manual = data.manualReviews
        .filter { hit(it.name, it.details, it.categoryId) && statusOk(it, vm.libStatus, today) }
        .sortedWith(if (vm.libSort == LibSort.NAME) compareBy { it.name.lowercase() } else compareBy { it.date })

    // Categories, uncategorized, one-offs.
    val order: List<Int?> = data.categories.map<Category, Int?> { it.id } + listOf(null)
    val sections = order.mapNotNull { cid ->
        val list = sets.filter { it.categoryId == cid }.sortedWith(sorter)
        if (list.isEmpty()) return@mapNotNull null
        val c = vm.category(cid)
        Section("lib-${cid ?: "none"}", c?.name ?: "Uncategorized", c?.emoji ?: "🏷️", list.map(::setEntry), c)
    } + listOfNotNull(
        manual.takeIf { it.isNotEmpty() }?.let { Section("lib-manual", "One-off reviews", "📌", it.map(::manualEntry)) }
    )
    val layout = vm.settings.libraryLayout.let { if (it == DayLayout.FOCUS) DayLayout.CARDS else it }
    val activeFilters = listOf(vm.libFilter != null, vm.libStatus != LibStatus.ALL,
        vm.libSort != LibSort.NEXT).count { it }

    Column(Modifier.fillMaxSize()) {
        StatsStrip(stats, Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp))
        // Tools
        Row(
            Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconSegments(
                options = LIB_LAYOUTS,
                selected = layout,
                icon = { it.icon() },
                description = { it.label() },
                onSelect = vm::setLibraryLayout,
            )
            Spacer(Modifier.weight(1f))
            val searching = vm.searchOpen || vm.search.isNotEmpty()
            ToolButton(
                icon = Icons.Rounded.Search,
                description = "Search",
                active = searching,
                onClick = {
                    if (searching) { vm.search = ""; vm.searchOpen = false } else vm.searchOpen = true
                },
            )
            val keys = sections.map { it.key }
            val allCollapsed = keys.isNotEmpty() && keys.all { vm.isCollapsed(it) }
            ToolButton(
                icon = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                description = if (allCollapsed) "Expand all" else "Collapse all",
                enabled = keys.isNotEmpty(),
                onClick = { vm.toggleCollapseAll(keys) },
            )
            BadgedBox(badge = { if (activeFilters > 0) Badge { Text("$activeFilters") } }) {
                ToolButton(
                    icon = Icons.Rounded.Tune,
                    description = "Filter & sort",
                    active = activeFilters > 0,
                    onClick = { sheet = true },
                )
            }
        }
        AnimatedVisibility(
            visible = vm.searchOpen || vm.search.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            SearchField(vm, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (layout == DayLayout.CARDS) 10.dp else 8.dp),
        ) {
            if (sections.isEmpty()) {
                item(key = "none") {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Nothing matches.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            vm.search = ""; vm.libFilter = null; vm.libStatus = LibStatus.ALL
                        }) { Text("Clear search & filters") }
                    }
                }
            }
            sections.forEach { sec ->
                val collapsed = vm.isCollapsed(sec.key)
                if (layout == DayLayout.CARDS) {
                    item(key = "h-${sec.key}") {
                        SectionHeader(sec, collapsed, { vm.toggleCollapsed(sec.key) },
                            sec.category?.let { c -> { editCategory = c } }, Modifier.animateItem())
                    }
                    if (!collapsed) {
                        items(sec.entries, key = { it.key }) { e ->
                            CardRow(e, { vm.detail = e.ref }, Modifier.animateItem())
                        }
                    }
                } else {
                    item(key = "g-${sec.key}") {
                        SectionGroup(sec, layout, collapsed, { vm.toggleCollapsed(sec.key) }, { vm.detail = it.ref },
                            sec.category?.let { c -> { editCategory = c } }, Modifier.animateItem())
                    }
                }
            }
        }
    }

    if (sheet) FilterSheet(
        vm, data.sets, data.manualReviews, today,
        onEditCategory = { editCategory = it },
        onDismiss = { sheet = false },
    )

    // Edit category on long-press.
    editCategory?.let { c ->
        CategoryDialog(
            c,
            defaultColor = c.color,
            usedColors = data.categories.filter { it.id != c.id }.map { it.color },
            onDismiss = { editCategory = null },
            onDelete = { vm.deleteCategory(c.id); editCategory = null },
        ) { name, emoji, color, reviews ->
            vm.saveCategory(c.id, name, emoji, color, reviews)
            editCategory = null
        }
    }
}

@Composable
private fun StatsStrip(s: Stats, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BrandBrush)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Stat("📚", "${s.sets}", "Sets", "sets")
        Stat("🏆", "${s.mastered}", "Mastered", "mastered")
        Stat("🔥", "${s.streak}", "Streak", "day streak")
        Stat("🧠", s.recall?.let { "$it%" } ?: "–", "Recall", "recall")
    }
}

@Composable
private fun RowScope.Stat(emoji: String, value: String, label: String, spoken: String) {
    // Emoji, value and label.
    Row(
        Modifier
            .weight(1f)
            .semantics(mergeDescendants = true) { contentDescription = "$value $spoken" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 15.sp)
        Spacer(Modifier.width(5.dp))
        Column {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    lineHeight = 18.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchField(vm: AppViewModel, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = vm.search,
        onValueChange = { vm.search = it },
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Search names and details") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { vm.search = ""; vm.searchOpen = false }) {
                Icon(Icons.Rounded.Close, contentDescription = "Close search")
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedBorderColor = Color.Transparent,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    vm: AppViewModel,
    allSets: List<StudySet>,
    allManual: List<ManualReview>,
    today: LocalDate,
    onEditCategory: (Category) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Filter & sort", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            SheetSection("Category") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetChip("🗂️ All", vm.libFilter == null) { vm.libFilter = null }
                    vm.data.categories.forEach { c ->
                        val n = allSets.count { it.categoryId == c.id } + allManual.count { it.categoryId == c.id }
                        SheetChip("${c.emoji} ${c.name} · $n", vm.libFilter == c.id) {
                            vm.libFilter = if (vm.libFilter == c.id) null else c.id
                        }
                    }
                }
            }
            SheetSection("Status") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibStatus.entries.forEach { st ->
                        val n = allSets.count { statusOk(it, st, today) } +
                            allManual.count { statusOk(it, st, today) }
                        SheetChip("${st.title()} · $n", vm.libStatus == st) { vm.libStatus = st }
                    }
                }
            }
            SheetSection("Sort by") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibSort.entries.forEach { so ->
                        SheetChip(so.title(), vm.libSort == so) { vm.libSort = so }
                    }
                }
            }
            if (vm.data.categories.isNotEmpty()) {
                SheetSection("Category order · tap to edit") {
                    CategoryOrderList(vm.data.categories, vm::moveCategory, onEditCategory)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    vm.libFilter = null; vm.libStatus = LibStatus.ALL; vm.libSort = LibSort.NEXT
                }) { Text("Reset") }
                Spacer(Modifier.weight(1f))
                Button(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}

@Composable
private fun SheetSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        content()
    }
}

@Composable
private fun SheetChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun Chevron(collapsed: Boolean) {
    val r by animateFloatAsState(if (collapsed) -90f else 0f, label = "chev")
    Icon(
        Icons.Rounded.ExpandMore,
        contentDescription = if (collapsed) "Expand" else "Collapse",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp).rotate(r),
    )
}

@Composable
private fun SectionHeader(
    sec: Section,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleOrEdit(onToggle, onEdit)
            .padding(start = 6.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${sec.emoji}  ${sec.title}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "${sec.entries.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Chevron(collapsed)
    }
}

/** Tap folds; long-press edits. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.toggleOrEdit(onToggle: () -> Unit, onEdit: (() -> Unit)?): Modifier {
    if (onEdit == null) return clickable(onClick = onToggle)
    val haptics = LocalHapticFeedback.current
    return combinedClickable(
        onClick = onToggle,
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onEdit()
        },
        onLongClickLabel = "Edit category",
    )
}

/** Category card with fold. */
@Composable
private fun SectionGroup(
    sec: Section,
    layout: DayLayout,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onOpen: (Entry) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    GroupSurface(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleOrEdit(onToggle, onEdit)
                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) { Text(sec.emoji, fontSize = 15.sp) }
            Spacer(Modifier.width(10.dp))
            Text(
                sec.title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${sec.entries.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
            Chevron(collapsed)
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (layout == DayLayout.GRID) {
                BoxWithConstraints(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
                    val columns = (maxWidth / 100.dp).toInt().coerceIn(2, 6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sec.entries.chunked(columns).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { e -> Tile(e, { onOpen(e) }, Modifier.weight(1f)) }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.padding(bottom = 4.dp)) {
                    sec.entries.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(
                            Modifier.padding(start = 52.dp, end = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                        CompactRow(e) { onOpen(e) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryBadge(e: Entry, size: androidx.compose.ui.unit.Dp) {
    ColorBadge(e.color, size = size) {
        when {
            e.badgeIcon != null -> Icon(e.badgeIcon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
            e.badgeText != null -> Text(
                e.badgeText,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = if (size >= 40.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardRow(e: Entry, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            EntryBadge(e, 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.status, style = MaterialTheme.typography.bodySmall, color = e.statusColor,
                        fontWeight = FontWeight.SemiBold)
                    if (e.restarted > 0) {
                        Text(
                            " · restarted ${e.restarted}×",
                            style = MaterialTheme.typography.bodySmall,
                            color = WrongRed.copy(alpha = 0.85f),
                        )
                    }
                    if (e.progress == null && e.category != null) {
                        Text(
                            " · ${e.category.emoji} ${e.category.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (e.progress != null) {
                    Spacer(Modifier.height(6.dp))
                    ThinProgressBar(e.progress, inkFor(e.color), height = 4.dp)
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CompactRow(e: Entry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryBadge(e, 30.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            e.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (e.restarted > 0) {
            Text(
                "↺${e.restarted}",
                style = MaterialTheme.typography.labelSmall,
                color = WrongRed.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
        Text(
            e.status,
            style = MaterialTheme.typography.labelMedium,
            color = e.statusColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun Tile(e: Entry, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(e.color).copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EntryBadge(e, 26.dp)
            Spacer(Modifier.weight(1f))
            if (e.restarted > 0) {
                Text("↺${e.restarted}", style = MaterialTheme.typography.labelSmall,
                    color = WrongRed.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            e.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            e.status,
            style = MaterialTheme.typography.labelSmall,
            color = e.statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (e.progress != null) {
            Spacer(Modifier.height(5.dp))
            ThinProgressBar(e.progress, inkFor(e.color), height = 3.dp)
        }
    }
}
