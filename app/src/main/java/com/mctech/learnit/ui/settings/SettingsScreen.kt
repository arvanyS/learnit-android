package com.mctech.learnit.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mctech.learnit.data.ThemeMode
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.reminder.Reminders
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.words.domain.Leitner
import com.mctech.learnit.words.ui.components.BoxBadge
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(knowledges: AppViewModel, onBack: () -> Unit, onCategories: () -> Unit) {
    val context = LocalContext.current
    val vm = appViewModel { c -> SettingsViewModel(context.applicationContext, c.settings, c.backup) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val k = knowledges.settings
    val snack = rememberSnack()
    var confirmImport by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.messages.collect { snack(it) } }

    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        uri -> if (uri != null) vm.exportAll(uri, knowledges.exportJson(), knowledges.data.sets.size)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importAll(uri, knowledges::canImportJson, knowledges::importJson) { knowledges.data.sets.size }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        knowledges.updateSettings(knowledges.settings.copy(reminderOn = granted))
    }
    val today = LocalDate.now()

    Scaffold(
        topBar = { AppTopBar(title = "Settings", onBack = onBack) },
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Group("Appearance") {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.BrightnessAuto),
                            Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                            Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                        ).forEach { (mode, label, icon) ->
                            ThemeTile(label, icon, settings.themeMode == mode,
                                Modifier.weight(1f)) { vm.setTheme(mode) }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SwitchRow(
                            Icons.Rounded.Palette, "Wallpaper colors", "Use Material You colors from your wallpaper",
                            settings.dynamicColor, vm::setDynamicColor,
                        )
                    }
                }
            }
            item {
                Group("Words") {
                    SwitchRow(
                        Icons.Rounded.SkipNext, "Auto-advance", "Next card shortly after the meaning is shown",
                        settings.autoAdvance, vm::setAutoAdvance,
                    )
                }
            }
            item {
                Group("Knowledges") {
                    SwitchRow(Icons.Rounded.Notifications, "Daily reminder", "Only when something is waiting",
                        k.reminderOn) { on ->
                        if (on && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            knowledges.updateSettings(k.copy(reminderOn = on))
                        }
                    }
                    ActionRow(
                        Icons.Rounded.AccessTime, "Reminder time", "%02d:%02d".format(k.reminderHour, k.reminderMinute),
                        enabled = k.reminderOn,
                    ) { showTime = true }
                    SwitchRow(
                        Icons.Rounded.History, "Show missed reviews", "Unmarked reviews from earlier days appear on today",
                        k.showMissed,
                    ) { knowledges.updateSettings(k.copy(showMissed = it)) }
                    ActionRow(
                        Icons.Rounded.Category, "Categories",
                        "${knowledges.data.categories.size} categories · add, rename, color, reorder", onClick = onCategories,
                    )
                }
            }
            item {
                Group("Backup") {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    ActionRow(Icons.Rounded.FileUpload, "Export backup",
                        "Words and Knowledges in one file", !busy) {
                        exportBackup.launch("learnit-backup-$today.json")
                    }
                    ActionRow(Icons.Rounded.FileDownload, "Import backup",
                        "Restore Words and Knowledges from a file", !busy) {
                        confirmImport = true
                    }
                }
            }
            item {
                Group("How it works") {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Hint("Words — know a word → one box up. Miss it → back to Box 1. Pass the last box → Learned.")
                        (1..8).forEach { box ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BoxBadge(box, size = 26.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Box $box", style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.width(60.dp))
                                Hint(Leitner.intervalLabel(box))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Hint(
                            "Knowledges — a learning day and ${Schedule.DEFAULT_REVIEWS} reviews. ✓ keeps the round " +
                                "going, ✗ starts the set over from today. Remember them all → mastered 🏆."
                        )
                        Schedule.BASE_OFFSETS.forEachIndexed { i, off ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Review ${i + 1}", style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.width(86.dp))
                                Hint("+$off ${if (off == 1) "day" else "days"}")
                            }
                        }
                        Hint(
                            "Need more? Add up to ${Schedule.MAX_REVIEWS - Schedule.DEFAULT_REVIEWS} extra reviews " +
                                "for a category or a single set — each gap doubles: " +
                                Schedule.offsets(Schedule.MAX_REVIEWS).drop(Schedule.DEFAULT_REVIEWS)
                                    .joinToString(", ") { "+$it" } + " days."
                        )
                    }
                }
            }
            item {
                Text(
                    "Learnit · version 1.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                )
            }
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            icon = { Icon(Icons.Rounded.FileDownload, null) },
            title = { Text("Restore from backup?") },
            text = {
                Text(
                    "Your current Words and Knowledges data will be replaced by the file's. " +
                        "Older Words-only or Knowledges-only backups replace just that part."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmImport = false; importBackup.launch(arrayOf("*/*")) }) {
                    Text("Choose file")
                }
            },
            dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Cancel") } },
        )
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = k.reminderHour, initialMinute = k.reminderMinute,
            is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text("Reminder time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    knowledges.updateSettings(knowledges.settings.copy(reminderHour = state.hour,
                        reminderMinute = state.minute))
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { Column { content() } }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeTile(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        label = "tileBg")
    val fg by animateColorAsState(if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        label = "tileFg")
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = if (selected) BorderStroke(2.dp, scheme.primary) else null,
        modifier = modifier,
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = fg)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean,
    onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, enabled: Boolean = true,
    onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, enabled = enabled, color = Color.Transparent) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(subtitle) },
            leadingContent = {
                Icon(icon, null, tint = if (enabled) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.5f))
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
