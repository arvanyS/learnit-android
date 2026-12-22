package com.mctech.learnit.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mctech.learnit.R
import com.mctech.learnit.ui.theme.BrandBrush
import com.mctech.learnit.ui.theme.BrandStart

/** Cropped launcher icon. */
@Composable
fun AppLogo(size: Dp = 34.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.32f))) {
        // Show the 72dp safe zone.
        listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach { res ->
            Image(
                painterResource(res),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
            )
        }
    }
}

/** App top bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)?,
    icon: ImageVector? = null,
    emoji: String? = null,
    logo: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (logo) {
                    AppLogo()
                    Spacer(Modifier.width(10.dp))
                } else if (icon != null) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(BrandBrush),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(10.dp))
                } else if (!emoji.isNullOrEmpty()) {
                    Text(emoji, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(10.dp))
                }
                OneLineTitle(title)
            }
        },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.Outlined.Settings, contentDescription = "Settings") }
}

/** Title that shrinks instead of wrapping. */
@Composable
private fun OneLineTitle(text: String) {
    val base = MaterialTheme.typography.titleLarge
    var size by remember(text) { mutableStateOf(base.fontSize) }
    Text(
        text,
        style = base,
        fontSize = size,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { r -> if (r.didOverflowWidth && size.value > 15f) size = (size.value * 0.92f).sp },
    )
}

data class BarTab(val icon: ImageVector, val label: String)

/** Bottom bar with add button. */
@Composable
fun BottomBar(
    left: BarTab,
    right: BarTab,
    rightSelected: Boolean,
    onSelect: (right: Boolean) -> Unit,
    onAdd: () -> Unit,
    onAddLong: (() -> Unit)? = null,
    addMenu: @Composable () -> Unit = {},
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(78.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarItem(left, !rightSelected, { onSelect(false) }, Modifier.weight(1f))
            Box {
                AddButton(onAdd, onAddLong)
                addMenu()
            }
            BarItem(right, rightSelected, { onSelect(true) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BarItem(tab: BarTab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val content by animateColorAsState(
        if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant, label = "barContent",
    )
    val pill by animateColorAsState(if (selected) scheme.primaryContainer else Color.Transparent, label = "barPill")
    val pillWidth by animateDpAsState(if (selected) 64.dp else 36.dp, label = "pillWidth")
    Column(
        modifier
            .fillMaxHeight()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.width(pillWidth).height(32.dp).clip(CircleShape).background(pill),
            contentAlignment = Alignment.Center,
        ) { Icon(tab.icon, contentDescription = null, tint = content) }
        Spacer(Modifier.height(4.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddButton(onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .size(60.dp)
            .shadow(10.dp, shape, ambientColor = BrandStart, spotColor = BrandStart)
            .clip(shape)
            .background(BrandBrush)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(32.dp))
    }
}

/** Icon-only segmented picker. */
@Composable
fun <T> IconSegments(
    options: List<T>,
    selected: T,
    icon: (T) -> ImageVector,
    description: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier.height(38.dp).clip(CircleShape).background(scheme.surfaceContainerHigh).padding(3.dp)) {
        options.forEach { o ->
            val on = o == selected
            val bg by animateColorAsState(if (on) scheme.primary else Color.Transparent, label = "segBg")
            val fg by animateColorAsState(if (on) scheme.onPrimary else scheme.onSurfaceVariant, label = "segFg")
            Box(
                Modifier.fillMaxHeight().width(42.dp).clip(CircleShape).background(bg).clickable { onSelect(o) },
                contentAlignment = Alignment.Center,
            ) { Icon(icon(o), contentDescription = description(o), tint = fg, modifier = Modifier.size(19.dp)) }
        }
    }
}
