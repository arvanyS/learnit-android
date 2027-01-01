package com.mctech.learnit.words.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.ui.common.GradientBadge
import com.mctech.learnit.ui.theme.boxColor
import com.mctech.learnit.ui.theme.darker
import com.mctech.learnit.ui.theme.forWhiteText

/** Box number badge; trophy for Learned. */
@Composable
fun BoxBadge(box: Int, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val color = boxColor(box)
    GradientBadge(listOf(color, color.darker()), modifier, size) {
        if (box <= 0) {
            Icon(Icons.Rounded.EmojiEvents, null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
        } else {
            Text(box.toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
        }
    }
}

/** "Box 5" label in the box color. */
@Composable
fun BoxPill(box: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = boxColor(box).forWhiteText(),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f)),
    ) {
        Text(
            "Box $box",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}
