package com.thesunnahrevival.sunnahassistant.di

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/**
 * The screen's [VM], created by Koin the first time. Koin's own `koinViewModel` does the same, but
 * its library would upgrade Compose from 1.7 to 1.10. A [VM] can ask for a `SavedStateHandle`, which
 * has the arguments of the screen.
 */
@Composable
inline fun <reified VM : ViewModel> injectedViewModel(): VM =
    viewModel {
        val savedStateHandle = createSavedStateHandle()
        KoinPlatform.getKoin().get<VM> { parametersOf(savedStateHandle) }
    }
