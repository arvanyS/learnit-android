package com.mctech.learnit.knowledges.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.DayLayout
import com.mctech.learnit.knowledges.data.ItemKind
import com.mctech.learnit.knowledges.data.Status
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.Palette
import com.mctech.learnit.knowledges.ui.components.CategoryFilterButton
import com.mctech.learnit.knowledges.ui.components.CategoryGroup
import com.mctech.learnit.knowledges.ui.components.CategoryGroupCard
import com.mctech.learnit.knowledges.ui.components.MISSED_KEY
import com.mctech.learnit.knowledges.ui.components.MissedCard
import com.mctech.learnit.knowledges.ui.components.RowActions
import com.mctech.learnit.knowledges.ui.components.ToolButton
import com.mctech.learnit.knowledges.ui.components.groupByCategory
import com.mctech.learnit.knowledges.ui.components.icon
import com.mctech.learnit.knowledges.ui.components.label
import com.mctech.learnit.ui.common.CalendarMode
import com.mctech.learnit.ui.common.CalendarText
import com.mctech.learnit.ui.common.DateHeader
import com.mctech.learnit.ui.common.GridCell
import com.mctech.learnit.ui.common.IconSegments
import com.mctech.learnit.ui.common.MonthGrid
import com.mctech.learnit.ui.common.Summary
import com.mctech.learnit.ui.common.SummaryStrip
import com.mctech.learnit.ui.common.horizontalSwipe
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.WrongRed
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val INITIAL_PAGE = 100_000
private const val PAGE_COUNT = 200_000

/** Knowledges calendar tab. */
@Composable
fun CalendarTab(vm: AppViewModel) {
    val actions = RowActions(
        today = vm.today,
        category = vm::category,
        onMark = vm::mark,
        onOpen = vm::openDetail,
    )

    Column(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = vm.mode,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "calendarMode",
            modifier = Modifier.weight(1f),
        ) { mode ->
            when (mode) {
                CalendarMode.DAY -> DayView(vm, actions)
                CalendarMode.MONTH -> MonthView(vm, actions)
            }
        }
        // Day summary strip.
        val focus = vm.mode == CalendarMode.DAY && vm.settings.dayLayout == DayLayout.FOCUS
        AnimatedVisibility(
            visible = !focus,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val day = vm.selectedDay
            val items = vm.itemsFor(day)
            val missed = if (day == vm.today) vm.missed().size else 0
            val empty = vm.data.sets.isEmpty() && vm.data.manualReviews.isEmpty()
            SummaryStrip(
                summarize(day, vm.today, items, missed, empty),
                Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
            )
        }
    }
}

private fun summarize(day: LocalDate, today: LocalDate, items: List<DayItem>, missed: Int, empty: Boolean): Summary {
    val reviews = items.filter { it.isReviewLike }
    val learn = items.count { it.kind == ItemKind.LEARN }
    val learnPending = items.count { it.kind == ItemKind.LEARN && it.status == Status.PENDING }
    val done = items.count { it.status != Status.PENDING }
    return when {
        day.isBefore(today) -> {
            val marked = reviews.filter { it.status != Status.PENDING }
            when {
                marked.isNotEmpty() -> {
                    val ok = marked.count { it.status == Status.DONE }
                    Summary("📈", "Reviewed ${marked.size}", "${(ok * 100f / marked.size).roundToInt()}% remembered",
                        null)
                }
                items.isNotEmpty() -> Summary(
                    "🗓️",
                    "${items.size} ${if (items.size == 1) "item was" else "items were"} scheduled",
                    "Nothing was marked on this day.",
                    null,
                )
                else -> Summary("😌", "Nothing scheduled", "A free day.", null)
            }
        }
        day == today -> {
            val pending = reviews.count { it.status == Status.PENDING && it.current } + missed
            when {
                empty -> Summary("✍️", "Nothing here yet", "Tap + to add your first learning set.", null)
                items.isEmpty() && missed == 0 -> Summary("😌", "Free day", "Nothing is scheduled for today.", null)
                pending == 0 && learnPending > 0 -> Summary(
                    "📖",
                    "$learnPending new to learn",
                    "Study today's new ${if (learnPending == 1) "set" else "sets"}, then tap ✓.",
                    if (items.isEmpty()) 0f else done.toFloat() / items.size,
                )
                pending == 0 -> Summary("🎉", "All caught up!", "Everything for today is marked. See you tomorrow.", 1f)
                else -> Summary(
                    "🔥",
                    "$pending to review",
                    buildString {
                        if (learn > 0) append("$learn new · ")
                        append("$done of ${items.size + missed} done")
                    },
                    if (items.size + missed == 0) 0f else done.toFloat() / (items.size + missed),
                )
            }
        }
        else -> if (items.isEmpty()) {
            Summary("😌", "Nothing scheduled", "No reviews on this day.", null)
        } else {
            Summary(
                "📅",
                "${items.size} scheduled",
                buildString {
                    if (learn > 0) append("$learn new · ")
                    append("${reviews.size} ${if (reviews.size == 1) "review" else "reviews"} · ${Dates.distance(day, today)}")
                },
                null,
            )
        }
    }
}

