package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.Tip
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.DONATION_APPEALS
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_PRAYER_TIME_ALERTS_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_PRCS_PALESTINE_APPEAL_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_UNRWA_GAZA_APPEAL_ID
import java.net.MalformedURLException

class TipsFragment : MenuBarFragment() {

    private lateinit var browser: InAppBrowser
    private var templateToDos: Map<Int, Pair<Int, ToDo>>? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        browser = InAppBrowser(requireContext(), viewLifecycleOwner.lifecycleScope)
        templateToDos = mainActivityViewModel.getTemplateToDos()

        val donationAppeal = getDonationAppeal()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val toDoIdsInDB by mainActivityViewModel.getTemplateToDoIds().observeAsState(emptyList())

                    val tips = remember(toDoIdsInDB) {
                        val result = arrayListOf(donationAppeal)
                        val templates = templateToDos
                        templates?.let {
                            for (template in it.values) {
                                if (!toDoIdsInDB.contains(template.second.id)) {
                                    result.add(
                                        Tip(
                                            template.second.id,
                                            template.second.name ?: "",
                                            template.first,
                                            template.second.predefinedToDoLink,
                                            R.id.toDoDetailsFragment,
                                            template.second.id
                                        )
                                    )
                                }
                            }
                        }
                        val allTips = getTips().apply {
                            addAll(result.distinct())
                        }
                        allTips
                    }

                    TipsScreen(
                        tips = tips,
                        onSetupClick = { launchFragment, toDoId ->
                            onSetupClickListener(launchFragment, toDoId)
                        },
                        onInfoClick = { link, toDoId, tipId ->
                            onInfoClickListener(link, toDoId, tipId)
                        }
                    )
                }
            }
        }
    }

    private fun getTips(): ArrayList<Tip> {
        val tips = arrayListOf<Tip>()
        if (mainActivityViewModel.settingsValue?.isAutomaticPrayerAlertsEnabled == false ||
            mainActivityViewModel.settingsValue?.formattedAddress?.isBlank() == true
        ) {
            tips.add(
                Tip(
                    TIP_PRAYER_TIME_ALERTS_ID,
                    getString(R.string.prayer_time_alerts),
                    R.drawable.ic_mosque,
                    "",
                    R.id.prayerTimeSettingsFragment,
                    null
                )
            )
        }
        return tips
    }

    private fun getDonationAppeal(): Tip {
        val donationAppeals = listOf(
            Tip(
                TIP_UNRWA_GAZA_APPEAL_ID,
                "UNRWA Gaza Appeal",
                R.drawable.heart,
                "https://donate.unrwa.org/int/en/gaza",
                null,
                null
            ),
            Tip(
                TIP_PRCS_PALESTINE_APPEAL_ID,
                "PRCS Palestine Appeal",
                R.drawable.heart,
                "https://www.palestinercs.org/en",
                null,
                null
            ),
            Tip(
                TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID,
                "Islamic Relief Gaza Appeal",
                R.drawable.heart,
                "https://www.islamic-relief.org.uk/giving/appeals/palestine/gaza/",
                null,
                null
            )
        )
        return donationAppeals.random()
    }

    private fun onSetupClickListener(launchFragment: Int, toDoId: Int?) {
        if (launchFragment == R.id.toDoDetailsFragment && toDoId != null) {
            templateToDos?.getOrDefault(toDoId, null)?.let {
                mainActivityViewModel.selectedToDo = it.second
                mainActivityViewModel.isToDoTemplate = true
            }
        }
        findNavController().navigate(launchFragment)
    }

    private fun onInfoClickListener(link: String, toDoId: Int?, tipId: Int) {
        if (tipId in DONATION_APPEALS) {
            showDonationDisclosure(link)
            return
        }
        try {
            browser.launchInAppBrowser(
                link,
                findNavController(),
                true,
                toDoId
            )
        } catch (exception: MalformedURLException) {
            Log.e("MalformedURLException", exception.message.toString())
            Toast.makeText(requireContext(), getString(R.string.something_wrong), Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun showDonationDisclosure(link: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.donation_disclosure_title))
            .setMessage(getString(R.string.donation_disclosure_message))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(getString(R.string.donation_disclosure_continue)) { _, _ ->
                launchDonationLink(link)
            }
            .show()
    }

    private fun launchDonationLink(link: String) {
        try {
            browser.launchInAppBrowser(
                link,
                findNavController(),
                false,
                null
            )
        } catch (exception: MalformedURLException) {
            Log.e("MalformedURLException", exception.message.toString())
            Toast.makeText(requireContext(), getString(R.string.something_wrong), Toast.LENGTH_LONG)
                .show()
        }
    }
}
