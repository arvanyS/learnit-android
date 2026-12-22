package com.mctech.learnit.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mctech.learnit.knowledges.ui.AppRoot
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.knowledges.ui.categories.CategoriesScreen
import com.mctech.learnit.ui.common.LocalSnack
import com.mctech.learnit.ui.common.LocalSnackbar
import com.mctech.learnit.ui.home.HomeScreen
import com.mctech.learnit.ui.settings.SettingsScreen
import com.mctech.learnit.words.ui.add.AddWordsScreen
import com.mctech.learnit.words.ui.boxes.BoxDetailScreen
import com.mctech.learnit.words.ui.deck.DeckScreen
import com.mctech.learnit.words.ui.decks.DecksScreen
import com.mctech.learnit.words.ui.review.ReviewScreen
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val WORDS = "words"
    const val KNOWLEDGES = "knowledges"
    const val DECK = "deck/{deckId}"
    const val REVIEW = "review/{deckId}/{box}"
    const val ADD = "add/{deckId}"
    const val BOX = "box/{deckId}/{box}"

    fun deck(id: Long) = "deck/$id"
    fun review(id: Long, box: Int) = "review/$id/$box"
    fun add(id: Long) = "add/$id"
    fun box(id: Long, box: Int) = "box/$id/$box"
}

private const val DURATION = 320
private val ease = tween<androidx.compose.ui.unit.IntOffset>(DURATION, easing = FastOutSlowInEasing)
private val deckIdArg = navArgument("deckId") { type = NavType.LongType }
private val boxArg = navArgument("box") { type = NavType.IntType }

// Ignore taps during transitions
private fun NavBackStackEntry.isResumed() = lifecycle.currentState == Lifecycle.State.RESUMED

private fun NavHostController.go(from: NavBackStackEntry, route: String) {
    if (from.isResumed()) navigate(route) { launchSingleTop = true }
}

private fun NavHostController.back(from: NavBackStackEntry) {
    if (from.isResumed()) popBackStack()
}

@Composable
fun AppNavHost(knowledges: () -> AppViewModel, openKnowledges: Int) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val snack: (String) -> Unit = remember {
        { msg ->
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(msg, withDismissAction = true)
            }
        }
    }

    LaunchedEffect(openKnowledges) {
        if (openKnowledges > 0) nav.navigate(Routes.KNOWLEDGES) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }

    CompositionLocalProvider(LocalSnackbar provides snackbar, LocalSnack provides snack) {
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            enterTransition = { slideInHorizontally(ease) { it / 4 } + fadeIn(tween(DURATION)) },
            exitTransition = { slideOutHorizontally(ease) { -it / 10 } + fadeOut(tween(DURATION / 2)) },
            popEnterTransition = { slideInHorizontally(ease) { -it / 10 } + fadeIn(tween(DURATION)) },
            popExitTransition = { slideOutHorizontally(ease) { it / 4 } + fadeOut(tween(DURATION / 2)) },
        ) {
            composable(Routes.HOME) { e ->
                HomeScreen(
                    knowledges = knowledges(),
                    onWords = { nav.go(e, Routes.WORDS) },
                    onKnowledges = { nav.go(e, Routes.KNOWLEDGES) },
                    onSettings = { nav.go(e, Routes.SETTINGS) },
                )
            }
            composable(Routes.SETTINGS) { e ->
                SettingsScreen(
                    knowledges = knowledges(),
                    onBack = { nav.back(e) },
                    onCategories = { nav.go(e, Routes.CATEGORIES) },
                )
            }
            composable(Routes.CATEGORIES) { e -> CategoriesScreen(knowledges(), onBack = { nav.back(e) }) }

            // Knowledges
            composable(Routes.KNOWLEDGES) { e ->
                AppRoot(knowledges(), onExit = { nav.back(e) })
            }

            // Words
            composable(Routes.WORDS) { e ->
                DecksScreen(
                    onBack = { nav.back(e) },
                    onOpenDeck = { nav.go(e, Routes.deck(it)) },
                    onOpenSettings = { nav.go(e, Routes.SETTINGS) },
                )
            }
            composable(Routes.DECK, arguments = listOf(deckIdArg)) { e ->
                val deckId = e.arguments?.getLong("deckId") ?: 0L
                DeckScreen(
                    onBack = { nav.back(e) },
                    onReview = { box -> nav.go(e, Routes.review(deckId, box)) },
                    onAddWords = { nav.go(e, Routes.add(deckId)) },
                    onOpenBox = { box -> nav.go(e, Routes.box(deckId, box)) },
                )
            }
            composable(Routes.BOX, arguments = listOf(deckIdArg, boxArg)) { e ->
                val deckId = e.arguments?.getLong("deckId") ?: 0L
                BoxDetailScreen(onBack = { nav.back(e) }, onReview = { box -> nav.go(e, Routes.review(deckId, box)) })
            }
            composable(
                Routes.REVIEW,
                arguments = listOf(deckIdArg, boxArg),
                enterTransition = { slideInVertically(ease) { it / 3 } + fadeIn(tween(DURATION)) },
                popExitTransition = { slideOutVertically(ease) { it / 3 } + fadeOut(tween(DURATION / 2)) },
            ) { e -> ReviewScreen(onClose = { nav.back(e) }) }
            composable(
                Routes.ADD,
                arguments = listOf(deckIdArg),
                enterTransition = { slideInVertically(ease) { it / 3 } + fadeIn(tween(DURATION)) },
                popExitTransition = { slideOutVertically(ease) { it / 3 } + fadeOut(tween(DURATION / 2)) },
            ) { e -> AddWordsScreen(onClose = { nav.back(e) }) }
        }
    }
}
