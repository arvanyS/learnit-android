package com.mctech.learnit.ui.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mctech.learnit.data.ThemeMode
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.words.domain.Leitner
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(knowledges: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val vm = appViewModel { c -> SettingsViewModel(context.applicationContext, c.settings, c.backup) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val snack = rememberSnack()
    var confirmImport by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.messages.collect { snack(it) } }

    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        uri -> if (uri != null) vm.exportAll(uri, knowledges.exportJson(), knowledges.data.sets.size)
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importAll(uri, knowledges::canImportJson, knowledges::importJson) { knowledges.data.sets.size }
        }
    }
    val today = LocalDate.now()
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }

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
                    ReminderRows(settings.wordsReminder, vm::setWordsReminder)
                }
            }
            item {
                Group("Knowledges") {
                    ReminderRows(knowledges.settings.reminder) {
                        knowledges.updateSettings(knowledges.settings.copy(reminder = it))
                    }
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
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Method(
                            "Spaced Repetition",
                            "You review each piece of information at growing intervals (after 1, 2, 4 days…). " +
                                "When your brain recalls something it was about to forget, it remembers it " +
                                "more strongly.",
                        )
                        Method(
                            "Leitner Method",
                            "A method built on spaced repetition. Know a word and it moves up one box. " +
                                "Miss it and it goes back to the first box. Words in higher boxes show up " +
                                "less often. Once a word passes the last box, it counts as Learned.",
                        )
                    }
                }
            }
            item {
                Text(
                    "Learnit · version $version",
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

/** Bold name, then its explanation. */
@Composable
private fun Method(name: String, text: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                append("$name: ")
            }
            append(text)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
