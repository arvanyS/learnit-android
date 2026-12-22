package com.mctech.learnit.knowledges.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.AppData
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.ItemKind
import com.mctech.learnit.knowledges.data.Status
import com.mctech.learnit.knowledges.data.TextMark
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.components.ColorBadge
import com.mctech.learnit.knowledges.ui.editor.forRich
import com.mctech.learnit.knowledges.ui.editor.richAnnotated
import com.mctech.learnit.knowledges.ui.components.Pill
import com.mctech.learnit.knowledges.ui.components.groupByCategory
import com.mctech.learnit.knowledges.ui.components.kindLabel
import com.mctech.learnit.knowledges.ui.inkFor
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.MissedAmber
import com.mctech.learnit.ui.theme.WrongRed
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.launch

/** One item at a time. */
@Composable
fun FocusView(vm: AppViewModel, day: LocalDate, modifier: Modifier = Modifier) {
    val today = vm.today
    if (day.isAfter(today)) {
        val n = vm.itemsFor(day).size
        FocusMessage(
            emoji = "⏳",
            title = "Not due yet",
            text = if (n == 0) "Nothing is scheduled on this day."
            else "$n ${if (n == 1) "item is" else "items are"} scheduled ${Dates.distance(day, today)}. " +
                "Focus mode works on today and earlier days.",
            modifier = modifier,
        ) {
            TextButton(onClick = vm::goToToday) { Text("Go to today") }
        }
        return
    }

    val items = vm.itemsFor(day)
    val missed = if (day == today) vm.missed() else emptyList()
    val markable = (missed + groupByCategory(items, vm.data.categories).flatMap { it.items })
        .filter { it.status == Status.PENDING && it.current }

    var deferred by remember(day) { mutableStateOf(listOf<String>()) }
    var prefer by remember(day) { mutableStateOf<String?>(null) }
    val history = remember(day) { mutableStateListOf<Pair<AppData, String>>() }

    val ordered = markable.filter { it.key !in deferred } +
        deferred.mapNotNull { k -> markable.find { it.key == k } }
    val current = ordered.find { it.key == prefer } ?: ordered.firstOrNull()

    // Count missed marked here.
    val dayKeys = items.mapTo(HashSet()) { it.key }
    val done = items.count { it.status != Status.PENDING } + history.count { it.second !in dayKeys }
    val remaining = markable.size

    fun act(item: DayItem, ok: Boolean) {
        history.add(vm.data to item.key)
        prefer = null
        vm.mark(item, ok, quiet = true)
    }

    fun undo() {
        val (snap, key) = history.removeAt(history.lastIndex)
        vm.restore(snap)
        deferred = deferred - key
        prefer = key
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Progress
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (remaining == 0) "Done" else "$remaining left",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$done marked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ThinProgressBar(
            fraction = if (done + remaining == 0) 0f else done.toFloat() / (done + remaining),
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(14.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = current,
                contentKey = { it?.key },
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.92f)) togetherWith fadeOut(tween(120))
                },
                label = "focusCard",
            ) { item ->
                if (item == null) {
                    FocusMessage(
                        emoji = if (done > 0) "🎉" else "😌",
                        title = if (done > 0) "All done!" else "Nothing to review",
                        text = when {
                            done > 0 && day == today -> "Every item for today is marked. See you tomorrow."
                            done > 0 -> "Every item on this day is marked."
                            else -> "There's nothing left to mark on this day."
                        },
                    ) {}
                } else {
                    SwipeCard(
                        item = item,
                        vm = vm,
                        isMissed = item.date != day,
                        onSwipe = { ok -> act(item, ok) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (current != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (current.kind != ItemKind.LEARN) {
                    BigButton("Forgot", Icons.Rounded.Close, WrongRed, Modifier.weight(1f)) { act(current, false) }
                }
                BigButton(
                    if (current.kind == ItemKind.LEARN) "Learned" else "Remembered",
                    Icons.Rounded.Check,
                    CorrectGreen,
                    Modifier.weight(1f),
                ) { act(current, true) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = ::undo, enabled = history.isNotEmpty()) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Undo")
            }
            Spacer(Modifier.weight(1f))
            if (current != null) {
                Text(
                    if (current.kind == ItemKind.LEARN) "swipe → learned" else "← forgot · remembered →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
            }
            TextButton(
                onClick = {
                    val k = current?.key ?: return@TextButton
                    prefer = null
                    deferred = deferred - k + k
                },
                enabled = remaining > 1,
            ) {
                Text("Skip")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SwipeCard(item: DayItem, vm: AppViewModel, isMissed: Boolean, onSwipe: (Boolean) -> Unit) {
    val offset = remember(item.key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val swipe by rememberUpdatedState(onSwipe)
    val canFail = item.kind != ItemKind.LEARN
    val details = if (item.kind == ItemKind.MANUAL) vm.manual(item.setId)?.details else vm.set(item.setId)?.details
    val detailsMarks = (if (item.kind == ItemKind.MANUAL) vm.manual(item.setId)?.detailsMarks
        else vm.set(item.setId)?.detailsMarks).orEmpty()
    val cat = vm.category(item.categoryId)
    val ink = inkFor(item.color)
    var reading by remember(item.key) { mutableStateOf(false) }

    if (reading && !details.isNullOrBlank()) {
        DetailsReader(
            item = item,
            details = details,
            marks = detailsMarks,
            canFail = canFail,
            onDismiss = { reading = false },
            onMark = { ok -> reading = false; swipe(ok) },
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(item.key) {
                val threshold = size.width * 0.28f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val x = offset.value
                        scope.launch {
                            when {
                                x > threshold -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    offset.animateTo(size.width * 1.2f, tween(180))
                                    swipe(true)
                                }
                                x < -threshold && canFail -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    offset.animateTo(-size.width * 1.2f, tween(180))
                                    swipe(false)
                                }
                                else -> offset.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        val next = offset.value + amount
                        scope.launch { offset.snapTo(if (!canFail && next < 0f) next * 0.25f else next) }
                    },
                )
            }
            .graphicsLayer {
                translationX = offset.value
                rotationZ = offset.value / 45f
            },
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            shadowElevation = 3.dp,
        ) {
            Column(
                Modifier.background(
                    Brush.verticalGradient(
                        0f to Color(item.color).copy(alpha = 0.22f),
                        0.45f to Color(item.color).copy(alpha = 0.04f),
                        1f to Color.Transparent,
                    )
                )
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorBadge(item.color, size = 48.dp) {
                            Text(
                                when (item.kind) {
                                    ItemKind.LEARN -> "💡"
                                    ItemKind.MANUAL -> "📌"
                                    ItemKind.REVIEW -> "+${item.offset}"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = when {
                                    item.kind != ItemKind.REVIEW -> 21.sp
                                    (item.offset ?: 0) >= 1000 -> 12.sp
                                    else -> 16.sp
                                },
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                cat?.let { "${it.emoji} ${it.name}" }
                                    ?: if (item.kind == ItemKind.MANUAL) "📌 One-off" else "No category",
                                style = MaterialTheme.typography.labelLarge,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                kindLabel(item) + if (item.round > 1 && item.kind == ItemKind.REVIEW) " · round ${item.round}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { vm.openDetail(item) }) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "Details & history",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isMissed) Pill("Missed · ${Dates.relative(item.date, vm.today).lowercase()}", MissedAmber)
                        if (item.isLastReview) Pill("🏆 Last review",
                            CorrectGreen)
                    }
                    if (!details.isNullOrBlank()) {
                        Spacer(Modifier.height(14.dp))
                        // Details fill the card.
                        var clipped by remember(item.key) { mutableStateOf(false) }
                        Column(
                            Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { reading = true }
                                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                        ) {
                            Text(
                                richAnnotated(details, detailsMarks),
                                style = MaterialTheme.typography.bodyMedium.forRich(detailsMarks),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { clipped = it.hasVisualOverflow },
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (clipped) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.OpenInFull,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Read all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // Swipe stamps
        val x = offset.value
        if (abs(x) > 8f) {
            val ok = x > 0
            val alpha = (abs(x) / 300f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .align(if (ok) Alignment.TopStart else Alignment.TopEnd)
                    .padding(28.dp)
                    .graphicsLayer { this.alpha = alpha; rotationZ = if (ok) -12f else 12f }
                    .clip(RoundedCornerShape(12.dp))
                    .background((if (ok) CorrectGreen else WrongRed).copy(alpha = 0.92f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    if (ok) (if (canFail) "REMEMBERED" else "LEARNED") else "FORGOT",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
            }
        }
    }
}

/** Full details sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsReader(
    item: DayItem,
    details: String,
    marks: List<TextMark>,
    canFail: Boolean,
    onDismiss: () -> Unit,
    onMark: (Boolean) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxHeight(0.92f)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                Spacer(Modifier.width(4.dp))
                ColorBadge(item.color, size = 30.dp) {}
                Spacer(Modifier.width(10.dp))
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                SelectionContainer {
                    Text(
                        richAnnotated(details, marks),
                        style = MaterialTheme.typography.bodyLarge.forRich(marks),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            }
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (canFail) BigButton("Forgot", Icons.Rounded.Close, WrongRed,
                    Modifier.weight(1f)) { onMark(false) }
                BigButton(
                    if (canFail) "Remembered" else "Learned",
                    Icons.Rounded.Check,
                    CorrectGreen,
                    Modifier.weight(1f),
                ) { onMark(true) }
            }
        }
    }
}

@Composable
private fun BigButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Button(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FocusMessage(
    emoji: String,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 40.sp) }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        action()
    }
}
