package com.mctech.learnit.words.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.CalendarMode
import com.mctech.learnit.ui.common.CalendarText
import com.mctech.learnit.ui.common.DateHeader
import com.mctech.learnit.ui.common.MonthGrid
import com.mctech.learnit.ui.common.Summary
import com.mctech.learnit.ui.common.SummaryStrip
import com.mctech.learnit.ui.common.horizontalSwipe
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.words.data.ReviewStatEntity
import com.mctech.learnit.words.domain.Dates
import com.mctech.learnit.words.domain.DueBox
import com.mctech.learnit.words.domain.Leitner
import com.mctech.learnit.words.ui.components.BoxBadge
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private data class DayData(
    val day: Long,
    val today: Long,
    val boxes: List<DueBox>,
    val stat: ReviewStatEntity?,
    val totalActive: Int,
)

@Composable
fun CalendarTab(onReview: (box: Int) -> Unit) {
    val vm = appViewModel { c -> CalendarViewModel(c.repository, c.settings, createSavedStateHandle()) }
    val state by vm.state.collectAsStateWithLifecycle()
    val savedMode by vm.mode.collectAsStateWithLifecycle()
    val s = state ?: return Box(Modifier.fillMaxSize())
    val currentMode = savedMode ?: return Box(Modifier.fillMaxSize())
    val snack = rememberSnack()
    val onBoxClick: (DueBox, Long) -> Unit = { box, day ->
        val active = activeBox(s.dayBoxes)
        when {
            day != s.today -> snack("Box ${box.box} can be reviewed on ${Dates.short(day)}")
            // Only the highest box opens
            active == null || box.box == active -> onReview(box.box)
            else -> snack("Finish Box $active first")
        }
    }

    Column(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentMode,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "calendarMode",
            modifier = Modifier.weight(1f),
        ) { mode ->
            when (mode) {
                CalendarMode.DAY -> DayView(s, vm::shiftDay, vm::goToToday, onBoxClick)
                CalendarMode.MONTH -> MonthView(s, vm::shiftMonth, vm::selectDay, vm::goToToday, onBoxClick)
            }
        }
        SummaryStrip(
            summarize(DayData(s.selectedDay, s.today, s.dayBoxes, s.selectedStat, s.totalActive)),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
        )
    }
}

private fun summarize(d: DayData): Summary {
    val remaining = d.boxes.sumOf { it.count }
    val done = d.stat?.let { it.correct + it.wrong } ?: 0
    val correct = d.stat?.correct ?: 0
    val pct = if (done == 0) 0 else (correct * 100f / done).roundToInt()
    return when {
        d.day == d.today -> when {
            d.totalActive == 0 && done == 0 -> Summary("✍️", "No words yet", "Tap + to add your first words")
            remaining == 0 && done == 0 -> Summary("😌", "Nothing due", "No box is scheduled for today")
            remaining == 0 -> Summary("🎉", "All caught up!", "$done reviewed · $pct% remembered", 1f, "$done")
            else -> Summary(
                "🔥", "$remaining to review", "$done of ${remaining + done} done",
                done.toFloat() / (remaining + done), "$done",
            )
        }
        d.day > d.today -> if (remaining == 0) {
            Summary("😌", "Nothing scheduled", "No box is due on this day")
        } else {
            val n = d.boxes.size
            Summary("📅", "$remaining scheduled", "$n ${if (n == 1) "box" else "boxes"} · based on today")
        }
        done > 0 -> Summary("📈", "$done reviewed", "$pct% remembered", correct.toFloat() / done, "$pct%")
        else -> Summary("🗓️", "No reviews", "Nothing was reviewed on this day")
    }
}

/** Highest due box. */
private fun activeBox(boxes: List<DueBox>): Int? = boxes.maxOfOrNull { it.box }

private enum class RowStatus { ACTIVE, LOCKED, UPCOMING }

