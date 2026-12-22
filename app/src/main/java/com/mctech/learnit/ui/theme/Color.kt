package com.mctech.learnit.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val CorrectGreen = Color(0xFF22C55E)
val WrongRed = Color(0xFFEF4444)
val MissedAmber = Color(0xFFF59E0B)
val LearnedGold = Color(0xFFF5B301)

val BrandStart = Color(0xFF5B6CFF)
val BrandEnd = Color(0xFF9B51E0)
val BrandBrush = Brush.linearGradient(listOf(BrandStart, BrandEnd))

// Home card gradients
val WordsGradient = listOf(Color(0xFF4F6BFF), Color(0xFF7C4DFF))
val KnowledgesGradient = listOf(Color(0xFF0EA5A4), Color(0xFF2563EB))

private val BoxPalette = listOf(
    Color(0xFFF43F5E), Color(0xFFF97316), Color(0xFFF59E0B), Color(0xFF84CC16),
    Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF6366F1),
    Color(0xFF8B5CF6), Color(0xFFD946EF), Color(0xFFEC4899), Color(0xFF14B8A6),
    Color(0xFF0EA5E9), Color(0xFFA855F7), Color(0xFF64748B),
)

fun boxColor(box: Int): Color = if (box <= 0) LearnedGold else BoxPalette[(box - 1) % BoxPalette.size]

fun Color.darker(amount: Float = 0.22f): Color = lerp(this, Color.Black, amount)

val DeckGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
    listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)),
    listOf(Color(0xFF10B981), Color(0xFF0D9488)),
    listOf(Color(0xFFF59E0B), Color(0xFFF97316)),
    listOf(Color(0xFFF43F5E), Color(0xFFEC4899)),
    listOf(Color(0xFF8B5CF6), Color(0xFFD946EF)),
    listOf(Color(0xFF475569), Color(0xFF1E293B)),
    listOf(Color(0xFF65A30D), Color(0xFF16A34A)),
)

fun deckGradient(index: Int): List<Color> = DeckGradients[Math.floorMod(index, DeckGradients.size)]
