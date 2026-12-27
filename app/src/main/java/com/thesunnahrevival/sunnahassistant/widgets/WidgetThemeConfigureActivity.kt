package com.thesunnahrevival.sunnahassistant.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringArrayResource
import com.thesunnahrevival.sunnahassistant.R

/** Asks for the theme of a [ToDoListWidget]. */
abstract class WidgetThemeConfigureActivity(
    private val widget: ToDoListWidget
) : SunnahAssistantConfigureWidgetActivity() {

    @Composable
    override fun Content() {
        var selectedIndex by rememberSaveable { mutableIntStateOf(WidgetTheme.LIGHT.ordinal) }
        WidgetThemeScreen(
            uiState = WidgetThemeUiState(
                themeOptions = stringArrayResource(R.array.widget_theme_options).toList(),
                selectedIndex = selectedIndex
            ),
            onThemeSelected = { selectedIndex = it },
            onAddClick = { addWidget(WidgetTheme.entries[selectedIndex]) }
        )
    }

    private fun addWidget(theme: WidgetTheme) {
        widget.add(this, appWidgetId, theme)
        finishWithWidget()
    }
}
