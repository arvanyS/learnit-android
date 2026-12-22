package com.mctech.learnit.knowledges.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.DayLayout
import com.mctech.learnit.knowledges.data.ItemKind
import com.mctech.learnit.knowledges.data.Status
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.inkFor
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.MissedAmber
import com.mctech.learnit.ui.theme.WrongRed
import com.mctech.learnit.ui.theme.darker
import java.time.LocalDate

/** A day's items in one category. */
class CategoryGroup(val key: String, val category: Category?, val manual: Boolean, val items: List<DayItem>) {
    val title: String get() = when {
        manual -> "One-off reviews"
        category != null -> category.name
        else -> "Uncategorized"
    }
    val emoji: String get() = when {
        manual -> "📌"
        category != null -> category.emoji
        else -> "🏷️"
    }
}

/** Groups items in Library order. */
fun groupByCategory(items: List<DayItem>, categories: List<Category>): List<CategoryGroup> {
    val (manual, sets) = items.partition { it.kind == ItemKind.MANUAL }
    val known = categories.map { it.id }.toSet()
    val order: List<Category?> = categories + listOf(null)
    return order.mapNotNull { c ->
        val list = sets.filter { if (c == null) it.categoryId == null || it.categoryId !in known else it.categoryId == c.id }
        if (list.isEmpty()) null else CategoryGroup("cat-${c?.id ?: "none"}", c, false, list)
    } + listOfNotNull(manual.takeIf { it.isNotEmpty() }?.let { CategoryGroup("cat-manual", null, true, it) })
}

/** Row callbacks. */
class RowActions(
    val today: LocalDate,
    val category: (Int?) -> Category?,
    val onMark: (DayItem, Boolean) -> Unit,
    val onOpen: (DayItem) -> Unit,
)

const val MISSED_KEY = "missed"

/** One category group. */
@Composable
fun CategoryGroupCard(
    title: String,
    emoji: String,
    items: List<DayItem>,
    actions: RowActions,
    style: DayLayout,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    hiddenDone: Int = 0,
) {
    val done = items.count { it.status != Status.PENDING } + hiddenDone
    val total = items.size + hiddenDone
    val accent = MaterialTheme.colorScheme.primary
    ItemGroup(
        style = style,
        title = title,
        subtitle = "$total ${if (total == 1) "item" else "items"} · $done done",
        counter = "$done/$total",
        allDone = total > 0 && done == total,
        progress = if (total == 0) 0f else done.toFloat() / total,
        accent = accent,
        track = accent.copy(alpha = 0.16f),
        leading = { size ->
            Box(
                Modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.32f))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Text(emoji, fontSize = if (size >= 36.dp) 20.sp else 15.sp)
            }
        },
        items = items,
        actions = actions,
        showDate = false,
        collapsed = collapsed,
        onToggle = onToggle,
        modifier = modifier,
    )
}

/** Missed reviews card. */
@Composable
fun MissedCard(
    items: List<DayItem>,
    actions: RowActions,
    style: DayLayout,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemGroup(
        style = style,
        title = "Missed reviews",
        subtitle = "${items.size} ${if (items.size == 1) "set" else "sets"} from earlier days · catch up now",
        counter = items.size.toString(),
        allDone = false,
        progress = null,
        accent = MissedAmber,
        track = MissedAmber.copy(alpha = 0.16f),
        leading = { size ->
            Box(
                Modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.32f))
                    .background(Brush.linearGradient(listOf(MissedAmber, MissedAmber.darker(0.25f)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(size * 0.6f))
            }
        },
        items = items,
        actions = actions,
        showDate = true,
        collapsed = collapsed,
        onToggle = onToggle,
        modifier = modifier,
    )
}