private fun rowStatus(box: Int, day: Long, today: Long, boxes: List<DueBox>): RowStatus = when {
    day != today -> RowStatus.UPCOMING
    box == activeBox(boxes) -> RowStatus.ACTIVE
    else -> RowStatus.LOCKED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueBoxRow(item: DueBox, status: RowStatus, lockedBy: Int?, onClick: () -> Unit,
    modifier: Modifier = Modifier) {
    val color = boxColor(item.box)
    val alpha by animateFloatAsState(if (status == RowStatus.LOCKED) 0.5f else 1f, tween(350), label = "rowAlpha")
    val active = status == RowStatus.ACTIVE
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shadowElevation = if (active) 3.dp else 1.dp,
        border = if (active) BorderStroke(1.5.dp, color.copy(alpha = 0.6f)) else null,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxBadge(item.box, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Box ${item.box}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${Leitner.intervalLabel(item.box)} · ${item.count} ${if (item.count == 1) "word" else "words"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedVisibility(visible = status == RowStatus.LOCKED && lockedBy != null) {
                    Text(
                        "Unlocks after Box $lockedBy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            AnimatedContent(
                targetState = status,
                transitionSpec = {
                    (fadeIn(tween(250)) + scaleIn(tween(250))) togetherWith (fadeOut(tween(150)) + scaleOut(tween(150)))
                },
                label = "rowIcon",
            ) { st ->
                val on = st == RowStatus.ACTIVE
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (on) color else MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant
                    when (st) {
                        RowStatus.ACTIVE -> Icon(Icons.Rounded.PlayArrow, "Review", tint = Color.White)
                        RowStatus.LOCKED -> Icon(Icons.Rounded.Lock, "Locked", tint = muted,
                            modifier = Modifier.size(20.dp))
                        RowStatus.UPCOMING ->
                            Icon(Icons.Rounded.Schedule, "Upcoming", tint = muted, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDayHint(d: DayData, modifier: Modifier = Modifier) {
    val (emoji, text) = when {
        d.day < d.today -> "🗓️" to "This day has passed"
        d.day > d.today -> "😌" to "No boxes on this day"
        d.totalActive == 0 -> "✍️" to "Add words with the + button"
        else -> "🎉" to "No boxes left for today"
    }
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text(emoji, fontSize = 44.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DayView(s: CalendarUiState, onShift: (Int) -> Unit, onToday: () -> Unit, onBoxClick: (DueBox,
    Long) -> Unit) {
    val data = DayData(s.selectedDay, s.today, s.dayBoxes, s.selectedStat, s.totalActive)
    val date = LocalDate.ofEpochDay(s.selectedDay)
    Column(Modifier.fillMaxSize().horizontalSwipe(onShift)) {
        DateHeader(
            title = Dates.dayTitle(s.selectedDay, s.today),
            subtitle = Dates.monthDay(s.selectedDay),
            badgeTop = CalendarText.weekdayShort(date),
            badgeMain = date.dayOfMonth.toString(),
            isCurrent = s.selectedDay == s.today,
            onPrev = { onShift(-1) },
            onNext = { onShift(1) },
            onToday = onToday,
        )
        AnimatedContent(
            targetState = data,
            contentKey = { it.day },
            transitionSpec = {
                val dir = if (targetState.day > initialState.day) 1 else -1
                (slideInHorizontally(tween(280)) { dir * it / 3 } + fadeIn(tween(280))) togetherWith
                    (slideOutHorizontally(tween(280)) { -dir * it / 3 } + fadeOut(tween(180)))
            },
            modifier = Modifier.weight(1f),
            label = "day",
        ) { d ->
            if (d.boxes.isEmpty()) {
                EmptyDayHint(d)
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(d.boxes.sortedByDescending { it.box }, key = { it.box }) { b ->
                        DueBoxRow(
                            item = b,
                            status = rowStatus(b.box, d.day, d.today, d.boxes),
                            lockedBy = activeBox(d.boxes),
                            onClick = { onBoxClick(b, d.day) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthView(
    s: CalendarUiState,
    onShiftMonth: (Int) -> Unit,
    onSelect: (Long) -> Unit,
    onToday: () -> Unit,
    onBoxClick: (DueBox, Long) -> Unit,
) {
    val todayDate = LocalDate.ofEpochDay(s.today)
    val todayMonth = YearMonth.from(todayDate)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            DateHeader(
                title = CalendarText.monthName(s.month),
                subtitle = CalendarText.monthDistance(s.month, todayMonth),
                badgeTop = s.month.year.toString(),
                badgeMain = CalendarText.monthShort(s.month),
                isCurrent = s.month == todayMonth && s.selectedDay == s.today,
                onPrev = { onShiftMonth(-1) },
                onNext = { onShiftMonth(1) },
                onToday = onToday,
            )
        }
        item(key = "grid") {
            AnimatedContent(
                targetState = s.month to s.cells,
                contentKey = { it.first },
                transitionSpec = {
                    val dir = if (targetState.first > initialState.first) 1 else -1
                    (slideInHorizontally(tween(300)) { dir * it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(300)) { -dir * it / 2 } + fadeOut(tween(200)))
                },
                modifier = Modifier.horizontalSwipe(onShiftMonth),
                label = "month",
            ) { (_, cells) ->
                MonthGrid(cells, todayDate, LocalDate.ofEpochDay(s.selectedDay)) { onSelect(it.toEpochDay()) }
            }
        }
        item(key = "selected") {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(Dates.dayTitle(s.selectedDay, s.today), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Text(
                    Dates.monthDay(s.selectedDay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (s.dayBoxes.isEmpty()) {
            item(key = "empty") {
                Text(
                    if (s.selectedDay < s.today) "This day has passed." else "No boxes on this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp),
                )
            }
        }
        items(s.dayBoxes.sortedByDescending { it.box }, key = { "box-${it.box}" }) { b ->
            DueBoxRow(
                item = b,
                status = rowStatus(b.box, s.selectedDay, s.today, s.dayBoxes),
                lockedBy = activeBox(s.dayBoxes),
                onClick = { onBoxClick(b, s.selectedDay) },
                modifier = Modifier.padding(horizontal = 16.dp).animateItem(),
            )
        }
    }
}
