package com.mctech.learnit.knowledges.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.DayLayout

fun DayLayout.icon(): ImageVector = when (this) {
    DayLayout.CARDS -> Icons.Rounded.ViewAgenda
    DayLayout.COMPACT -> Icons.AutoMirrored.Rounded.ViewList
    DayLayout.GRID -> Icons.Rounded.GridView
    DayLayout.FOCUS -> Icons.Rounded.CenterFocusStrong
}

fun DayLayout.label(): String = when (this) {
    DayLayout.CARDS -> "Cards"
    DayLayout.COMPACT -> "Compact"
    DayLayout.GRID -> "Grid"
    DayLayout.FOCUS -> "Focus"
}

/** Round tool icon. */
@Composable
fun ToolButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (active) scheme.secondaryContainer else Color.Transparent, label = "toolBg")
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (content != null) content()
        else Icon(
            icon,
            contentDescription = description,
            tint = when {
                !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.38f)
                active -> scheme.onSecondaryContainer
                else -> scheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Category filter button. */
@Composable
fun CategoryFilterButton(
    categories: List<Category>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val current = categories.find { it.id == selected }
    Box(modifier) {
        ToolButton(
            icon = Icons.Rounded.FilterList,
            description = "Filter by category",
            onClick = { open = true },
            active = current != null,
            content = current?.let { c -> { Text(c.emoji, fontSize = 19.sp) } },
        )
        CategoryMenu(
            expanded = open,
            onDismiss = { open = false },
            categories = categories,
            selected = selected,
            noneLabel = "All categories",
            onSelect = { onSelect(it); open = false },
        )
    }
}

/** Category dropdown. */
@Composable
fun CategoryMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    categories: List<Category>,
    selected: Int?,
    noneLabel: String,
    onSelect: (Int?) -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        CategoryMenuItem("🗂️", noneLabel, selected == null, null) { onSelect(null) }
        if (categories.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp))
        categories.forEach { c ->
            CategoryMenuItem(c.emoji, c.name, selected == c.id, c.color.takeIf { it != 0L }) { onSelect(c.id) }
        }
        if (footer != null) {
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            footer()
        }
    }
}

@Composable
private fun CategoryMenuItem(emoji: String, name: String, checked: Boolean, color: Long?, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                name,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        },
        leadingIcon = {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        color?.let { androidx.compose.ui.graphics.Color(it).copy(alpha = 0.35f) }
                            ?: MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                contentAlignment = Alignment.Center,
            ) { Text(emoji, fontSize = 16.sp) }
        },
        trailingIcon = {
            if (checked) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
            else Spacer(Modifier.size(24.dp))
        },
        onClick = onClick,
    )
}
