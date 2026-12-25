package com.thesunnahrevival.sunnahassistant.views

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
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
                    translateLink(todayFragment)
                    todayFragment.dismissAppBanner()
                },
                onNegativeClick = { todayFragment.dismissAppBanner() }
            )
        )
    }
}

fun translateLink(fragment: Fragment) {
    val browserIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://crwd.in/sunnah-assistant")
    )
    if (fragment.activity?.packageManager?.let { pm ->
            browserIntent.resolveActivity(pm)
        } != null
    ) {
        fragment.startActivity(browserIntent)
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

fun ViewPager2.reduceDragSensitivity(sensitivity: Int = 0) {
    val recyclerViewField = ViewPager2::class.java.getDeclaredField("mRecyclerView")
    recyclerViewField.isAccessible = true
    val recyclerView = recyclerViewField.get(this) as RecyclerView

    val touchSlopField = RecyclerView::class.java.getDeclaredField("mTouchSlop")
    touchSlopField.isAccessible = true
    val touchSlop = touchSlopField.get(recyclerView) as Int
    touchSlopField.set(recyclerView, touchSlop * sensitivity)
}