@Composable
private fun ItemGroup(
    style: DayLayout,
    title: String,
    subtitle: String,
    counter: String,
    allDone: Boolean,
    progress: Float?,
    accent: Color,
    track: Color,
    leading: @Composable (Dp) -> Unit,
    items: List<DayItem>,
    actions: RowActions,
    showDate: Boolean,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slim = style == DayLayout.COMPACT || style == DayLayout.GRID
    val chevron by animateFloatAsState(if (collapsed) -90f else 0f, label = "chevron")
    GroupSurface(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(
                    start = if (slim) 12.dp else 14.dp,
                    end = if (slim) 8.dp else 6.dp,
                    top = if (slim) 8.dp else 12.dp,
                    bottom = if (slim) 8.dp else 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading(if (slim) 28.dp else 40.dp)
            Spacer(Modifier.width(if (slim) 10.dp else 12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = if (slim) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!slim) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                allDone -> Pill(if (slim) "✓" else "✓ Done", CorrectGreen)
                slim -> Text(
                    counter,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = if (collapsed) "Expand" else "Collapse",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(chevron),
            )
        }
        if (progress != null) {
            ThinProgressBar(
                fraction = progress,
                color = accent,
                trackColor = track,
                height = if (slim) 3.dp else 4.dp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column {
                when (style) {
                    DayLayout.GRID -> ItemGrid(items, actions, showDate)
                    DayLayout.COMPACT -> {
                        Spacer(Modifier.height(4.dp))
                        items.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(
                                Modifier.padding(start = 50.dp, end = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                            CompactRow(item, actions, showDate)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    else -> {
                        Spacer(Modifier.height(6.dp))
                        items.forEachIndexed { i, item ->
                            if (i > 0) HorizontalDivider(
                                Modifier.padding(start = 62.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                            ItemRow(item, actions, showDate)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
        if (collapsed && progress != null) Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun GroupSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
    ) {
        Column { content() }
    }
}

fun kindLabel(item: DayItem): String = when (item.kind) {
    ItemKind.LEARN -> "Learning day"
    ItemKind.REVIEW -> "Review ${item.step}/${item.steps} · +${item.offset}d"
    ItemKind.MANUAL -> "One-off review"
}

/** Step badge. */
@Composable
fun StepMark(item: DayItem, size: Dp = 36.dp) {
    val ink = inkFor(item.color)
    val icon = size * 0.55f
    Box(
        Modifier
            .height(size)
            .widthIn(min = size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(Color(item.color).copy(alpha = 0.18f))
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            item.kind == ItemKind.LEARN -> Icon(Icons.Rounded.Lightbulb, null, tint = ink,
                modifier = Modifier.size(icon))
            item.kind == ItemKind.MANUAL -> Icon(Icons.Rounded.PushPin, null, tint = ink,
                modifier = Modifier.size(icon * 0.9f))
            item.isLastReview && item.status == Status.DONE ->
                Icon(Icons.Rounded.EmojiEvents, null, tint = ink, modifier = Modifier.size(icon))
            else -> Text(
                "+${item.offset}",
                style = when {
                    size >= 34.dp && (item.offset ?: 0) >= 1000 -> MaterialTheme.typography.labelSmall
                    size >= 34.dp -> MaterialTheme.typography.labelMedium
                    size < 28.dp && (item.offset ?: 0) >= 1000 -> MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp)
                    size < 28.dp && (item.offset ?: 0) >= 100 -> MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                    (item.offset ?: 0) >= 1000 -> MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                    else -> MaterialTheme.typography.labelSmall
                },
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ItemRow(item: DayItem, actions: RowActions, showDate: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val cat = actions.category(item.categoryId)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { actions.onOpen(item) }
            .padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepMark(item, 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (item.status == Status.PENDING) scheme.onSurface else scheme.onSurface.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildAnnotatedString {
                when (item.status) {
                    Status.DONE -> withStyle(SpanStyle(color = CorrectGreen, fontWeight = FontWeight.SemiBold)) {
                        append(if (item.kind == ItemKind.LEARN) "Learned" else "Remembered")
                    }
                    Status.FAILED -> withStyle(SpanStyle(color = WrongRed, fontWeight = FontWeight.SemiBold)) {
                        append(if (item.kind == ItemKind.MANUAL) "Forgot" else "Forgot · started over")
                    }
                    Status.PENDING -> append(kindLabel(item))
                }
                if (showDate) append(" · ${Dates.relative(item.date, actions.today)}")
                if (cat != null) append(" · ${cat.emoji} ${cat.name}")
                if (item.round > 1 && item.kind == ItemKind.REVIEW && item.status == Status.PENDING) {
                    append(" · round ${item.round}")
                }
            }
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        CheckButtons(item, actions)
    }
}

/** Compact row. */
@Composable
fun CompactRow(item: DayItem, actions: RowActions, showDate: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val cat = actions.category(item.categoryId)
    val pending = item.status == Status.PENDING
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clickable { actions.onOpen(item) }
            .padding(start = 12.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepMark(item, 28.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (pending) FontWeight.SemiBold else FontWeight.Normal,
                color = if (pending) scheme.onSurface else scheme.onSurface.copy(alpha = 0.55f),
                textDecoration = if (item.status == Status.DONE) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showDate) {
                Text(
                    Dates.relative(item.date, actions.today),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (cat != null) {
            Text(cat.emoji, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.width(4.dp))
        CheckButtons(item, actions, size = 30.dp, gap = 6.dp)
    }
}

/** Grid tiles. */
@Composable
private fun ItemGrid(items: List<DayItem>, actions: RowActions, showDate: Boolean) {
    BoxWithConstraints(Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)) {
        val columns = (maxWidth / 100.dp).toInt().coerceIn(2, 6)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { GridTile(it, actions, showDate, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun GridTile(item: DayItem, actions: RowActions, showDate: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val pending = item.status == Status.PENDING
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(item.color).copy(alpha = if (pending) 0.13f else 0.06f))
            .clickable { actions.onOpen(item) }
            .padding(start = 7.dp, end = 5.dp, top = 8.dp, bottom = 5.dp),
    ) {
        Text(
            item.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (pending) scheme.onSurface else scheme.onSurface.copy(alpha = 0.5f),
            textDecoration = if (item.status == Status.DONE) TextDecoration.LineThrough else null,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (showDate) {
            Text(
                Dates.relative(item.date, actions.today),
                style = MaterialTheme.typography.labelSmall,
                color = MissedAmber,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepMark(item, 24.dp)
            Spacer(Modifier.weight(1f))
            CheckButtons(item, actions, size = 28.dp, gap = 4.dp)
        }
    }
}

@Composable
fun CheckButtons(item: DayItem, actions: RowActions, size: Dp = 36.dp, gap: Dp = 8.dp) {
    val future = item.date.isAfter(actions.today)
    if (future) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { actions.onMark(item, true) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Schedule,
                contentDescription = "Upcoming",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size / 2),
            )
        }
        return
    }
    val dim = !item.current && item.status != Status.FAILED
    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        if (item.kind != ItemKind.LEARN) {
            RoundToggle(
                icon = Icons.Rounded.Close,
                description = "Forgot",
                color = WrongRed,
                active = item.status == Status.FAILED,
                dimmed = dim || item.status == Status.DONE,
                haptic = HapticFeedbackType.LongPress,
                size = size,
            ) { actions.onMark(item, false) }
        }
        RoundToggle(
            icon = Icons.Rounded.Check,
            description = "Remembered",
            color = CorrectGreen,
            active = item.status == Status.DONE,
            dimmed = dim || item.status == Status.FAILED,
            haptic = HapticFeedbackType.TextHandleMove,
            size = size,
        ) { actions.onMark(item, true) }
    }
}

@Composable
private fun RoundToggle(
    icon: ImageVector,
    description: String,
    color: Color,
    active: Boolean,
    dimmed: Boolean,
    haptic: HapticFeedbackType,
    size: Dp,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(
        when {
            active -> color
            dimmed -> color.copy(alpha = 0.06f)
            else -> color.copy(alpha = 0.14f)
        },
        label = "toggleBg",
    )
    val tint by animateColorAsState(
        when {
            active -> Color.White
            dimmed -> color.copy(alpha = 0.4f)
            else -> color
        },
        label = "toggleTint",
    )
    val scale by animateFloatAsState(
        if (active) 1f else 0.9f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "toggleScale",
    )
    Box(
        Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(bg)
            .clickable {
                haptics.performHapticFeedback(haptic)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(size * 0.56f))
    }
}
