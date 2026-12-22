package com.mctech.learnit.words.ui.review

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.EmptyState
import com.mctech.learnit.ui.common.ThinProgressBar
import com.mctech.learnit.ui.common.rememberPressScale
import com.mctech.learnit.ui.common.scaleBy
import com.mctech.learnit.ui.theme.CorrectGreen
import com.mctech.learnit.ui.theme.LearnedGold
import com.mctech.learnit.ui.theme.WrongRed
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.words.data.CardEntity
import com.mctech.learnit.words.domain.Leitner
import kotlin.math.roundToInt

private const val AUTO_ADVANCE_MS = 1700

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(onClose: () -> Unit) {
    val vm = appViewModel { c -> ReviewViewModel(c.repository, c.settings, c.appScope, createSavedStateHandle()) }
    val s by vm.state.collectAsStateWithLifecycle()
    val autoAdvance by vm.autoAdvance.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Leitner.boxName(s.box), style = MaterialTheme.typography.titleMedium)
                        if (s.deckName.isNotEmpty()) {
                            Text(
                                s.deckName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                },
                actions = {
                    IconButton(onClick = vm::undo, enabled = s.canUndo) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
        ) {
            when {
                s.loading -> Unit
                s.cards.isEmpty() -> EmptyState(
                    emoji = "🎉",
                    title = "Nothing to review",
                    message = "This box has no words due today.",
                    actionLabel = "Back",
                    onAction = onClose,
                )
                else -> AnimatedContent(
                    targetState = s.finished,
                    transitionSpec = {
                        (fadeIn(tween(350)) + scaleIn(tween(350),
                            initialScale = 0.92f)) togetherWith fadeOut(tween(200))
                    },
                    label = "finished",
                ) { finished ->
                    if (finished) {
                        Summary(s, onDone = onClose)
                    } else {
                        Session(
                            s = s,
                            autoAdvance = autoAdvance,
                            onSubmit = vm::submit,
                            onDontKnow = vm::dontKnow,
                            onOverride = vm::overrideToCorrect,
                            onNext = vm::next,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Session(
    s: ReviewUiState,
    autoAdvance: Boolean,
    onSubmit: (String) -> Boolean,
    onDontKnow: () -> Unit,
    onOverride: () -> Unit,
    onNext: () -> Unit,
) {
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    val shown = s.index.coerceAtMost(s.cards.lastIndex)
    val answer = s.results[shown]
    val revealed = answer != null
    val currentNext by rememberUpdatedState(onNext)
    val countdown = remember { Animatable(0f) }
    val focusRequester = remember { FocusRequester() }
    var input by rememberSaveable(shown) { mutableStateOf("") }

    // Auto-advance only when correct.
    LaunchedEffect(s.index, answer, autoAdvance) {
        countdown.snapTo(0f)
        if (answer != null && answer.correct && autoAdvance && !s.finished) {
            countdown.animateTo(1f, tween(AUTO_ADVANCE_MS, easing = LinearEasing))
            currentNext()
        }
    }

    // Focus input per card.
    LaunchedEffect(shown) {
        if (!revealed) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    fun feedback(correct: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(if (correct) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    val primaryAction: () -> Unit = {
        if (revealed) {
            onNext()
        } else if (input.isNotBlank()) {
            feedback(onSubmit(input))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Progress
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${(s.index + 1).coerceAtMost(s.cards.size)} / ${s.cards.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text("✓ ${s.correct}", style = MaterialTheme.typography.labelLarge, color = CorrectGreen)
            Spacer(Modifier.width(12.dp))
            Text("✗ ${s.wrong}", style = MaterialTheme.typography.labelLarge, color = WrongRed)
        }
        Spacer(Modifier.height(8.dp))
        val answered = s.results.count { it != null }
        ThinProgressBar(fraction = answered.toFloat() / s.cards.size, color = boxColor(s.box))
        Spacer(Modifier.height(16.dp))

        AnimatedContent(
            targetState = shown,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                if (targetState > initialState) {
                    val dir = if (s.results.getOrNull(initialState)?.correct == false) -1 else 1
                    ((fadeIn(tween(250, delayMillis = 80)) + scaleIn(tween(320, delayMillis = 80),
                        initialScale = 0.88f)) togetherWith
                        (slideOutHorizontally(tween(320)) { dir * it } + fadeOut(tween(300))))
                        .using(SizeTransform(clip = false))
                } else {
                    ((slideInHorizontally(tween(320)) { -it / 2 } + fadeIn(tween(250))) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.9f)))
                        .using(SizeTransform(clip = false))
                }
            },
            label = "card",
        ) { i ->
            FlipCard(
                card = s.cards[i],
                reversed = s.reversed.getOrElse(i) { false },
                answer = s.results[i],
                boxCount = s.boxCount,
                onTap = { if (s.results[i] != null) onNext() },
            )
        }

        Spacer(Modifier.height(16.dp))

        // Answer input
        val fieldColor by animateColorAsState(
            when {
                answer == null -> MaterialTheme.colorScheme.primary
                answer.correct -> CorrectGreen
                else -> WrongRed
            },
            label = "fieldColor",
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { if (!revealed) input = it },
                readOnly = revealed,
                singleLine = true,
                placeholder = { Text(if (s.reversed.getOrElse(shown) { false }) "Type the word…" else "Type the meaning…") },
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { primaryAction() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = fieldColor,
                    unfocusedBorderColor = if (revealed) fieldColor else MaterialTheme.colorScheme.outline,
                    cursorColor = fieldColor,
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            Spacer(Modifier.width(10.dp))
            SendButton(
                revealed = revealed,
                enabled = revealed || input.isNotBlank(),
                color = fieldColor,
                progress = { countdown.value },
                onClick = primaryAction,
            )
        }

        // Secondary action, fixed height
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = when {
                    answer == null -> 0
                    !answer.correct -> 1
                    else -> 2
                },
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "secondary",
            ) { mode ->
                when (mode) {
                    0 -> TextButton(onClick = { feedback(false); onDontKnow() }) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("I don't know")
                    }
                    1 -> TextButton(onClick = { feedback(true); onOverride() }) {
                        Icon(Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(18.dp),
                            tint = CorrectGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("I was right — count it as correct", color = CorrectGreen)
                    }
                    else -> Text(
                        "Press send or tap the card to continue",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SendButton(
    revealed: Boolean,
    enabled: Boolean,
    color: Color,
    progress: () -> Float,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    val bg by animateColorAsState(
        if (enabled) color else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "sendBg",
    )
    Box(
        Modifier
            .size(56.dp)
            .scaleBy(scale)
            .clip(CircleShape)
            .background(bg)
            .drawBehind {
                // Auto-advance ring
                val p = progress()
                if (revealed && p > 0f) {
                    val stroke = 3.dp.toPx()
                    drawArc(
                        Color.White.copy(alpha = 0.85f), -90f, 360f * p, false,
                        Offset(stroke, stroke), Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = revealed,
            transitionSpec = { scaleIn() togetherWith scaleOut() },
            label = "sendIcon",
        ) { r ->
            Icon(
                if (r) Icons.AutoMirrored.Rounded.ArrowForward else Icons.AutoMirrored.Rounded.Send,
                contentDescription = if (r) "Next" else "Check answer",
                tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FlipCard(card: CardEntity, reversed: Boolean, answer: CardAnswer?, boxCount: Int, onTap: () -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (answer != null) 180f else 0f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "flip",
    )
    val density = LocalDensity.current.density
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            )
    ) {
        if (rotation <= 90f) {
            CardFront(card, reversed)
        } else {
            Box(Modifier.graphicsLayer { rotationY = 180f }) {
                CardBack(card, reversed, answer ?: CardAnswer(correct = true, typed = ""), boxCount)
            }
        }
    }
}

@Composable
private fun CardSurface(tint: Color?, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme.surfaceContainerLow
    val color = tint?.copy(alpha = 0.10f)?.compositeOver(base) ?: base
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(32.dp),
        color = color,
        shadowElevation = 6.dp,
        border = BorderStroke(1.5.dp, tint?.copy(alpha = 0.45f) ?: MaterialTheme.colorScheme.outlineVariant),
    ) { content() }
}

@Composable
private fun CardFront(card: CardEntity, reversed: Boolean) {
    val prompt = if (reversed) card.back else card.front
    CardSurface(tint = null) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxPill(card.box)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    prompt,
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = when {
                        prompt.length <= 14 -> 40.sp
                        prompt.length <= 30 -> 30.sp
                        else -> 22.sp
                    },
                    lineHeight = 44.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
            Text(
                if (reversed) "⇄  Type the word below" else "Type the meaning below",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CardBack(card: CardEntity, reversed: Boolean, answer: CardAnswer, boxCount: Int) {
    val prompt = if (reversed) card.back else card.front
    val solution = if (reversed) card.front else card.back
    val target = Leitner.targetBox(card.box, answer.correct, boxCount)
    val tint = when {
        !answer.correct -> WrongRed
        target == Leitner.LEARNED -> LearnedGold
        else -> CorrectGreen
    }
    val label = when {
        !answer.correct -> "✗  Back to Box 1"
        target == Leitner.LEARNED -> "🏆  Learned!"
        answer.almost -> "✓  Close enough · Box $target"
        else -> "✓  Moved to Box $target"
    }
    CardSurface(tint = tint) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tint)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        prompt,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(Modifier.width(56.dp), thickness = 2.dp, color = tint.copy(alpha = 0.5f))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        solution,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = when {
                            solution.length <= 20 -> 32.sp
                            solution.length <= 60 -> 24.sp
                            else -> 19.sp
                        },
                        lineHeight = 38.sp,
                        textAlign = TextAlign.Center,
                    )
                    if (answer.typed.isNotEmpty() && !(answer.correct && !answer.almost && !answer.overridden)) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Your answer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            answer.typed,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (answer.correct) CorrectGreen else WrongRed,
                            textDecoration = if (answer.correct) null else TextDecoration.LineThrough,
                            textAlign = TextAlign.Center,
                        )
                    } else if (answer.typed.isEmpty() && !answer.correct) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "You'll see it again tomorrow",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text(
                "Tap the card to continue",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BoxPill(box: Int) {
    val color = boxColor(box)
    Text(
        Leitner.boxName(box),
        style = MaterialTheme.typography.labelLarge,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun Summary(s: ReviewUiState, onDone: () -> Unit) {
    val total = s.correct + s.wrong
    val accuracy = if (total == 0) 0f else s.correct.toFloat() / total
    val ring = remember { Animatable(0f) }
    LaunchedEffect(Unit) { ring.animateTo(accuracy, tween(1000, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { keyboard?.hide() }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                when {
                    accuracy >= 0.8f -> "🎉"
                    accuracy >= 0.5f -> "💪"
                    else -> "📖"
                },
                fontSize = 56.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text("Session complete", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${Leitner.boxName(s.box)} · ${s.deckName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
            Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(
                        CorrectGreen, -90f, 360f * ring.value, false, Offset(inset, inset), arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(ring.value * 100).roundToInt()}%", style = MaterialTheme.typography.headlineLarge)
                    Text("remembered", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Knew", s.correct, "moved up", CorrectGreen, Modifier.weight(1f))
                StatTile("Missed", s.wrong, "back to Box 1", WrongRed, Modifier.weight(1f))
            }
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onDone,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) { Text("Done", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun StatTile(title: String, value: Int, caption: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = color)
        Text("$value", style = MaterialTheme.typography.headlineMedium, color = color)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
