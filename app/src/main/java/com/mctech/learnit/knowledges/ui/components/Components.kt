package com.mctech.learnit.knowledges.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.ui.badgeColors
import com.mctech.learnit.ui.common.GradientBadge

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
    androidx.compose.foundation.layout.Column(modifier) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.material3.OutlinedButton(
                onClick = { onChange(count - 1) },
                enabled = count > Schedule.DEFAULT_REVIEWS,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                modifier = Modifier.weight(1f),
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Rounded.Remove, null, Modifier.size(18.dp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                Text("Remove", maxLines = 1)
            }
            Text(
                "$count",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            androidx.compose.material3.FilledTonalButton(
                onClick = { onChange(count + 1) },
                enabled = count < Schedule.MAX_REVIEWS,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                modifier = Modifier.weight(1f),
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Rounded.Add, null, Modifier.size(18.dp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                Text("Add", maxLines = 1)
            }
        }
        val extra = Schedule.offsets(count).drop(Schedule.DEFAULT_REVIEWS)
        Text(
            if (extra.isEmpty()) "Standard ${Schedule.DEFAULT_REVIEWS} reviews, last at +240 days. " +
                "Add up to ${Schedule.MAX_REVIEWS - Schedule.DEFAULT_REVIEWS} more."
            else "Extra: " + extra.joinToString(" · ") { "+${it}d" } + " (each gap doubles)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
        )
    }
}
