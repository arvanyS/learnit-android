package com.mctech.learnit.knowledges.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.ui.Palette
import com.mctech.learnit.knowledges.ui.toStored
import kotlin.math.abs

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Shade 0..1 -> (saturation, value). */
private fun shadeSV(t: Float): Pair<Float, Float> =
    if (t <= 0.5f) {
        val k = t / 0.5f
        lerp(0.12f, 0.58f, k) to lerp(1f, 0.97f, k)
    } else {
        val k = (t - 0.5f) / 0.5f
        lerp(0.58f, 0.9f, k) to lerp(0.97f, 0.38f, k)
    }

private fun colorAt(hue: Float, shade: Float): Color {
    val (s, v) = shadeSV(shade)
    return Color.hsv(hue.coerceIn(0f, 359.9f), s, v)
}

/** Guess (hue, shade). */
private fun hueShadeOf(color: Long): Pair<Float, Float> {
    val (h, s, v) = Palette.hsv(color).let { Triple(it[0], it[1], it[2]) }
    val shade = if (v >= 0.965f) ((s - 0.12f) / (0.58f - 0.12f) * 0.5f).coerceIn(0f, 0.5f)
    else (0.5f + (0.97f - v) / (0.97f - 0.38f) * 0.5f).coerceIn(0.5f, 1f)
    return h to shade
}

/** Hue and shade picker. */
@Composable
fun ColorPicker(
    color: Long,
    usedColors: List<Long>,
    onChange: (Long) -> Unit,
) {
    val start = remember { hueShadeOf(color) }
    var hue by remember { mutableFloatStateOf(start.first) }
    var shade by remember { mutableFloatStateOf(start.second) }
    val used = remember(usedColors) { usedColors.map { it to hueShadeOf(it) } }

    fun emit() {
        val snap = used.firstOrNull { (_, hs) ->
            val dh = abs(hs.first - hue).let { minOf(it, 360f - it) }
            dh < 6f && abs(hs.second - shade) < 0.05f
        }?.first
        onChange(snap ?: colorAt(hue, shade).toStored())
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(64.dp)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(color))
                .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Hue
            GradientBar(
                brush = Brush.horizontalGradient((0..12).map { colorAt(it * 30f, shade) }),
                value = hue / 360f,
                thumb = colorAt(hue, shade),
                description = "Hue",
            ) { v ->
                hue = v * 360f
                emit()
            }
            // Shade
            GradientBar(
                brush = Brush.horizontalGradient((0..8).map { colorAt(hue, it / 8f) }),
                value = shade,
                thumb = colorAt(hue, shade),
                description = "Shade",
            ) { v ->
                shade = v
                emit()
            }
        }
    }
}

@Composable
private fun GradientBar(
    brush: Brush,
    value: Float,
    thumb: Color,
    description: String,
    onValue: (Float) -> Unit,
) {
    val update by rememberUpdatedState(onValue)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(36.dp),
    ) {
        val thumbSize = 30.dp
        val track = maxWidth - thumbSize
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(24.dp)
                .clip(CircleShape)
                .background(brush)
                .semantics { contentDescription = description }
                .pointerInput(Unit) {
                    fun emit(x: Float) = update((x / size.width).coerceIn(0f, 1f))
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        emit(down.position.x)
                        drag(down.id) { change ->
                            change.consume()
                            emit(change.position.x)
                        }
                    }
                },
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = track * value.coerceIn(0f, 1f))
                .size(thumbSize)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .padding(4.dp)
                .clip(CircleShape)
                .background(thumb),
        )
    }
}
