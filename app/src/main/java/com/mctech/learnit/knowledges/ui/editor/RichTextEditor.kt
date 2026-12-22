package com.mctech.learnit.knowledges.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.CharStyle
import com.mctech.learnit.knowledges.data.RichText
import com.mctech.learnit.knowledges.data.TextMark

/** Editor text colors; null = default. */
val TEXT_COLORS: List<Pair<String, Long?>> = listOf(
    "Default" to null,
    "Red" to 0xFFE53935,
    "Orange" to 0xFFF57C00,
    "Yellow" to 0xFFF9A825,
    "Green" to 0xFF43A047,
    "Teal" to 0xFF00897B,
    "Blue" to 0xFF1E88E5,
    "Purple" to 0xFF8E24AA,
    "Pink" to 0xFFD81B60,
    "Gray" to 0xFF757575,
)

/** Editor text sizes; null = normal. */
val TEXT_SIZES: List<Pair<String, Float?>> = listOf(
    "Small" to 0.85f,
    "Normal" to null,
    "Large" to 1.25f,
    "Huge" to 1.6f,
)

private fun CharStyle.toSpan(): SpanStyle = SpanStyle(
    fontWeight = if (b) FontWeight.Bold else null,
    fontStyle = if (i) FontStyle.Italic else null,
    textDecoration = if (u) TextDecoration.Underline else null,
    color = color?.let { Color(it) } ?: Color.Unspecified,
    fontSize = size?.em ?: TextUnit.Unspecified,
)

/** Details with formatting. */
fun richAnnotated(text: String, marks: List<TextMark>): AnnotatedString {
    if (marks.isEmpty()) return AnnotatedString(text)
    val b = AnnotatedString.Builder(text)
    for (m in marks) {
        val s = m.start.coerceIn(0, text.length)
        val e = m.end.coerceIn(s, text.length)
        if (e > s) b.addStyle(CharStyle(m.b, m.i, m.u, m.color, m.size).toSpan(), s, e)
    }
    return b.toAnnotatedString()
}

/** Lets line height grow. */
fun TextStyle.forRich(marks: List<TextMark>): TextStyle =
    if (marks.any { it.size != null }) copy(lineHeight = TextUnit.Unspecified) else this

/** Text with per-character styles. */
class RichTextState(text: String, marks: List<TextMark>) {
    var value by mutableStateOf(TextFieldValue(text, TextRange(text.length)))
        private set
    var styles by mutableStateOf(RichText.styles(text, marks))
        private set
    /** Style for the next typed text. */
    private var typing by mutableStateOf<CharStyle?>(null)

    val text: String get() = value.text
    val marks: List<TextMark> get() = RichText.marks(styles)

    fun onValueChange(new: TextFieldValue) {
        val old = value
        if (new.text == old.text) {
            if (new.selection != old.selection) typing = null
            value = new
            return
        }
        val o = old.text
        val n = new.text
        val limit = minOf(o.length, n.length, old.selection.min, new.selection.min)
        var p = 0
        while (p < limit && o[p] == n[p]) p++
        var s = 0
        while (s < minOf(o.length, n.length) - p && o[o.length - 1 - s] == n[n.length - 1 - s]) s++
        val inserted = n.length - s - p
        val st = typing ?: styles.getOrNull(p - 1) ?: styles.getOrNull(o.length - s) ?: CharStyle.PLAIN
        val cur = styles
        styles = cur.subList(0, p) + List(inserted) { st } + cur.subList(o.length - s, cur.size)
        if (inserted > 0) typing = null
        value = new
    }

    /** Style shown in the toolbar. */
    fun current(): CharStyle {
        val sel = value.selection
        if (sel.collapsed) return typing ?: styles.getOrNull(sel.start - 1) ?: CharStyle.PLAIN
        val range = styles.subList(sel.min.coerceAtMost(styles.size), sel.max.coerceAtMost(styles.size))
        if (range.isEmpty()) return CharStyle.PLAIN
        val first = range.first()
        return CharStyle(
            b = range.all { it.b },
            i = range.all { it.i },
            u = range.all { it.u },
            color = first.color.takeIf { c -> range.all { it.color == c } },
            size = first.size.takeIf { z -> range.all { it.size == z } },
        )
    }

    fun apply(change: (CharStyle) -> CharStyle) {
        val sel = value.selection
        if (sel.collapsed) {
            typing = change(current())
            return
        }
        val a = sel.min.coerceAtMost(styles.size)
        val z = sel.max.coerceAtMost(styles.size)
        styles = styles.mapIndexed { k, st -> if (k in a until z) change(st) else st }
    }

