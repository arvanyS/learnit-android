package com.mctech.learnit.words.ui.boxes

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.ui.theme.LearnedGold
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.words.domain.Dates
import com.mctech.learnit.words.domain.Leitner
import com.mctech.learnit.words.ui.components.BoxBadge
import kotlin.math.roundToInt

@Composable
fun BoxesTab(onOpenBox: (box: Int) -> Unit) {
    val vm = appViewModel { c -> BoxesViewModel(c.repository, createSavedStateHandle()) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snack = rememberSnack()
    LaunchedEffect(Unit) { vm.messages.collect { snack(it) } }
    val s = state
    if (s == null) {
        Box(Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "distribution") { DistributionCard(s) }
        items(s.boxes, key = { it.box }) { info ->
            BoxRow(
                info = info,
                maxCount = s.maxCount,
                today = s.today,
                onClick = { onOpenBox(info.box) },
                modifier = Modifier.animateItem(),
            )
        }
        item(key = "learned") {
            LearnedRow(s.learned, s.maxCount, onClick = { onOpenBox(Leitner.LEARNED) },
                modifier = Modifier.animateItem())
        }
        item(key = "manage") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .animateItem(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = vm::addBox,
                    enabled = s.boxCount < Leitner.MAX_BOX_COUNT,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add box")
                }
                OutlinedButton(
                    onClick = vm::removeBox,
                    enabled = s.boxCount > 1,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove box")
                }
            }
        }
        item(key = "hint") {
            Text(
                "New words always start in Box 1. A correct answer moves a word one box up, " +
                    "a miss sends it back to Box 1. After the last box it is learned.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun DistributionCard(s: BoxesUiState) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${s.total}", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (s.total == 1) "word" else "words",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Spacer(Modifier.weight(1f))
                val pct = if (s.total == 0) 0 else (s.learned * 100f / s.total).roundToInt()
                Column(horizontalAlignment = Alignment.End) {
                    Text("$pct%", style = MaterialTheme.typography.titleLarge, color = LearnedGold,
                        fontWeight = FontWeight.Bold)
                    Text("learned", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))
            // Share per box
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                s.boxes.filter { it.count > 0 }.forEach { b ->
                    Box(
                        Modifier
                            .weight(b.count.toFloat())
                            .height(12.dp)
                            .background(boxColor(b.box))
                    )
                }
                if (s.learned > 0) {
                    Box(
                        Modifier
                            .weight(s.learned.toFloat())
                            .height(12.dp)
                            .background(LearnedGold)
                    )
                }
            }
            if (s.total == 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "No words yet — tap + to add some.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoxRow(
    info: BoxInfo,
    maxCount: Int,
    today: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = boxColor(info.box)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxBadge(info.box, size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Box ${info.box}", style = MaterialTheme.typography.titleMedium)
                    if (info.due > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${info.due} due",
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                val next = when {
                    info.count == 0 -> "Empty"
                    info.nextReview == null -> ""
                    info.nextReview <= today -> "Review today"
                    else -> "Next: ${Dates.relative(info.nextReview, today)}"
                }
                Text(
                    "${Leitner.intervalLabel(info.box)} · $next",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                ThinProgressBar(fraction = info.count.toFloat() / maxCount, color = color)
            }
            Spacer(Modifier.width(14.dp))
            Text("${info.count}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LearnedRow(count: Int, maxCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = LearnedGold.copy(alpha = 0.12f),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxBadge(Leitner.LEARNED, size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Learned", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Words you've mastered · no more reviews",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                ThinProgressBar(fraction = count.toFloat() / maxCount, color = LearnedGold)
            }
            Spacer(Modifier.width(14.dp))
            Text("$count", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}
