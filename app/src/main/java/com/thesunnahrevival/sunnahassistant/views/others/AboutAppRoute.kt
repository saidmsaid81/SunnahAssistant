package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.views.getWebsiteLink
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp
import com.thesunnahrevival.sunnahassistant.views.sendFeedbackEmail
import com.thesunnahrevival.sunnahassistant.views.shareAppIntent
import com.thesunnahrevival.sunnahassistant.views.translateLink

private const val STORE_PACKAGE_NAME = "com.thesunnahrevival.sunnahassistant"

@Composable
fun AboutAppRoute(onOpenPrivacyPolicy: () -> Unit) {
    val context = LocalContext.current
    AboutAppScreen(
        versionName = BuildConfig.VERSION_NAME,
        onUrlClick = { url -> openLinkOutsideApp(context, url) },
        onWebsiteClick = {
            openLinkOutsideApp(context, getWebsiteLink(context, campaign = "about_app"))
        },
        onShareClick = {
            context.startActivity(
                Intent.createChooser(shareAppIntent(context), context.getString(R.string.share_app))
            )
        },
        onRateClick = { openPlayStore(context, STORE_PACKAGE_NAME) },
        onContactClick = { sendFeedbackEmail(context) },
        onHelpTranslateClick = { translateLink(context) },
        onPrivacyPolicyClick = onOpenPrivacyPolicy,
        onOssLicensesClick = {
            context.startActivity(Intent(context, OssLicensesMenuActivity::class.java))
        }
    )
}