    fun toggleBold() { val on = !current().b; apply { it.copy(b = on) } }
    fun toggleItalic() { val on = !current().i; apply { it.copy(i = on) } }
    fun toggleUnderline() { val on = !current().u; apply { it.copy(u = on) } }
    fun setColor(c: Long?) = apply { it.copy(color = c) }
    fun setSize(z: Float?) = apply { it.copy(size = z) }
    fun clear() = apply { CharStyle.PLAIN }

    /** New instance restyles the field. */
    val transformation: VisualTransformation get() = RichTransformation(styles)
}

private data class RichTransformation(val styles: List<CharStyle>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        if (styles.size != text.length) TransformedText(text, OffsetMapping.Identity)
        else TransformedText(richAnnotated(text.text, RichText.marks(styles)), OffsetMapping.Identity)
}

/** Full-screen details editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RichDetailsScreen(state: RichTextState, title: String, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Details", fontWeight = FontWeight.Bold)
                            if (title.isNotBlank()) {
                                Text(
                                    title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        TextButton(onClick = onDone) {
                            Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Done")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
            bottomBar = {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    FormatBar(
                        state,
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                    )
                }
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
            ) {
                OutlinedTextField(
                    value = state.value,
                    onValueChange = state::onValueChange,
                    visualTransformation = state.transformation,
                    placeholder = { Text("Notes, examples, formulas, page numbers, links…") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = TextUnit.Unspecified),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .focusRequester(focus),
                )
            }
        }
    }
}

@Composable
private fun FormatBar(state: RichTextState, modifier: Modifier) {
    val cur = state.current()
    var sizeMenu by remember { mutableStateOf(false) }
    var colorMenu by remember { mutableStateOf(false) }
    Row(
        modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FormatToggle(Icons.Rounded.FormatBold, "Bold", cur.b, state::toggleBold)
        FormatToggle(Icons.Rounded.FormatItalic, "Italic", cur.i, state::toggleItalic)
        FormatToggle(Icons.Rounded.FormatUnderlined, "Underline", cur.u, state::toggleUnderline)
        VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))

        Box {
            TextButton(onClick = { sizeMenu = true }) {
                Icon(Icons.Rounded.FormatSize, contentDescription = "Text size", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(TEXT_SIZES.firstOrNull { it.second == cur.size }?.first ?: "Normal")
            }
            DropdownMenu(expanded = sizeMenu, onDismissRequest = { sizeMenu = false }) {
                TEXT_SIZES.forEach { (label, z) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                fontSize = (16f * (z ?: 1f)).sp,
                                fontWeight = if (cur.size == z) FontWeight.Bold else null,
                                color = if (cur.size == z) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = { state.setSize(z); sizeMenu = false },
                    )
                }
            }
        }

        Box {
            IconButton(onClick = { colorMenu = true }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.FormatColorText, contentDescription = "Text color", modifier = Modifier.size(20.dp))
                    Box(
                        Modifier
                            .width(20.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(cur.color?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface),
                    )
                }
            }
            DropdownMenu(expanded = colorMenu, onDismissRequest = { colorMenu = false }) {
                TEXT_COLORS.forEach { (label, c) ->
                    DropdownMenuItem(
                        text = { Text(label, color = c?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(c?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface),
                            )
                        },
                        trailingIcon = {
                            if (cur.color == c) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { state.setColor(c); colorMenu = false },
                    )
                }
            }
        }
        VerticalDivider(Modifier.height(28.dp).padding(horizontal = 4.dp))
        IconButton(onClick = state::clear) {
            Icon(Icons.Rounded.FormatClear, contentDescription = "Clear formatting")
        }
    }
}

@Composable
private fun FormatToggle(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) scheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
    }
}

/** Full-screen read-only details. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RichDetailsViewer(title: String, details: String, marks: List<TextMark>, onClose: () -> Unit) {
    // Dialogs lack insets; use the app's.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val topInset = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val bottomInset = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Cover the status bar too.
        val view = androidx.compose.ui.platform.LocalView.current
        val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
        androidx.compose.runtime.SideEffect {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                w.setDimAmount(0f)
                androidx.core.view.WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = lightBars
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                modifier = Modifier.padding(top = topInset),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onClose) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        },
                        title = {
                            Column {
                                Text("Details", fontWeight = FontWeight.Bold)
                                if (title.isNotBlank()) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    )
                },
            ) { padding ->
                Box(
                    Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    SelectionContainer {
                        Text(
                            richAnnotated(details, marks),
                            style = MaterialTheme.typography.bodyLarge.forRich(marks),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .padding(top = 12.dp, bottom = 12.dp + bottomInset),
                        )
                    }
                }
            }
        }
    }
}
