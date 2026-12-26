package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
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
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import java.net.MalformedURLException

class TipsFragment : MenuBarFragment() {

    override val tab = AppTab.TIPS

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
        val shuffledCandidates = buildList {
            add(donationAppeal)
            templateToDos?.values?.forEach { template ->
                add(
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
        }.distinct().shuffled()

        val toDoIdsLiveData = mainActivityViewModel.getTemplateToDoIds()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var donationLink by rememberSaveable { mutableStateOf<String?>(null) }
                    val toDoIdsInDB by toDoIdsLiveData.observeAsState()

                    val tips = remember(toDoIdsInDB) {
                        val existingIds = toDoIdsInDB ?: return@remember emptyList()
                        val filtered = shuffledCandidates.filter { tip ->
                            tip.toDoId == null || !existingIds.contains(tip.toDoId)
                        }
                        getTips().apply {
                            addAll(filtered)
                        }
                    }

                    TipsScreen(
                        tips = tips,
                        onSetupClick = { launchFragment, toDoId ->
                            onSetupClickListener(launchFragment, toDoId)
                        },
                        onInfoClick = { link, toDoId, tipId ->
                            if (tipId in DONATION_APPEALS) {
                                donationLink = link
                            } else {
                                openLink(link, showShareIcon = true, toDoId = toDoId)
                            }
                        }
                    )
                    donationLink?.let { link ->
                        SunnahAssistantAlertDialog(
                            title = stringResource(R.string.donation_disclosure_title),
                            message = stringResource(R.string.donation_disclosure_message),
                            confirmText = stringResource(R.string.donation_disclosure_continue),
                            onConfirm = {
                                donationLink = null
                                openLink(link, showShareIcon = false, toDoId = null)
                            },
                            onDismiss = { donationLink = null }
                        )
                    }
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

    private fun openLink(link: String, showShareIcon: Boolean, toDoId: Int?) {
        try {
            browser.launchInAppBrowser(link, findNavController(), showShareIcon, toDoId)
        } catch (exception: MalformedURLException) {
            Log.e("MalformedURLException", exception.message.toString())
            Toast.makeText(requireContext(), getString(R.string.something_wrong), Toast.LENGTH_LONG)
                .show()
        }
    }
}
