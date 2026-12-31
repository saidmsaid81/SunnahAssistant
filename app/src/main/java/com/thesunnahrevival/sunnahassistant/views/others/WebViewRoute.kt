package com.thesunnahrevival.sunnahassistant.views.others

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.MailTo
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener

private const val SHARING_SWITCH_LINK = "app:switch-sharing"

/** [predefinedToDoId] is the to-do that the page is about, if any. */
@Composable
fun WebViewRoute(
    toDoSession: ToDoSession,
    link: String,
    predefinedToDoId: Int?,
    onTopBarChange: (actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenWebView: (link: String) -> Unit,
    onOpenToDoDetails: () -> Unit
) {
    val context = LocalContext.current
    val currentOnTopBarChange by rememberUpdatedState(onTopBarChange)
    val currentOnOpenToDoDetails by rememberUpdatedState(onOpenToDoDetails)

    fun openTemplateToDo(toDoId: Int) {
        if (toDoSession.selectTemplate(toDoId)) currentOnOpenToDoDetails()
    }

    LaunchedEffect(link, predefinedToDoId) {
        currentOnTopBarChange(
            listOf(TopBarAction(R.string.share, R.drawable.ic_share) { sharePage(context, link) }),
            listOfNotNull(
                predefinedToDoId?.let { toDoId ->
                    OverflowItem(R.string.set_reminder) { openTemplateToDo(toDoId) }
                }
            )
        )
    }

    WebPage(link, rememberLinkOpener(onOpenWebView))
}

/** The switches on the page are links to [SHARING_SWITCH_LINK]. They change the same setting as Privacy Settings. */
@Composable
fun PrivacyPolicyRoute(settingsViewModel: SettingsViewModel, onOpenWebView: (link: String) -> Unit) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val isShared = settings?.shareAnonymousUsageData ?: return
    val openLink = rememberLinkOpener(onOpenWebView)
    val asset = if (LocalContext.current.getLocale().language == "ar") "policy_ar.html" else "policy.html"

    WebPage(
        link = "file:///android_asset/$asset",
        onLinkClick = { link ->
            if (link == SHARING_SWITCH_LINK) settingsViewModel.setUsageDataShared(!isShared) else openLink(link)
        },
        script = "showSharing($isShared)"
    )
}

@Composable
fun TermsRoute(onOpenWebView: (link: String) -> Unit) {
    val asset = if (LocalContext.current.getLocale().language == "ar") "terms_ar.html" else "terms.html"
    WebPage("file:///android_asset/$asset", rememberLinkOpener(onOpenWebView))
}

@Composable
private fun WebPage(link: String, onLinkClick: (link: String) -> Unit, script: String? = null) {
    val context = LocalContext.current
    WebViewScreen(
        url = link,
        onMailToClick = { mailToLink -> openEmail(context, mailToLink) },
        onExternalUrlClick = onLinkClick,
        script = script
    )
}

private fun openEmail(context: Context, mailToLink: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(MailTo.parse(mailToLink).to))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_email_app_installed, Toast.LENGTH_LONG).show()
    }
}

private fun sharePage(context: Context, link: String) {
    val promo = context.getString(
        R.string.app_promotional_message,
        getSunnahAssistantAppLink(utmCampaign = "Share-Page-Link")
    )
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, "$link \n\n$promo")
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_message)))
}
