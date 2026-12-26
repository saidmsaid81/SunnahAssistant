package com.thesunnahrevival.sunnahassistant.views

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.generateEmailIntent
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.views.home.AppBannerState
import com.thesunnahrevival.sunnahassistant.views.home.TodayFragment
import java.util.Locale

fun showHelpTranslateBanner(todayFragment: TodayFragment) {
    if (!SUPPORTED_LOCALES.contains(Locale.getDefault().language)) {
        todayFragment.showAppBanner(
            AppBannerState(
                message = todayFragment.getString(
                    R.string.help_translate_app,
                    Locale.getDefault().displayLanguage
                ),
                iconRes = R.drawable.help_translate,
                positiveLabel = todayFragment.getString(R.string.translate),
                negativeLabel = todayFragment.getString(R.string.dismiss),
                onPositiveClick = {
                    todayFragment.context?.let(::translateLink)
                    todayFragment.dismissAppBanner()
                },
                onNegativeClick = { todayFragment.dismissAppBanner() }
            )
        )
    }
}

fun translateLink(context: Context) {
    val browserIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://crwd.in/sunnah-assistant")
    )
    if (browserIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(browserIntent)
    }
}

fun showSendFeedbackBanner(todayFragment: TodayFragment) {
    val context = todayFragment.context ?: return
    todayFragment.showAppBanner(
        AppBannerState(
            message = todayFragment.getString(R.string.help_improve_app),
            iconRes = R.drawable.feedback,
            positiveLabel = todayFragment.getString(R.string.send_feedback),
            negativeLabel = todayFragment.getString(R.string.dismiss),
            onPositiveClick = {
                val inAppBrowser = InAppBrowser(
                    context = context,
                    lifecycleScope = todayFragment.viewLifecycleOwner.lifecycleScope
                )
                inAppBrowser.launchInAppBrowser(
                    link = "https://forms.gle/78xZW7hqSE6SS4Ko6",
                    findNavController = todayFragment.findNavController(),
                    showShareIcon = false
                )
                todayFragment.dismissAppBanner()
            },
            onNegativeClick = { todayFragment.dismissAppBanner() }
        )
    )
}

fun showShareAppBanner(todayFragment: TodayFragment) {
    val context = todayFragment.context ?: return
    todayFragment.showAppBanner(
        AppBannerState(
            message = todayFragment.getString(R.string.help_us_grow),
            iconRes = R.drawable.social_media,
            positiveLabel = todayFragment.getString(R.string.share_app),
            negativeLabel = todayFragment.getString(R.string.dismiss),
            onPositiveClick = {
                val shareAppIntent = shareAppIntent(context)
                todayFragment.startActivity(
                    Intent.createChooser(
                        shareAppIntent,
                        todayFragment.getString(R.string.share_app)
                    )
                )
                todayFragment.dismissAppBanner()
            },
            onNegativeClick = { todayFragment.dismissAppBanner() }
        )
    )
}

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

fun shareAppIntent(context: Context): Intent {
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