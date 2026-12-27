package com.thesunnahrevival.sunnahassistant.views

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.generateEmailIntent
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink

/** Android 9 and older have no dark theme to follow. */
fun applyThemeMode(themeMode: Int) = AppCompatDelegate.setDefaultNightMode(
    when {
        themeMode == AppSettings.THEME_MODE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
        themeMode == AppSettings.THEME_MODE_FOLLOW_SYSTEM &&
            Build.VERSION.SDK_INT > Build.VERSION_CODES.P ->
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        else -> AppCompatDelegate.MODE_NIGHT_NO
    }
)

fun translateLink(context: Context) {
    val browserIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://crwd.in/sunnah-assistant")
    )
    if (browserIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(browserIntent)
    }
}

fun shareApp(context: Context) = context.startActivity(
    Intent.createChooser(shareAppIntent(context), context.getString(R.string.share_app))
)

fun sendFeedbackEmail(context: Context) {
    val intent = generateEmailIntent()
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    } else {
        Toast.makeText(context, R.string.no_email_app_installed, Toast.LENGTH_LONG).show()
    }
}

fun openLinkOutsideApp(context: Context, link: String) =
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))

/** [campaign] tells the website which screen the visitor came from. */
fun getWebsiteLink(context: Context, campaign: String): String {
    val source = Uri.encode("${context.getString(R.string.app_name)}-Android-App")
    return "https://www.thesunnahrevival.com?utm_source=$source&utm_medium=social_icon&utm_campaign=$campaign"
}

private fun shareAppIntent(context: Context): Intent {
    val intent = Intent(Intent.ACTION_SEND)
    intent.type = "text/plain"
    intent.putExtra(
        Intent.EXTRA_TEXT,
        context.getString(
            R.string.sunnah_assistant_promo,
            getSunnahAssistantAppLink(utmCampaign = "Share-App-Link")
        )
    )
    return intent
}
