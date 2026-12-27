package com.thesunnahrevival.sunnahassistant.di

import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/** A [VM] that all screens of the activity share, created by Koin the first time. */
inline fun <reified VM : ViewModel> ComponentActivity.injectedViewModels(
    noinline parameters: ParametersDefinition? = null
): Lazy<VM> = viewModels {
    viewModelFactory {
        initializer { KoinPlatform.getKoin().get<VM>(parameters = parameters) }
    }
}

/**
 * The screen's [VM], created by Koin the first time. Koin's own `koinViewModel` does the same, but
 * its library would upgrade Compose from 1.7 to 1.10. A [VM] can ask for a `SavedStateHandle`, which
 * has the arguments of the screen, and after that for [parameters].
 */
@Composable
inline fun <reified VM : ViewModel> injectedViewModel(vararg parameters: Any): VM =
    viewModel {
        val savedStateHandle = createSavedStateHandle()
        KoinPlatform.getKoin().get<VM> { parametersOf(savedStateHandle, *parameters) }
    }
