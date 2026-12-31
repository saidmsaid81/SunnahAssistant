package com.thesunnahrevival.sunnahassistant.views.others

import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/**
 * The [script] runs when the page is ready, and again when it changes. Only for the pages that come with
 * the app: JavaScript stays off without it.
 */
@Composable
fun WebViewScreen(
    url: String,
    onMailToClick: (String) -> Unit,
    onExternalUrlClick: (String) -> Unit,
    script: String? = null
) {
    val extendedColors = MaterialTheme.extendedColors
    val currentMailToClick by rememberUpdatedState(onMailToClick)
    val currentExternalUrlClick by rememberUpdatedState(onExternalUrlClick)
    val currentScript by rememberUpdatedState(script)
    var isLoading by remember(url) { mutableStateOf(true) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        visibility = View.INVISIBLE
                        settings.javaScriptEnabled = script != null
                        settings.allowFileAccess = url.startsWith("file:///android_asset/")
                        settings.allowContentAccess = false
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = false
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(
                                view: WebView?,
                                url: String?,
                                favicon: Bitmap?
                            ) {
                                isLoading = true
                                view?.visibility = View.INVISIBLE
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                currentScript?.let { view?.evaluateJavascript(it, null) }
                                view?.visibility = View.VISIBLE
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val targetUrl = request?.url?.toString().orEmpty()
                                if (targetUrl.isEmpty() || request.isPageRedirect()) return false
                                if (targetUrl.startsWith("mailto:")) {
                                    currentMailToClick(targetUrl)
                                } else {
                                    currentExternalUrlClick(targetUrl)
                                }
                                return true
                            }
                        }
                        tag = url
                        loadUrl(url)
                    }
                },
                update = { webView ->
                    if (webView.tag != url) {
                        webView.tag = url
                        webView.settings.allowFileAccess = url.startsWith("file:///android_asset/")
                        isLoading = true
                        webView.visibility = View.INVISIBLE
                        webView.loadUrl(url)
                    } else if (script != null && !isLoading) {
                        webView.evaluateJavascript(script, null)
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.webViewClient = WebViewClient()
                    webView.destroy()
                }
            )

            if (isLoading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colors.primary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

/**
 * A page that sends the user on by itself. Opened in place: in a new screen, Back would return to
 * the first page, which redirects again.
 */
private fun WebResourceRequest?.isPageRedirect(): Boolean {
    if (this == null || url.scheme !in listOf("http", "https")) return false
    return !hasGesture() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isRedirect)
}
