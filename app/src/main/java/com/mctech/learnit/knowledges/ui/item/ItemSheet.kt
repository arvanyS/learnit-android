package com.mctech.learnit.knowledges.ui.item

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.data.DayItem
import com.mctech.learnit.knowledges.data.ItemKind
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.data.Status
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.editor.RichDetailsViewer
import com.mctech.learnit.knowledges.ui.editor.forRich
import com.mctech.learnit.knowledges.ui.editor.richAnnotated
import com.mctech.learnit.knowledges.ui.Dates
import com.mctech.learnit.knowledges.ui.DetailRef
import com.mctech.learnit.knowledges.ui.components.ColorBadge
import com.mctech.learnit.knowledges.ui.components.Pill
import com.mctech.learnit.knowledges.ui.inkFor
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.WrongRed
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(vm: AppViewModel, ref: DetailRef, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }

    val set = if (!ref.manual) vm.set(ref.id) else null
    val manual = if (ref.manual) vm.manual(ref.id) else null
    if (set == null && manual == null) {
        LaunchedEffect(ref) { onDismiss() }
        return
    }
    val name = set?.name ?: manual!!.name
    val color = set?.color ?: manual!!.color
    val details = set?.details ?: manual!!.details
    val detailsMarks = set?.detailsMarks ?: manual!!.detailsMarks
    val cat = vm.category(set?.categoryId ?: manual?.categoryId)
    val today = vm.today

    if (reading && details.isNotBlank()) {
        RichDetailsViewer(name, details, detailsMarks, onClose = { reading = false })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorBadge(color, size = 56.dp) {
                    Icon(
                        if (manual != null) Icons.Rounded.PushPin
                        else if (Schedule.isMastered(set!!)) Icons.Rounded.EmojiEvents
                        else Icons.Rounded.Lightbulb,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(if (cat != null) "${cat.emoji} ${cat.name}" else "No category", inkFor(color))
                        Pill(if (manual != null) "One-off" else "Learning set",
                            MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Details; tap to expand.
            Surface(
                onClick = { reading = true },
                enabled = details.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Details", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        if (details.isNotBlank()) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "Read full screen",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (details.isBlank()) {
                        Text(
                            "No details yet. Tap Edit to add notes, examples, formulas or links.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            richAnnotated(details, detailsMarks),
                            style = MaterialTheme.typography.bodyLarge.forRich(detailsMarks),
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (set != null) {
                val done = Schedule.doneInRound(set)
                val marks = Schedule.marks(set)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Round ${set.round}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$done of ${set.reviewCount} reviews remembered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ThinProgressBar(done.toFloat() / set.reviewCount, inkFor(color))
                    if (set.pastCycles.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Started over ${set.pastCycles.size}× · first learned ${Dates.tiny(LocalDate.parse(set.date))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WrongRed,
                        )
                    }
                }

                // Timeline, newest first
                marks.groupBy { it.round }.toSortedMap(compareByDescending { it }).forEach { (round, list) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (round == set.round) "Current round" else "Round $round",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (round == set.round) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        list.forEach { TimelineRow(it, today) }
                    }
                }
            } else if (manual != null) {
                val d = Schedule.parse(manual.date) ?: today
                val item = Schedule.manualItem(manual)
                Column {
                    Text("Scheduled", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                    if (item != null) TimelineRow(item, today) else Text(Dates.full(d))
                }
            }

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (set != null) {
                    OutlinedButton(onClick = { confirmRestart = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start over")
                    }
                }
                Button(onClick = { vm.openEditor(ref) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }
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

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Delete “$name”?") },
            text = { Text(if (set != null) "Its whole schedule and history will be removed." else "This review will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (set != null) vm.deleteSet(set.id) else vm.deleteManual(manual!!.id)
                    onDismiss()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
    if (confirmRestart && set != null) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            icon = { Icon(Icons.Rounded.RestartAlt, null) },
            title = { Text("Start “$name” over?") },
            text = { Text("A new round starts today with reviews at +1, +3, +7, +15, +30, +60, +120 and +240 days. History is kept.") },
            confirmButton = {
                TextButton(onClick = { confirmRestart = false; vm.restartSet(set.id) }) { Text("Start over") }
            },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TimelineRow(item: DayItem, today: LocalDate) {
    val scheme = MaterialTheme.colorScheme
    val isToday = item.date == today
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isToday) scheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (icon, tint, bg) = when {
            item.status == Status.DONE -> Triple(Icons.Rounded.Check, Color.White, CorrectGreen)
            item.status == Status.FAILED -> Triple(Icons.Rounded.Close, Color.White, WrongRed)
            item.date.isAfter(today) -> Triple(Icons.Rounded.Schedule, scheme.onSurfaceVariant,
                scheme.surfaceContainerHighest)
            else -> Triple(null, scheme.onSurfaceVariant, scheme.surfaceContainerHighest)
        }
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            when (item.kind) {
                ItemKind.LEARN -> "Learning day"
                ItemKind.REVIEW -> "Review ${item.step} · +${item.offset}d"
                ItemKind.MANUAL -> "One-off review"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (isToday) "Today" else Dates.short(item.date),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
    }
}
