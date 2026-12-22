package com.mctech.learnit.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.ui.theme.BrandBrush
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class CalendarMode { DAY, MONTH }

/** Day / Month switch. */
@Composable
fun CalendarModeToggle(mode: CalendarMode, onChange: (CalendarMode) -> Unit, modifier: Modifier = Modifier) {
    IconSegments(
        options = CalendarMode.entries,
        selected = mode,
        icon = { if (it == CalendarMode.DAY) Icons.Rounded.Today else Icons.Rounded.CalendarMonth },
        description = { if (it == CalendarMode.DAY) "Day" else "Month" },
        onSelect = onChange,
        modifier = modifier,
    )
}

object CalendarText {
    private val L = Locale.ENGLISH
    val weekStart: DayOfWeek = DayOfWeek.MONDAY
    val weekdayLabels: List<String> = (0L..6L).map { weekStart.plus(it).getDisplayName(TextStyle.SHORT, L) }

    /** First cell of a 6x7 grid. */
    fun gridStart(ym: YearMonth): LocalDate {
        val first = ym.atDay(1)
        return first.minusDays(((first.dayOfWeek.value - weekStart.value + 7) % 7).toLong())
    }

    fun weekdayShort(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.SHORT, L)
    fun monthName(ym: YearMonth): String = ym.month.getDisplayName(TextStyle.FULL, L)
    fun monthShort(ym: YearMonth): String = ym.month.getDisplayName(TextStyle.SHORT, L)

    fun monthDistance(ym: YearMonth, current: YearMonth): String {
        val n = ChronoUnit.MONTHS.between(current, ym)
        return when {
            n == 0L -> "This month"
            n == 1L -> "Next month"
            n == -1L -> "Last month"
            n > 0 -> "In $n months"
            else -> "${-n} months ago"
        }
    }
}

/** Date header with navigation. */
@Composable
fun DateHeader(
    title: String,
    subtitle: String?,
    badgeTop: String,
    badgeMain: String,
    isCurrent: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.16f),
                    scheme.tertiary.copy(alpha = 0.10f)))
            )
            .horizontalSwipe { if (it > 0) onNext() else onPrev() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous") }
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onToday).padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .size(48.dp)
                    .shadow(if (isCurrent) 6.dp else 0.dp, shape)
                    .clip(shape)
                    .then(if (isCurrent) Modifier.background(BrandBrush) else Modifier.background(scheme.surface)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val ink = if (isCurrent) Color.White else scheme.primary
                Text(
                    badgeTop.uppercase(),
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = ink.copy(alpha = 0.85f),
                    maxLines = 1,
                )
                Text(
                    badgeMain,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCurrent) Color.White else scheme.onSurface,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimatedVisibility(visible = !isCurrent, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            Box(
                Modifier
                    .padding(start = 4.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(scheme.primary)
                    .clickable(onClick = onToday),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Back to today",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next") }
    }
}

/** Swipe: +1 next, -1 previous. */
@Composable
fun Modifier.horizontalSwipe(onSwipe: (Int) -> Unit): Modifier {
    val callback by rememberUpdatedState(onSwipe)
    return pointerInput(Unit) {
        val threshold = 56.dp.toPx()
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (total > threshold) callback(-1) else if (total < -threshold) callback(1) },
            onHorizontalDrag = { change, amount ->
                change.consume()
                total += amount
            },
        )
    }
}

data class Summary(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val progress: Float? = null,
    val label: String? = null,
)

/** Slim day summary. */
@Composable
fun SummaryStrip(s: Summary, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(BrandBrush)
            .padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(s.emoji, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                s.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (s.progress != null) {
            Spacer(Modifier.width(10.dp))
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { s.progress },
                    modifier = Modifier.size(34.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeWidth = 3.dp,
                )
                Text(
                    s.label ?: "${(s.progress * 100).toInt()}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** One month grid cell. */
data class GridCell(
    val date: LocalDate,
    val inMonth: Boolean,
    val dots: List<Color>,
    val check: Color? = null,
)

@Composable
fun MonthGrid(cells: List<GridCell>, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth()) {
            CalendarText.weekdayLabels.forEach { label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { DayCell(it, it.date == today, it.date == selected, onSelect, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(cell: GridCell, isToday: Boolean, isSelected: Boolean, onSelect: (LocalDate) -> Unit,
    modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (isSelected && !isToday) scheme.primaryContainer else Color.Transparent, label = "cellBg",
    )
    Column(
        modifier
            .height(62.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable { onSelect(cell.date) }
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(if (isToday) scheme.primary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isToday -> scheme.onPrimary
                    !cell.inMonth -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
                    else -> scheme.onSurface
                },
            )
        }
        Spacer(Modifier.height(5.dp))
        if (cell.check != null) {
            Icon(Icons.Rounded.Check, contentDescription = "Done", tint = cell.check, modifier = Modifier.size(13.dp))
        } else if (cell.dots.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                cell.dots.take(4).forEach { c ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(c.copy(alpha = if (cell.inMonth) 1f else 0.4f))
                    )
                }
            }
            if (cell.dots.size > 4) {
                Text("+${cell.dots.size - 4}", fontSize = 9.sp, lineHeight = 10.sp, color = scheme.onSurfaceVariant)
            }
        }
    }
}
