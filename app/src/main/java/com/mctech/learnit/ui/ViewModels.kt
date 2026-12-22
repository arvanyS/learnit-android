package com.mctech.learnit.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mctech.learnit.AppContainer
import com.mctech.learnit.LearnitApp

/** Screen-scoped ViewModel with the app container. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: CreationExtras.(AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as LearnitApp).container
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}
