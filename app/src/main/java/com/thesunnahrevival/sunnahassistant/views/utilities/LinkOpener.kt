package com.thesunnahrevival.sunnahassistant.views.utilities

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import java.net.MalformedURLException

/** Opens a link in the browser, or through [onOpenWebView] when no browser can show it in the app. */
@Composable
fun rememberLinkOpener(onOpenWebView: (link: String) -> Unit): (link: String) -> Unit {
    val openLink = rememberInAppBrowserLauncher(showShareIcon = false) { link, _ -> onOpenWebView(link) }
    return remember(openLink) { { link -> openLink(link, null) } }
}

/** Like [rememberLinkOpener], for a page that can be shared and that a template to-do is about. */
@Composable
fun rememberToDoLinkOpener(
    onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit
): (link: String, predefinedToDoId: Int?) -> Unit =
    rememberInAppBrowserLauncher(showShareIcon = true, onOpenWebView = onOpenWebView)

@Composable
private fun rememberInAppBrowserLauncher(
    showShareIcon: Boolean,
    onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit
): (link: String, predefinedToDoId: Int?) -> Unit {
    val context = LocalContext.current
    val lifecycleScope = LocalLifecycleOwner.current.lifecycleScope
    val currentOnOpenWebView by rememberUpdatedState(onOpenWebView)
    return remember(context, lifecycleScope, showShareIcon) {
        { link, predefinedToDoId ->
            try {
                InAppBrowser(context, lifecycleScope).launchInAppBrowser(
                    link = link,
                    onOpenWebView = { url, toDoId -> currentOnOpenWebView(url, toDoId) },
                    showShareIcon = showShareIcon,
                    predefinedToDoId = predefinedToDoId
                )
            } catch (exception: MalformedURLException) {
                Log.e("MalformedURLException", exception.message.toString())
                Toast.makeText(context, R.string.something_wrong, Toast.LENGTH_LONG).show()
            }
        }
    }
}
