package com.mctech.learnit.knowledges.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.Category

/** Categories with move arrows. */
@Composable
fun CategoryOrderList(
    categories: List<Category>,
    onMove: (id: Int, delta: Int) -> Unit,
    onEdit: (Category) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 4.dp),
    ) {
        categories.forEachIndexed { i, c ->
            key(c.id) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onEdit(c) }
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(Color(c.color).copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) { Text(c.emoji, fontSize = 15.sp) }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        c.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onMove(c.id, -1) }, enabled = i > 0) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${c.name} up")
                    }
                    IconButton(onClick = { onMove(c.id, 1) }, enabled = i < categories.lastIndex) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${c.name} down")
                    }
                }
            }
        }
    }
}
