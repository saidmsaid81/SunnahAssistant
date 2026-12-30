package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.views.getWebsiteLink
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp
import com.thesunnahrevival.sunnahassistant.views.shareApp
import com.thesunnahrevival.sunnahassistant.views.translateLink

private const val STORE_PACKAGE_NAME = "com.thesunnahrevival.sunnahassistant"

@Composable
fun AboutAppRoute(onOpenPrivacyPolicy: () -> Unit, onOpenTerms: () -> Unit, onOpenFeedback: () -> Unit) {
    val context = LocalContext.current
    AboutAppScreen(
        versionName = BuildConfig.VERSION_NAME,
        onUrlClick = { url -> openLinkOutsideApp(context, url) },
        onWebsiteClick = {
            openLinkOutsideApp(context, getWebsiteLink(context, campaign = "about_app"))
        },
        onShareClick = { shareApp(context) },
        onRateClick = { openPlayStore(context, STORE_PACKAGE_NAME) },
        onFeedbackClick = onOpenFeedback,
        onHelpTranslateClick = { translateLink(context) },
        onPrivacyPolicyClick = onOpenPrivacyPolicy,
        onTermsClick = onOpenTerms,
        onOssLicensesClick = {
            context.startActivity(Intent(context, OssLicensesMenuActivity::class.java))
        }
    )
}
