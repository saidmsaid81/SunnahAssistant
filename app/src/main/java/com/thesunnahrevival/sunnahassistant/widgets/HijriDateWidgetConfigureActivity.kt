package com.thesunnahrevival.sunnahassistant.widgets

import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Asks what a [HijriDateWidget] shows. */
class HijriDateWidgetConfigureActivity : SunnahAssistantConfigureWidgetActivity() {

    @Composable
    override fun Content() {
        var isHijriDateShown by rememberSaveable { mutableStateOf(true) }
        var isNextToDoShown by rememberSaveable { mutableStateOf(true) }
        var isErrorShown by rememberSaveable { mutableStateOf(false) }
        HijriDateWidgetScreen(
            uiState = HijriDateWidgetUiState(isHijriDateShown, isNextToDoShown, isErrorShown),
            onHijriDateChange = { isHijriDateShown = it },
            onNextToDoChange = { isNextToDoShown = it },
            onAddClick = {
                isErrorShown = !isHijriDateShown && !isNextToDoShown
                if (!isErrorShown) addWidget(isHijriDateShown, isNextToDoShown)
            }
        )
    }

    private fun addWidget(isHijriDateShown: Boolean, isNextToDoShown: Boolean) {
        val context = applicationContext
        val appWidgetIds = arrayOf(appWidgetId)
        // Must outlive this screen, which closes at once.
        CoroutineScope(Dispatchers.IO).launch {
            updateWidgetSettings(context, isHijriDateShown, isNextToDoShown)
            fetchDateFromDatabase(context, AppWidgetManager.getInstance(context), appWidgetIds)
        }
        finishWithWidget()
    }
}
