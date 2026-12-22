package com.mctech.learnit.knowledges.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.mctech.learnit.ui.theme.darker

/** Item colors. */
object Palette {
    val colors: List<Long> = listOf(
        0xFF7C6FF7, // violet
        0xFF6FD9F7, // sky
        0xFFF7C36F, // amber
        0xFF6EE7B7, // mint
        0xFFF77C9E, // pink
        0xFF9E7CF7, // purple
        0xFF7CF7C6, // teal
        0xFFF79E6F, // orange
        0xFF6F8FF7, // blue
        0xFFD46FF7, // magenta
        0xFFB6F76F, // lime
        0xFFF76F6F, // red
    )

    val default: Long get() = colors.first()

    /** Palette first, then by hue. */
    fun indexOf(color: Long): Int = colors.indexOf(color).let { if (it >= 0) it else 100 + hsv(color)[0].toInt() }

    /** [hue, saturation, value] */
    fun hsv(color: Long): FloatArray =
        FloatArray(3).also { android.graphics.Color.colorToHSV(color.toInt(), it) }
}

/** Stored ARGB long. */
fun Color.toStored(): Long = toArgb().toLong() and 0xFFFFFFFFL

/** Item color as readable ink. */
@Composable
@ReadOnlyComposable
fun inkFor(color: Long): Color {
    val c = Color(color)
    return if (MaterialTheme.colorScheme.background.luminance() > 0.5f) c.darker(0.38f) else c
}

/** Badge gradient pair. */
fun badgeColors(color: Long): List<Color> = Color(color).let { listOf(it, it.darker(0.28f)) }