/** Day items after hiding done. */
private class DayGroups(
    val all: List<DayItem>,
    val missed: List<DayItem>,
    val groups: List<Pair<CategoryGroup, Int>>,
    val hidden: Int,
) {
    val keys: List<String>
        get() = (if (missed.isNotEmpty()) listOf(MISSED_KEY) else emptyList()) + groups.map { it.first.key }
}

private fun dayGroups(vm: AppViewModel, day: LocalDate): DayGroups {
    val items = vm.itemsFor(day)
    val missed = if (day == vm.today) vm.missed() else emptyList()
    val hide = vm.settings.hideDone
    val groups = groupByCategory(items, vm.data.categories).mapNotNull { g ->
        if (!hide) return@mapNotNull g to 0
        val open = g.items.filter { it.status == Status.PENDING }
        if (open.isEmpty()) null else CategoryGroup(g.key, g.category, g.manual, open) to g.items.size - open.size
    }
    val hidden = if (hide) items.count { it.status != Status.PENDING } else 0
    return DayGroups(items, missed, groups, hidden)
}

/** Missed + category groups. */
private fun LazyListScope.dayContent(
    vm: AppViewModel,
    day: LocalDate,
    actions: RowActions,
    layout: DayLayout,
    horizontalPadding: Int,
) {
    val g = dayGroups(vm, day)
    val pad = Modifier.padding(horizontal = horizontalPadding.dp)
    if (g.missed.isNotEmpty()) {
        item(key = "missed") {
            MissedCard(
                items = g.missed,
                actions = actions,
                style = layout,
                collapsed = vm.isCollapsed(MISSED_KEY),
                onToggle = { vm.toggleCollapsed(MISSED_KEY) },
                modifier = pad.animateItem(),
            )
        }
    }
    g.groups.forEach { (group, hiddenDone) ->
        item(key = "g-$day-${group.key}") {
            CategoryGroupCard(
                title = group.title,
                emoji = group.emoji,
                items = group.items,
                actions = actions,
                style = layout,
                collapsed = vm.isCollapsed(group.key),
                onToggle = { vm.toggleCollapsed(group.key) },
                modifier = pad.animateItem(),
                hiddenDone = hiddenDone,
            )
        }
    }
    if (g.all.isEmpty() && g.missed.isEmpty()) {
        item(key = "empty-$day") {
            Text(
                if (vm.filter != null) "Nothing in this category on this day." else "Nothing scheduled on this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = pad.fillMaxWidth().padding(vertical = 32.dp),
            )
        }
    }
    if (g.hidden > 0) {
        item(key = "hidden-$day") {
            Box(pad.fillMaxWidth().animateItem(), contentAlignment = Alignment.Center) {
                TextButton(onClick = vm::toggleHideDone) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show ${g.hidden} marked ${if (g.hidden == 1) "item" else "items"}")
                }
            }
        }
    }
}

/** Layouts, hide, fold, filter. */
@Composable
private fun ViewBar(
    vm: AppViewModel,
    layout: DayLayout,
    groupKeys: List<String>,
    onLayout: (DayLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconSegments(
            options = DayLayout.entries,
            selected = layout,
            icon = { it.icon() },
            description = { it.label() },
            onSelect = onLayout,
        )
        Spacer(Modifier.weight(1f))
        if (layout != DayLayout.FOCUS) {
            val hide = vm.settings.hideDone
            ToolButton(
                icon = if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                description = if (hide) "Show marked items" else "Hide marked items",
                active = hide,
                onClick = {
                    vm.toggleHideDone()
                    vm.toast(if (!hide) "Marked items hidden" else "Showing marked items")
                },
            )
            val allCollapsed = groupKeys.isNotEmpty() && groupKeys.all { vm.isCollapsed(it) }
            ToolButton(
                icon = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                description = if (allCollapsed) "Expand all" else "Collapse all",
                enabled = groupKeys.isNotEmpty(),
                onClick = { vm.toggleCollapseAll(groupKeys) },
            )
        }
        CategoryFilterButton(
            categories = vm.data.categories,
            selected = vm.filter,
            onSelect = { vm.filter = it },
        )
    }
}

