package com.mctech.learnit.knowledges.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mctech.learnit.knowledges.ui.calendar.CalendarTab
import com.mctech.learnit.knowledges.ui.editor.EditorScreen
import com.mctech.learnit.knowledges.ui.item.ItemSheet
import com.mctech.learnit.knowledges.ui.library.LibraryTab
import com.mctech.learnit.ui.common.AppTopBar
import com.mctech.learnit.ui.common.BarTab
import com.mctech.learnit.ui.common.BottomBar
import com.mctech.learnit.ui.common.CalendarModeToggle
import com.mctech.learnit.ui.common.LocalSnackbar
import kotlinx.coroutines.flow.collectLatest

private const val DURATION = 320

/** Knowledges module root. */
@Composable
fun AppRoot(vm: AppViewModel, onExit: () -> Unit) {
    val snackbar = LocalSnackbar.current

    LaunchedEffect(vm) {
        vm.messages.collectLatest { m ->
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                message = m.text,
                actionLabel = if (m.undo != null) "Undo" else null,
                withDismissAction = m.undo == null,
                duration = if (m.undo != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (r == SnackbarResult.ActionPerformed) m.undo?.invoke()
        }
    }

    BackHandler(enabled = vm.backStack.size > 1) { vm.pop() }
    BackHandler(enabled = vm.backStack.size == 1 && vm.tab != HomeTab.CALENDAR) { vm.tab = HomeTab.CALENDAR }

    AnimatedContent(
        targetState = vm.screen,
        transitionSpec = {
            val ease = tween<androidx.compose.ui.unit.IntOffset>(DURATION, easing = FastOutSlowInEasing)
            if (targetState is Screen.Editor) {
                (slideInVertically(ease) { it / 3 } + fadeIn(tween(DURATION))) togetherWith fadeOut(tween(DURATION / 2))
            } else if (initialState is Screen.Editor) {
                fadeIn(tween(DURATION)) togetherWith (slideOutVertically(ease) { it / 3 } + fadeOut(tween(DURATION / 2)))
            } else {
                (slideInHorizontally(ease) { -it / 10 } + fadeIn(tween(DURATION))) togetherWith
                    (slideOutHorizontally(ease) { it / 4 } + fadeOut(tween(DURATION / 2)))
            }
        },
        contentKey = { it.toString() },
        label = "screen",
    ) { screen ->
        when (screen) {
            Screen.Home -> HomeScreen(vm, onExit)
            is Screen.Editor -> EditorScreen(vm, screen.target, onClose = { vm.pop() })
        }
    }

    vm.detail?.let { ref -> ItemSheet(vm, ref, onDismiss = { vm.detail = null }) }
}

@Composable
private fun HomeScreen(vm: AppViewModel, onExit: () -> Unit) {
    var addMenu by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            AppTopBar(title = "Knowledges", onBack = onExit, icon = Icons.Rounded.Lightbulb) {
                if (vm.tab == HomeTab.CALENDAR) {
                    CalendarModeToggle(vm.mode, { vm.mode = it })
                    Spacer(Modifier.width(8.dp))
                }
            }
        },
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
        bottomBar = {
            BottomBar(
                left = BarTab(Icons.Rounded.CalendarMonth, "Calendar"),
                right = BarTab(Icons.Rounded.AutoStories, "Library"),
                rightSelected = vm.tab == HomeTab.LIBRARY,
                onSelect = { vm.tab = if (it) HomeTab.LIBRARY else HomeTab.CALENDAR },
                onAdd = { vm.openNew() },
                onAddLong = { addMenu = true },
            ) {
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Learning set") },
                        leadingIcon = { Icon(Icons.Rounded.Autorenew, null) },
                        onClick = { addMenu = false; vm.openNew(manual = false) },
                    )
                    DropdownMenuItem(
                        text = { Text("One-off review") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                        onClick = { addMenu = false; vm.openNew(manual = true) },
                    )
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = vm.tab,
            modifier = Modifier.padding(padding).fillMaxSize(),
            transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(300)) { dir * it / 5 } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { -dir * it / 5 } + fadeOut(tween(180)))
            },
            label = "homeTab",
        ) { t ->
            when (t) {
                HomeTab.CALENDAR -> CalendarTab(vm)
                HomeTab.LIBRARY -> LibraryTab(vm)
            }
        }
    }
}
