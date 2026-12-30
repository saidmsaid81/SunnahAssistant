package com.thesunnahrevival.sunnahassistant.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.withArabicDigits
import com.thesunnahrevival.sunnahassistant.views.applyThemeMode
import kotlinx.coroutines.launch

/** The screen that opens when a widget is added. Leaving it with Back adds no widget. */
abstract class SunnahAssistantConfigureWidgetActivity : AppCompatActivity() {
    protected var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        private set

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withArabicDigits())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        lifecycleScope.launch {
            // The app may not have been opened yet, and then nothing has applied its theme.
            SettingsRepository.getInstance(applicationContext).getSettings()
                ?.let { applyThemeMode(it.themeMode) }
            setContent { SunnahAssistantTheme { Content() } }
        }
    }

    @Composable
    protected abstract fun Content()

    protected fun finishWithWidget() {
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, result)
        finish()
    }
}
