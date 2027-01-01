package com.mctech.learnit.knowledges.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.ui.common.CountStepper
import com.mctech.learnit.ui.common.GradientBadge
import com.mctech.learnit.ui.theme.badgeColors

/** Item color badge. */
@Composable
fun ColorBadge(
    color: Long,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit = {},
) {
    GradientBadge(badgeColors(color), modifier, size, content)
}

/** Small label. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

/** Review count stepper. */
@Composable
fun ReviewCountStepper(count: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val extra = Schedule.offsets(count).drop(Schedule.DEFAULT_REVIEWS)
    val hint = if (extra.isEmpty()) {
        "Standard ${Schedule.DEFAULT_REVIEWS} reviews, last at +240 days. " +
            "Add up to ${Schedule.MAX_REVIEWS - Schedule.DEFAULT_REVIEWS} more."
    } else {
        "Extra: " + extra.joinToString(" · ") { "+${it}d" } + " (each gap doubles)"
    }
    CountStepper(count, Schedule.DEFAULT_REVIEWS..Schedule.MAX_REVIEWS, hint, onChange, modifier)
}
