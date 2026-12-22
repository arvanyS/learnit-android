package com.mctech.learnit.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.ui.appViewModel
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.SettingsButton
import com.mctech.learnit.ui.common.rememberPressScale
import com.mctech.learnit.ui.common.scaleBy
import com.mctech.learnit.ui.theme.KnowledgesGradient
import com.mctech.learnit.ui.theme.WordsGradient
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.domain.DayClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class WordsStats(val decks: Int, val words: Int, val due: Int)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(repo: LeitnerRepository) : ViewModel() {
    val words = DayClock.todayFlow()
        .flatMapLatest { repo.observeDecks(it) }
        .map { list -> WordsStats(list.size, list.sumOf { it.totalCards }, list.sumOf { it.dueCards }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun HomeScreen(knowledges: AppViewModel, onWords: () -> Unit, onKnowledges: () -> Unit, onSettings: () -> Unit) {
    val vm = appViewModel { c -> HomeViewModel(c.repository) }
    val words by vm.words.collectAsStateWithLifecycle()
    val data = knowledges.data
    val (reviews, learn) = remember(data, knowledges.today, knowledges.settings.showMissed) {
        Schedule.pendingToday(data, knowledges.today, knowledges.settings.showMissed)
    }

    Scaffold(
        topBar = { AppTopBar(title = "Learnit", onBack = null,
            logo = true) { SettingsButton(onSettings) } },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "What do you want to learn today?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            val w = words
            HomeCard(
                title = "Words",
                tag = "Leitner boxes",
                stats = if (w == null) "" else "${w.decks} ${plural(w.decks, "deck")} · ${w.words} ${plural(w.words, "word")}",
                badge = when {
                    w == null -> null
                    w.words == 0 -> "Start"
                    w.due > 0 -> "${w.due} due today"
                    else -> "✓ All done"
                },
                gradient = WordsGradient,
                art = { WordsArt() },
                onClick = onWords,
            )
            val todo = reviews + learn
            HomeCard(
                title = "Knowledges",
                tag = "Spaced repetition",
                stats = "${data.sets.size} ${plural(data.sets.size, "set")} · " + run {
                    val lo = data.sets.minOfOrNull { it.reviewCount } ?: Schedule.DEFAULT_REVIEWS
                    val hi = data.sets.maxOfOrNull { it.reviewCount } ?: Schedule.DEFAULT_REVIEWS
                    if (lo == hi) "$lo reviews each" else "$lo–$hi reviews"
                },
                badge = when {
                    data.sets.isEmpty() && data.manualReviews.isEmpty() -> "Start"
                    todo > 0 -> "$todo to review today"
                    else -> "✓ All done"
                },
                gradient = KnowledgesGradient,
                art = { KnowledgesArt() },
                onClick = onKnowledges,
            )
        }
    }
}

private fun plural(n: Int, word: String) = if (n == 1) word else "${word}s"

@Composable
private fun HomeCard(
    title: String,
    tag: String,
    stats: String,
    badge: String?,
    gradient: List<Color>,
    art: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        Modifier
            .fillMaxWidth()
            .height(196.dp)
            .scaleBy(scale)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(gradient))
            .drawBehind {
                // Soft decorative circles
                drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.75f, Offset(size.width * 0.92f,
                    size.height * 0.05f))
                drawCircle(Color.White.copy(alpha = 0.07f), size.height * 0.45f, Offset(size.width * 0.62f,
                    size.height * 1.05f))
            }
            .clickable(interaction, LocalIndication.current, onClick = onClick),
    ) {
        Row(Modifier.fillMaxSize().padding(start = 22.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    tag.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    letterSpacing = 1.2.sp,
                )
                Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(stats, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
                Spacer(Modifier.height(14.dp))
                if (badge != null) Surface(shape = CircleShape, color = Color.White) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelLarge,
                        color = gradient.first(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Box(Modifier.size(138.dp), contentAlignment = Alignment.Center) { art() }
        }
    }
}

/** Stacked flash cards with "Aa". */
@Composable
private fun WordsArt() {
    val measurer = rememberTextMeasurer()
    val ink = WordsGradient.last()
    Canvas(Modifier.fillMaxSize()) {
        val u = size.minDimension / 100f
        val card = Size(54 * u, 70 * u)
        val tl = Offset(center.x - card.width / 2, center.y - card.height / 2)
        val r = CornerRadius(9 * u)
        rotate(-18f) { drawRoundRect(Color.White.copy(alpha = 0.28f), tl + Offset(-6 * u, 2 * u), card, r) }
        rotate(-7f) { drawRoundRect(Color.White.copy(alpha = 0.55f), tl + Offset(-2 * u, 0f), card, r) }
        rotate(6f) {
            drawRoundRect(Color.Black.copy(alpha = 0.12f), tl + Offset(2 * u, 4 * u), card, r)
            drawRoundRect(Color.White, tl, card, r)
            val text = measurer.measure("Aa", TextStyle(fontSize = (26 * u).toSp(), fontWeight = FontWeight.ExtraBold,
                color = ink))
            drawText(text, topLeft = Offset(center.x - text.size.width / 2f, tl.y + 12 * u))
            // Meaning lines
            val lx = tl.x + 12 * u
            drawLine(ink.copy(alpha = 0.35f), Offset(lx, tl.y + 52 * u), Offset(lx + 30 * u, tl.y + 52 * u), 4 * u,
                StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.2f), Offset(lx, tl.y + 60 * u), Offset(lx + 20 * u, tl.y + 60 * u), 4 * u,
                StrokeCap.Round)
        }
        // Check badge
        val c = Offset(center.x + 26 * u, center.y + 30 * u)
        drawCircle(Color(0xFF22C55E), 12 * u, c)
        drawCircle(Color.White, 12 * u, c, style = Stroke(2.5f * u))
        val p = Path().apply {
            moveTo(c.x - 5 * u, c.y)
            lineTo(c.x - 1.5f * u, c.y + 4 * u)
            lineTo(c.x + 5.5f * u, c.y - 4 * u)
        }
        drawPath(p, Color.White, style = Stroke(3 * u, cap = StrokeCap.Round))
        sparkle(Offset(center.x - 34 * u, center.y - 30 * u), 6 * u)
    }
}

