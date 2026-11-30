package com.mowtiie.writa.core.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel

/** The app's dependencies, provided once at the root of the composition. */
val LocalAppContainer = staticCompositionLocalOf<AppDependencies> { error("No AppContainer provided") }

/**
 * The [VM] of the nearest ViewModel owner (a screen's back-stack entry, or the activity above the navigation),
 * created by [create] on first use and kept as long as that owner. A ViewModel that needs its saved state calls
 * `createSavedStateHandle()` in [create].
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: CreationExtras.(AppDependencies) -> VM): VM {
    val container = LocalAppContainer.current
    return viewModel { create(container) }
}
