package com.mctech.learnit.words.ui.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.rememberSnack
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.WrongRed
import com.mctech.learnit.words.data.AddResult
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.ParseResult
import com.mctech.learnit.words.domain.ParsedWord
import com.mctech.learnit.words.domain.WordParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddWordsViewModel(private val repo: LeitnerRepository, savedState: SavedStateHandle) : ViewModel() {
    private val deckId: Long = checkNotNull(savedState["deckId"])
    val deck: StateFlow<DeckEntity?> = repo.observeDeck(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun add(words: List<ParsedWord>): AddResult = repo.addWords(deckId, words)
}

private const val PLACEHOLDER = "apple, elma\nbook, kitap, defter\nto run, koşmak, 1\nbeautiful, güzel, hoş"

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun AddWordsScreen(onClose: () -> Unit) {
    val vm = appViewModel { c -> AddWordsViewModel(c.repository, createSavedStateHandle()) }
    val deck by vm.deck.collectAsStateWithLifecycle()
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var parsed by remember { mutableStateOf(ParseResult.EMPTY) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snack = rememberSnack()

    LaunchedEffect(Unit) {
        snapshotFlow { text.text }
            .debounce(120)
            .collectLatest { t -> parsed = withContext(Dispatchers.Default) { WordParser.parse(t) } }
    }

    val ready = parsed.words.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Add words", fontWeight = FontWeight.Bold)
                        Text(
                            "${deck?.emoji.orEmpty()} ${deck?.name.orEmpty()} · new words go to Box 1",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    StatusLine(parsed)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (saving) return@Button
                            // Re-parse latest text.
                            val words = WordParser.parse(text.text).words
                            if (words.isEmpty()) return@Button
                            saving = true
                            scope.launch {
                                val r = vm.add(words)
                                val msg = buildString {
                                    append("${r.added} ${if (r.added == 1) "word" else "words"} added to Box 1")
                                    if (r.skipped > 0) append(" · ${r.skipped} already existed")
                                }
                                snack(msg)
                                onClose()
                            }
                        },
                        enabled = ready > 0 && !saving,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (ready == 0) "Add words" else "Add $ready ${if (ready == 1) "word" else "words"}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("One word per line", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "word, meaning, another meaning",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Asked both ways at random. End a line with \", 1\" to ask only word → meaning.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = { Text(PLACEHOLDER, lineHeight = 26.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatusLine(p: ParseResult) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Chip(Icons.Rounded.CheckCircle, "${p.words.size} ready", CorrectGreen)
        AnimatedVisibility(visible = p.invalidLines.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
            val lines = p.invalidLines.take(4).joinToString(", ") + if (p.invalidLines.size > 4) "…" else ""
            Chip(Icons.Rounded.Warning, "Line $lines: missing comma", WrongRed)
        }
        AnimatedVisibility(visible = p.locked > 0, enter = fadeIn(), exit = fadeOut()) {
            Chip(Icons.Rounded.Lock, "${p.locked} one-way", MaterialTheme.colorScheme.primary)
        }
        AnimatedVisibility(visible = p.duplicates > 0, enter = fadeIn(), exit = fadeOut()) {
            Chip(Icons.Rounded.Info, "${p.duplicates} repeated", MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Chip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}