@Composable
private fun DayView(vm: AppViewModel, actions: RowActions) {
    val epoch = remember { LocalDate.now() }
    fun pageFor(d: LocalDate): Int = (INITIAL_PAGE + ChronoUnit.DAYS.between(epoch, d)).toInt()
    fun dateFor(page: Int): LocalDate = epoch.plusDays((page - INITIAL_PAGE).toLong())

    val pager = rememberPagerState(initialPage = pageFor(vm.selectedDay)) { PAGE_COUNT }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { page ->
            val d = dateFor(page)
            if (d != vm.selectedDay) vm.selectedDay = d
        }
    }
    LaunchedEffect(vm.selectedDay) {
        val target = pageFor(vm.selectedDay)
        if (target != pager.currentPage) scope.launch { pager.animateScrollToPage(target) }
    }

    Column(Modifier.fillMaxSize()) {
        val sel = vm.selectedDay
        DateHeader(
            title = Dates.dayTitle(sel, vm.today),
            subtitle = Dates.monthDay(sel),
            badgeTop = CalendarText.weekdayShort(sel),
            badgeMain = sel.dayOfMonth.toString(),
            isCurrent = sel == vm.today,
            onPrev = { vm.selectedDay = sel.minusDays(1) },
            onNext = { vm.selectedDay = sel.plusDays(1) },
            onToday = vm::goToToday,
        )
        val layout = vm.settings.dayLayout
        ViewBar(
            vm = vm,
            layout = layout,
            groupKeys = dayGroups(vm, sel).keys,
            onLayout = vm::setLayout,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f),
            key = { it },
            userScrollEnabled = layout != DayLayout.FOCUS,
        ) { page ->
            val day = dateFor(page)
            Crossfade(targetState = layout == DayLayout.FOCUS, label = "layout") { focus ->
                if (focus) {
                    FocusView(vm, day)
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (layout == DayLayout.CARDS) 12.dp else 8.dp),
                    ) {
                        dayContent(vm, day, actions, layout, horizontalPadding = 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthView(vm: AppViewModel, actions: RowActions) {
    val todayMonth = YearMonth.from(vm.today)
    // Focus falls back to Compact.
    val layout = vm.settings.dayLayout.let { if (it == DayLayout.FOCUS) DayLayout.COMPACT else it }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            DateHeader(
                title = CalendarText.monthName(vm.month),
                subtitle = CalendarText.monthDistance(vm.month, todayMonth),
                badgeTop = vm.month.year.toString(),
                badgeMain = CalendarText.monthShort(vm.month),
                isCurrent = vm.month == todayMonth && vm.selectedDay == vm.today,
                onPrev = { vm.shiftMonth(-1) },
                onNext = { vm.shiftMonth(1) },
                onToday = vm::goToToday,
            )
        }
        item(key = "grid") {
            AnimatedContent(
                targetState = vm.month,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(300)) { dir * it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(300)) { -dir * it / 2 } + fadeOut(tween(200)))
                },
                modifier = Modifier.horizontalSwipe(vm::shiftMonth),
                label = "month",
            ) { ym ->
                val start = CalendarText.gridStart(ym)
                val cells = (0 until 42).map { i ->
                    val d = start.plusDays(i.toLong())
                    val items = vm.itemsFor(d)
                    val allDone = items.isNotEmpty() && items.all { it.status != Status.PENDING }
                    GridCell(
                        date = d,
                        inMonth = YearMonth.from(d) == ym,
                        dots = items.map { it.color }.distinct().sortedBy { Palette.indexOf(it) }.map { Color(it) },
                        check = if (!allDone) null else if (items.any { it.status == Status.FAILED }) WrongRed else CorrectGreen,
                    )
                }
                MonthGrid(cells, vm.today, vm.selectedDay, vm::selectInMonth)
            }
        }
        item(key = "selected") {
            Row(
                Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(Dates.relative(vm.selectedDay, vm.today), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Text(
                    Dates.full(vm.selectedDay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.openDay(vm.selectedDay) }) { Text("Open day") }
            }
        }
        item(key = "viewbar") {
            ViewBar(
                vm = vm,
                layout = layout,
                groupKeys = dayGroups(vm, vm.selectedDay).keys,
                onLayout = { l ->
                    vm.setLayout(l)
                    if (l == DayLayout.FOCUS) vm.openDay(vm.selectedDay)
                },
                modifier = Modifier.padding(start = 16.dp, end = 12.dp),
            )
        }
        dayContent(vm, vm.selectedDay, actions, layout, horizontalPadding = 16)
    }
}
