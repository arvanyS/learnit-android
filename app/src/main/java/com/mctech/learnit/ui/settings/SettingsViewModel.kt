package com.mctech.learnit.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.data.AppSettings
import com.mctech.learnit.data.SettingsRepository
import com.mctech.learnit.data.ThemeMode
import com.mctech.learnit.reminder.ReminderConfig
import com.mctech.learnit.reminder.ReminderKind
import com.mctech.learnit.reminder.Reminders
import com.mctech.learnit.words.data.backup.BackupFile
import com.mctech.learnit.words.data.backup.BackupManager
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private const val FORMAT = "learnit-backup"
private const val NOT_A_BACKUP = "That file isn't a Learnit backup"

class SettingsViewModel(
    private val context: Context,
    private val settingsRepo: SettingsRepository,
    private val backup: BackupManager,
) : ViewModel() {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsRepo.setDynamicColor(enabled) }
    fun setAutoAdvance(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoAdvance(enabled) }

    fun setWordsReminder(config: ReminderConfig) = viewModelScope.launch {
        settingsRepo.setWordsReminder(config)
        Reminders.onConfigChanged(context, ReminderKind.WORDS, config)
    }

    /** Exports both modules. */
    fun exportAll(uri: Uri, knowledgesJson: String, knowledgesSets: Int) = runBusy {
        val words = backup.snapshot()
        val bytes = withContext(Dispatchers.Default) {
            val root = buildJsonObject {
                put("format", FORMAT)
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                put("words", json.encodeToJsonElement(BackupFile.serializer(), words))
                put("knowledges", json.parseToJsonElement(knowledgesJson))
            }
            json.encodeToString(JsonObject.serializer(), root).toByteArray(Charsets.UTF_8)
        }
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Could not open the file for writing")
            out.use { it.write(bytes) }
        }
        val w = backup.summary(words)
        "Backup saved · ${w.decks} ${plural(w.decks, "deck")} · ${w.cards} ${plural(w.cards, "word")} · " +
            "$knowledgesSets ${plural(knowledgesSets, "set")}"
    }

    /** Restores both modules from one file. */
    fun importAll(uri: Uri, canApply: (String) -> Boolean, apply: (String) -> Boolean, sets: () -> Int) = runBusy {
        val text = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)
                ?.use { it.readBytes().toString(Charsets.UTF_8).removePrefix("\uFEFF") }
        } ?: throw IOException("Could not open the file")
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return@runBusy NOT_A_BACKUP
        val combined = "words" in root || "knowledges" in root
        val wordsPart = if (combined) root["words"] as? JsonObject else root.takeIf { "decks" in it }
        val knowledgesPart = if (combined) root["knowledges"] as? JsonObject else root.takeIf { "decks" !in it }

        val words = wordsPart?.let {
            runCatching { json.decodeFromJsonElement(BackupFile.serializer(), it) }.getOrNull()
                ?: return@runBusy "The Words part of this file can't be read"
        }
        val knowledges = knowledgesPart?.toString()?.takeIf(canApply)
        if (words == null && knowledges == null) return@runBusy NOT_A_BACKUP

        val restored = buildList {
            if (words != null) {
                val r = backup.restore(words)
                add("${r.decks} ${plural(r.decks, "deck")} · ${r.cards} ${plural(r.cards, "word")}")
            }
            if (knowledges != null && apply(knowledges)) {
                val n = sets()
                add("$n ${plural(n, "set")}")
            }
        }
        "Restored " + restored.joinToString(" · ")
    }

    private fun plural(n: Int, word: String) = if (n == 1) word else "${word}s"

    private fun runBusy(block: suspend () -> String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val message = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                _busy.value = false
            }
            messageChannel.send(message)
        }
    }
}
