package com.thesunnahrevival.sunnahassistant.views.utilities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel

/** The saved settings of the app, for a route to show and change. */
@Stable
class SettingsState(private val viewModel: SunnahAssistantViewModel) {
    /** Null until the settings have been read. */
    var value: AppSettings? by mutableStateOf(viewModel.settingsValue)
        private set

    /** Saves what [change] returns, which must be a copy. Returns null if there are no settings yet. */
    fun update(change: (AppSettings) -> AppSettings): AppSettings? {
        val updated = change(viewModel.settingsValue ?: return null)
        viewModel.settingsValue = updated
        viewModel.updateSettings(updated)
        return updated
    }

    internal fun onSettingsRead(settings: AppSettings) {
        // While a newer change is being saved, this can still be the row from before it.
        if (!viewModel.isSavingSettings) viewModel.settingsValue = settings
        value = settings
    }
}

@Composable
fun rememberSettingsState(viewModel: SunnahAssistantViewModel): SettingsState {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state = remember(viewModel) { SettingsState(viewModel) }
    LaunchedEffect(state, lifecycle) {
        viewModel.observeSettings().flowWithLifecycle(lifecycle).collect { settings ->
            settings?.let(state::onSettingsRead)
        }
    }
    return state
}
