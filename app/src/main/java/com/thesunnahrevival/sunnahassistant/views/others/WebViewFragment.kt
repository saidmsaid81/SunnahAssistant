package com.thesunnahrevival.sunnahassistant.views.others

import android.content.Intent
import android.net.MailTo
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem

open class WebViewFragment : SunnahAssistantFragment() {

    private var predefinedToDoId: Int? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        predefinedToDoId = if (arguments?.containsKey(PREDEFINED_TO_DO_ID) == true) {
            arguments?.getInt(PREDEFINED_TO_DO_ID)
        } else {
            null
        }

        val targetUrl = getLink().toString()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    WebViewScreen(
                        url = targetUrl,
                        onMailToClick = { mailToUrl -> handleMailTo(mailToUrl) },
                        onExternalUrlClick = { externalUrl -> handleExternalUrl(externalUrl) }
                    )
                }
            }
        }
    }

    private fun handleMailTo(mailToUrl: String) {
        val mailTo = MailTo.parse(mailToUrl)
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(mailTo.to))
        }
        startActivity(intent)
    }

    private fun handleExternalUrl(externalUrl: String) {
        InAppBrowser(requireContext(), lifecycleScope).launchInAppBrowser(
            externalUrl,
            findNavController(),
            false
        )
    }

    override fun createScreenBars(default: ScreenBars) = default.copy(
        actions = listOf(TopBarAction(R.string.share, R.drawable.ic_share, ::sharePage)),
        overflowItems = listOfNotNull(
            predefinedToDoId?.let { toDoId ->
                OverflowItem(R.string.set_reminder) { openTemplateToDo(toDoId) }
            }
        )
    )

    private fun openTemplateToDo(toDoId: Int) {
        val template = mainActivityViewModel.getTemplateToDos()[toDoId] ?: return
        mainActivityViewModel.selectedToDo = template.second
        mainActivityViewModel.isToDoTemplate = true
        findNavController().navigate(R.id.toDoDetailsFragment)
    }

    private fun sharePage() {
        val promo = getString(
            R.string.app_promotional_message,
            getSunnahAssistantAppLink(utmCampaign = "Share-Page-Link")
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${getLink()} \n\n$promo")
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_message)))
    }

    open fun getLink() = arguments?.get("link") ?: "https://thesunnahrevival.com"
}
