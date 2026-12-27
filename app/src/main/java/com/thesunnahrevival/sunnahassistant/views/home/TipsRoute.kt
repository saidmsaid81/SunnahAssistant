package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.Tip
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.DONATION_APPEALS
import com.thesunnahrevival.sunnahassistant.utilities.TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_PRAYER_TIME_ALERTS_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_PRCS_PALESTINE_APPEAL_ID
import com.thesunnahrevival.sunnahassistant.utilities.TIP_UNRWA_GAZA_APPEAL_ID
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberToDoLinkOpener
import kotlin.random.Random

private val donationAppeals = listOf(
    Tip(
        TIP_UNRWA_GAZA_APPEAL_ID,
        "UNRWA Gaza Appeal",
        R.drawable.heart,
        "https://donate.unrwa.org/int/en/gaza"
    ),
    Tip(
        TIP_PRCS_PALESTINE_APPEAL_ID,
        "PRCS Palestine Appeal",
        R.drawable.heart,
        "https://www.palestinercs.org/en"
    ),
    Tip(
        TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID,
        "Islamic Relief Gaza Appeal",
        R.drawable.heart,
        "https://www.islamic-relief.org.uk/giving/appeals/palestine/gaza/"
    )
)

@Composable
fun TipsRoute(
    mainViewModel: SunnahAssistantViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigate: (AppDestination) -> Unit,
    onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit
) {
    val context = LocalContext.current
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val openTipLink = rememberToDoLinkOpener(onOpenWebView)
    val openDonationLink = rememberLinkOpener { link -> onOpenWebView(link, null) }
    // The order is random on every visit, but must not change while the user is looking at it.
    val orderSeed = rememberSaveable { Random.nextLong() }
    var donationLink by rememberSaveable { mutableStateOf<String?>(null) }

    val shuffledTips = remember(context, orderSeed) {
        getShuffledTips(mainViewModel.getTemplateToDos().values, Random(orderSeed))
    }
    val savedTemplateIds by remember(mainViewModel) { mainViewModel.getAddedTemplateIds() }
        .collectAsState(initial = null)
    val needsPrayerAlertsTip = settings?.needsPrayerAlertsTip == true
    val prayerAlertsTip = Tip(
        TIP_PRAYER_TIME_ALERTS_ID,
        stringResource(R.string.prayer_time_alerts),
        R.drawable.ic_mosque,
        destination = AppDestination.PRAYER_TIME_SETTINGS
    )
    val tips = remember(shuffledTips, savedTemplateIds, needsPrayerAlertsTip, prayerAlertsTip) {
        val savedIds = savedTemplateIds ?: return@remember emptyList()
        listOfNotNull(prayerAlertsTip.takeIf { needsPrayerAlertsTip }) +
            shuffledTips.filter { it.toDoId == null || it.toDoId !in savedIds }
    }

    TipsScreen(
        tips = tips,
        onSetupClick = { destination, toDoId ->
            if (toDoId != null) mainViewModel.selectTemplateToDo(toDoId)
            onNavigate(destination)
        },
        onInfoClick = { link, toDoId, tipId ->
            if (tipId in DONATION_APPEALS) donationLink = link else openTipLink(link, toDoId)
        }
    )
    donationLink?.let { link ->
        SunnahAssistantAlertDialog(
            title = stringResource(R.string.donation_disclosure_title),
            message = stringResource(R.string.donation_disclosure_message),
            confirmText = stringResource(R.string.donation_disclosure_continue),
            onConfirm = {
                donationLink = null
                openDonationLink(link)
            },
            onDismiss = { donationLink = null }
        )
    }
}

private val AppSettings.needsPrayerAlertsTip: Boolean
    get() = !isAutomaticPrayerAlertsEnabled || formattedAddress?.isBlank() == true

/** The templates, given with their icons, and one of the donation appeals. */
private fun getShuffledTips(templates: Collection<Pair<Int, ToDo>>, random: Random): List<Tip> {
    val templateTips = templates.map { (icon, toDo) ->
        Tip(
            id = toDo.id,
            title = toDo.name.orEmpty(),
            icon = icon,
            infoLink = toDo.predefinedToDoLink,
            destination = AppDestination.TO_DO_DETAILS,
            toDoId = toDo.id
        )
    }
    return (templateTips + donationAppeals.random(random)).shuffled(random)
}