/** Light bulb inside a repeat arrow. */
@Composable
private fun KnowledgesArt() {
    val ink = KnowledgesGradient.last()
    Canvas(Modifier.fillMaxSize()) {
        val u = size.minDimension / 100f
        val c = Offset(center.x, center.y - 4 * u)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), c, 46 * u), 46 * u, c,
        )
        // Repeat ring with arrow head
        val ringR = 38 * u
        val stroke = Stroke(5 * u, cap = StrokeCap.Round)
        drawArc(Color.White.copy(alpha = 0.9f), 200f, 290f, false, c - Offset(ringR, ringR), Size(ringR * 2,
            ringR * 2), style = stroke)
        val a = Math.toRadians(130.0)
        val tip = Offset(c.x + ringR * kotlin.math.cos(a).toFloat(), c.y + ringR * kotlin.math.sin(a).toFloat())
        val head = Path().apply {
            moveTo(tip.x - 9 * u, tip.y - 3 * u)
            lineTo(tip.x + 2 * u, tip.y + 9 * u)
            lineTo(tip.x + 6 * u, tip.y - 7 * u)
            close()
        }
        drawPath(head, Color.White.copy(alpha = 0.9f))
        // Bulb
        val bulbR = 20 * u
        val bc = Offset(c.x, c.y - 4 * u)
        drawCircle(Color.Black.copy(alpha = 0.10f), bulbR, bc + Offset(2 * u, 3 * u))
        drawCircle(Color.White, bulbR, bc)
        val neck = Path().apply {
            moveTo(bc.x - 11 * u, bc.y + 14 * u)
            lineTo(bc.x + 11 * u, bc.y + 14 * u)
            lineTo(bc.x + 8 * u, bc.y + 24 * u)
            lineTo(bc.x - 8 * u, bc.y + 24 * u)
            close()
        }
        drawPath(neck, Color.White)
        drawRoundRect(Color(0xFFFFD166), Offset(bc.x - 8 * u, bc.y + 25 * u), Size(16 * u, 4 * u), CornerRadius(2 * u))
        drawRoundRect(Color(0xFFFFB703), Offset(bc.x - 6 * u, bc.y + 30 * u), Size(12 * u, 4 * u), CornerRadius(2 * u))
        // Filament
        val f = Path().apply {
            moveTo(bc.x - 7 * u, bc.y + 12 * u)
            lineTo(bc.x - 4 * u, bc.y - 2 * u)
            lineTo(bc.x, bc.y + 4 * u)
            lineTo(bc.x + 4 * u, bc.y - 2 * u)
            lineTo(bc.x + 7 * u, bc.y + 12 * u)
        }
        drawPath(f, ink, style = Stroke(3 * u, cap = StrokeCap.Round))
        drawCircle(Color(0xFFFFD166), 4 * u, Offset(bc.x - 8 * u, bc.y - 9 * u))
        sparkle(Offset(c.x + 36 * u, c.y - 34 * u), 7 * u)
        sparkle(Offset(c.x - 40 * u, c.y + 30 * u), 4.5f * u)
    }
}

/** Four-point star. */
private fun DrawScope.sparkle(at: Offset, r: Float) {
    val k = r * 0.28f
    val p = Path().apply {
        moveTo(at.x, at.y - r)
        quadraticTo(at.x + k, at.y - k, at.x + r, at.y)
        quadraticTo(at.x + k, at.y + k, at.x, at.y + r)
        quadraticTo(at.x - k, at.y + k, at.x - r, at.y)
        quadraticTo(at.x - k, at.y - k, at.x, at.y - r)
        close()
    }
    drawPath(p, Color(0xFFFFE08A))
}
